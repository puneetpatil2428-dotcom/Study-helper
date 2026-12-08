package com.example.blocker

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import java.util.Locale

object FocusBlockerPrefs {
    private const val PREFS_NAME = "studysync_blocker_state"
    private const val KEY_BLOCKING_ACTIVE = "is_blocking_active"
    private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
    private const val KEY_BLOCKED_LABELS = "blocked_labels"
    private const val KEY_REMAINING_LABEL = "remaining_label"

    const val EXTRA_BLOCKED_APP_NAME = "extra_blocked_app_name"
    const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"

    fun updateBlockingState(
        context: Context,
        active: Boolean,
        blockedPackages: Map<String, String>,
        remainingLabel: String
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encodedLabels = blockedPackages.entries.map { "${it.key}|${it.value}" }.toSet()
        prefs.edit()
            .putBoolean(KEY_BLOCKING_ACTIVE, active)
            .putStringSet(KEY_BLOCKED_PACKAGES, blockedPackages.keys.toSet())
            .putStringSet(KEY_BLOCKED_LABELS, encodedLabels)
            .putString(KEY_REMAINING_LABEL, remainingLabel)
            .apply()
    }

    fun isBlockingActive(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BLOCKING_ACTIVE, false)
    }

    fun getBlockedPackages(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_BLOCKED_PACKAGES, emptySet()) ?: emptySet()
    }

    fun getAppLabelForPackage(context: Context, packageName: String): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val entries = prefs.getStringSet(KEY_BLOCKED_LABELS, emptySet()) ?: emptySet()
        for (entry in entries) {
            val idx = entry.indexOf('|')
            if (idx > 0 && entry.substring(0, idx) == packageName) {
                return entry.substring(idx + 1)
            }
        }
        return packageName
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        return try {
            val expectedComponent = ComponentName(context, FocusAppBlockerService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val componentName = ComponentName.unflattenFromString(splitter.next())
                if (componentName == expectedComponent) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun resolvePackageName(rawNameOrPackage: String): String {
        val cleaned = rawNameOrPackage.trim().lowercase(Locale.US)
        if (cleaned.count { it == '.' } >= 2 && !cleaned.contains(" ")) {
            return cleaned
        }
        val known = mapOf(
            "instagram" to "com.instagram.android",
            "tiktok" to "com.zhiliaoapp.musically",
            "youtube" to "com.google.android.youtube",
            "discord" to "com.discord",
            "reddit" to "com.reddit.frontpage",
            "twitter" to "com.twitter.android",
            "x" to "com.twitter.android",
            "netflix" to "com.netflix.mediaclient",
            "snapchat" to "com.snapchat.android",
            "facebook" to "com.facebook.katana",
            "whatsapp" to "com.whatsapp",
            "twitch" to "tv.twitch.android.app",
            "steam" to "com.valvesoftware.android.steam.community",
            "telegram" to "org.telegram.messenger",
            "chrome" to "com.android.chrome"
        )
        for ((keyword, pkg) in known) {
            if (cleaned.contains(keyword)) return pkg
        }
        val slug = cleaned.substringBefore(".").replace(Regex("[^a-z0-9]"), "")
        return if (slug.isNotEmpty()) "com.$slug.android" else ""
    }
}
