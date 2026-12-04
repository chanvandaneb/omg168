package com.omg168.floatingplayer

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat

class YouTubeAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.packageName?.toString() == "com.google.android.youtube") {
            if (Settings.canDrawOverlays(this)) {
                val intent = Intent(this, FloatingPlayerService::class.java)
                ContextCompat.startForegroundService(this, intent)
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }
}
