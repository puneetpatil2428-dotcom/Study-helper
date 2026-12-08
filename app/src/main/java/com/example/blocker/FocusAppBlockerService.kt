package com.example.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.MainActivity
import com.example.notifications.StudySyncNotificationHelper

class FocusAppBlockerService : AccessibilityService() {

    private var lastRedirectTimestampMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!FocusBlockerPrefs.isBlockingActive(this)) return

        val foregroundPkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if (foregroundPkg == applicationContext.packageName ||
            foregroundPkg == "com.android.systemui" ||
            foregroundPkg == "android"
        ) {
            return
        }

        val blockedPackages = FocusBlockerPrefs.getBlockedPackages(this)
        val matched = blockedPackages.contains(foregroundPkg) ||
            (foregroundPkg == "com.ss.android.ugc.trill" && blockedPackages.contains("com.zhiliaoapp.musically"))
        if (!matched) return

        val now = System.currentTimeMillis()
        if (now - lastRedirectTimestampMs < 700L) return
        lastRedirectTimestampMs = now

        val label = FocusBlockerPrefs.getAppLabelForPackage(this, foregroundPkg)
        StudySyncNotificationHelper.notifyBlockedAppIntercepted(this, label)
        performGlobalAction(GLOBAL_ACTION_HOME)

        val shieldIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(FocusBlockerPrefs.EXTRA_BLOCKED_APP_NAME, label)
            putExtra(FocusBlockerPrefs.EXTRA_BLOCKED_PACKAGE, foregroundPkg)
        }
        startActivity(shieldIntent)
    }

    override fun onInterrupt() {
        // No ongoing audio/haptic feedback to interrupt.
    }
}
