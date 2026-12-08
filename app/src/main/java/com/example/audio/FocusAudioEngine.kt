package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class FocusSoundTrack(
    val id: String,
    val title: String,
    val subtitle: String
) {
    WHITE_NOISE("white_noise", "White Noise", "Smooth balanced static for deep focus"),
    BROWN_NOISE("brown_noise", "Brown Noise", "Deep warm low-frequency rumble"),
    WATERFALL("waterfall", "Waterfall", "Rushing cascade with gentle ambient swell"),
    RAINFALL("rainfall", "Rainfall", "Steady soft rain with soothing droplets"),
    MINECRAFT_AMBIENT("minecraft_ambient", "Minecraft Ambient", "Peaceful soft piano & warm atmospheric pad")
}

/**
 * Low-RAM real-time PCM ambient soundscape synthesizer.
 * Uses 22,050 Hz mono streaming (halving native AudioTrack buffer and CPU usage vs 44.1 kHz)
 * and allocates the ambient echo FloatArray lazily only when MINECRAFT_AMBIENT is active.
 */
class FocusAudioEngine {
    private val sampleRate = 22050
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null

    @Volatile
    private var activeTrack: FocusSoundTrack = FocusSoundTrack.MINECRAFT_AMBIENT

    @Volatile
    private var targetVolume: Float = 0.65f

    @Volatile
    private var isPlayingInternal: Boolean = false

    fun play(track: FocusSoundTrack, volume: Float = targetVolume) {
        activeTrack = track
        targetVolume = volume.coerceIn(0f, 1f)
        if (isPlayingInternal && playbackJob?.isActive == true) {
            return
        }
        startStreamingLoop()
    }

    fun selectTrack(track: FocusSoundTrack) {
        activeTrack = track
    }

    fun setVolume(volume: Float) {
        targetVolume = volume.coerceIn(0f, 1f)
    }

    fun stop() {
        isPlayingInternal = false
        playbackJob?.cancel()
        playbackJob = null
    }

    fun release() {
        stop()
        engineScope.cancel()
    }

    private fun startStreamingLoop() {
        playbackJob?.cancel()
        isPlayingInternal = true
        playbackJob = engineScope.launch {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.w("FocusAudioEngine", "AudioTrack unavailable: ${e.message}")
                isPlayingInternal = false
                return@launch
            }

            val chunkFrames = 1024
            val pcmBuffer = ShortArray(chunkFrames)
            val rng = Random(System.nanoTime())

            // Filter state (primitives only — zero per-frame allocations)
            var whiteLp = 0.0
            var brownState = 0.0
            var wfLow = 0.0
            var wfMid = 0.0
            var wfLfoPhase = 0.0

            // Pink noise state for rainfall
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var b3 = 0.0
            var b4 = 0.0
            var b5 = 0.0
            var b6 = 0.0
            var dropEnv = 0.0
            var dropPhase = 0.0
            var dropFreq = 1600.0

            // Minecraft-inspired generative piano + pad
            val scaleNotes = doubleArrayOf(
                261.63, 293.66, 329.63, 392.00, 440.00, 493.88, 523.25, 587.33, 659.25
            )
            val chordRoots = doubleArrayOf(130.81, 174.61, 110.00, 146.83)
            val chordFifths = doubleArrayOf(196.00, 261.63, 164.81, 220.00)
            val voiceCount = 4
            val voiceFreq = DoubleArray(voiceCount)
            val voicePhase = DoubleArray(voiceCount)
            val voiceAge = DoubleArray(voiceCount) { 99.0 }
            var nextVoiceIdx = 0
            var samplesUntilNote = sampleRate / 2
            var samplesInChord = 0
            var chordIdx = 0
            var padPhase1 = 0.0
            var padPhase2 = 0.0
            var padLfo = 0.0

            // Lazily allocated compact FloatArray echo buffer (~26 KB vs 113 KB)
            val delaySize = (sampleRate * 0.30).toInt()
            var delayBuf: FloatArray? = null
            var delayPtr = 0

            var smoothedVol = 0.0
            val dt = 1.0 / sampleRate
            val twoPi = 2.0 * PI

            try {
                track.play()
                while (isActive && isPlayingInternal) {
                    val mode = activeTrack
                    // Release delay buffer immediately when not playing ambient piano
                    if (mode != FocusSoundTrack.MINECRAFT_AMBIENT && delayBuf != null) {
                        delayBuf = null
                    }
                    val volTarget = targetVolume.toDouble()
                    for (i in 0 until chunkFrames) {
                        smoothedVol += (volTarget - smoothedVol) * 0.003
                        val rawSample = when (mode) {
                            FocusSoundTrack.WHITE_NOISE -> {
                                val w = rng.nextDouble() * 2.0 - 1.0
                                whiteLp += 0.38 * (w - whiteLp)
                                whiteLp * 0.42
                            }
                            FocusSoundTrack.BROWN_NOISE -> {
                                val w = rng.nextDouble() * 2.0 - 1.0
                                brownState = (brownState + 0.042 * w) * 0.994
                                tanh(brownState * 3.0) * 0.55
                            }
                            FocusSoundTrack.WATERFALL -> {
                                val w = rng.nextDouble() * 2.0 - 1.0
                                wfLow += 0.032 * (w - wfLow)
                                wfMid += 0.24 * (w - wfMid)
                                wfLfoPhase += twoPi * 0.14 * dt
                                if (wfLfoPhase > twoPi) wfLfoPhase -= twoPi
                                val swell = 0.78 + 0.22 * sin(wfLfoPhase)
                                tanh((wfLow * 2.4 + (wfMid - wfLow) * 0.85) * swell) * 0.55
                            }
                            FocusSoundTrack.RAINFALL -> {
                                val w = rng.nextDouble() * 2.0 - 1.0
                                b0 = 0.9977 * b0 + w * 0.0555179
                                b1 = 0.9866 * b1 + w * 0.0750759
                                b2 = 0.9380 * b2 + w * 0.1538520
                                b3 = 0.7330 * b3 + w * 0.3104856
                                b4 = 0.5500 * b4 + w * 0.5329522
                                b5 = -0.7616 * b5 - w * 0.0168980
                                val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362) * 0.075
                                b6 = w * 0.115926
                                if (dropEnv < 0.001 && rng.nextInt(1600) == 0) {
                                    dropEnv = 0.18 + rng.nextDouble() * 0.14
                                    dropFreq = 1000.0 + rng.nextDouble() * 1500.0
                                    dropPhase = 0.0
                                }
                                var dropSample = 0.0
                                if (dropEnv > 0.0005) {
                                    dropPhase += twoPi * dropFreq * dt
                                    dropSample = sin(dropPhase) * dropEnv
                                    dropEnv *= 0.9936
                                }
                                tanh(pink + dropSample) * 0.62
                            }
                            FocusSoundTrack.MINECRAFT_AMBIENT -> {
                                val echo = delayBuf ?: FloatArray(delaySize).also {
                                    delayBuf = it
                                    delayPtr = 0
                                }
                                samplesInChord++
                                if (samplesInChord >= sampleRate * 7.5) {
                                    samplesInChord = 0
                                    chordIdx = (chordIdx + 1) % chordRoots.size
                                }
                                samplesUntilNote--
                                if (samplesUntilNote <= 0) {
                                    voiceFreq[nextVoiceIdx] = scaleNotes[rng.nextInt(scaleNotes.size)]
                                    voicePhase[nextVoiceIdx] = 0.0
                                    voiceAge[nextVoiceIdx] = 0.0
                                    nextVoiceIdx = (nextVoiceIdx + 1) % voiceCount
                                    val waitSec = when (rng.nextInt(4)) {
                                        0 -> 1.1
                                        1 -> 1.6
                                        2 -> 2.2
                                        else -> 3.0
                                    }
                                    samplesUntilNote = (sampleRate * waitSec).toInt()
                                }

                                var pianoSum = 0.0
                                for (v in 0 until voiceCount) {
                                    val age = voiceAge[v]
                                    if (age < 5.5) {
                                        voiceAge[v] = age + dt
                                        val attack = (age / 0.025).coerceAtMost(1.0)
                                        val decay = exp(-age * 1.15)
                                        val env = attack * decay
                                        voicePhase[v] += twoPi * voiceFreq[v] * dt
                                        val fundamental = sin(voicePhase[v])
                                        val warmHarmonic = sin(voicePhase[v] * 2.0) * 0.24 * exp(-age * 2.4)
                                        pianoSum += (fundamental + warmHarmonic) * env * 0.30
                                    }
                                }

                                padLfo += twoPi * 0.09 * dt
                                if (padLfo > twoPi) padLfo -= twoPi
                                val padBreath = 0.65 + 0.35 * sin(padLfo)
                                padPhase1 += twoPi * chordRoots[chordIdx] * dt
                                padPhase2 += twoPi * chordFifths[chordIdx] * dt
                                val pad = (sin(padPhase1) * 0.55 + sin(padPhase2) * 0.45) * 0.14 * padBreath

                                val dry = pianoSum + pad
                                val delayed = echo[delayPtr].toDouble()
                                echo[delayPtr] = (dry + delayed * 0.38).toFloat()
                                delayPtr = (delayPtr + 1) % delaySize
                                tanh((dry + delayed * 0.45) * 1.15) * 0.78
                            }
                        }

                        val scaled = (rawSample * smoothedVol * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcmBuffer[i] = scaled.toShort()
                    }
                    track.write(pcmBuffer, 0, chunkFrames)
                }
            } catch (e: Exception) {
                Log.w("FocusAudioEngine", "Playback stopped: ${e.message}")
            } finally {
                delayBuf = null
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}
