package com.omg168.floatingplayer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
        }

        val title = TextView(this).apply {
            text = "omg168 Floating Player"
            textSize = 20f
        }

        val btnOverlay = Button(this).apply {
            text = "1. Grant Display Over Other Apps"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                }
            }
        }

        val btnAccessibility = Button(this).apply {
            text = "2. Enable YouTube Auto-Detect (Accessibility)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. Start Floating Bubble"
            setOnClickListener {
                startFloatingService(null)
            }
        }

        layout.addView(title)
        layout.addView(btnOverlay)
        layout.addView(btnAccessibility)
        layout.addView(btnStart)
        setContentView(layout)

        handleShareIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            val videoId = extractYouTubeId(sharedText) ?: return
            startFloatingService(videoId)
            finish()
        }
    }

    private fun startFloatingService(videoId: String?) {
        if (!Settings.canDrawOverlays(this)) return
        val serviceIntent = Intent(this, FloatingPlayerService::class.java).apply {
            if (videoId != null) putExtra(FloatingPlayerService.EXTRA_VIDEO_ID, videoId)
        }
        ContextCompat.startForegroundService(this, serviceIntent)
    }

    private fun extractYouTubeId(text: String): String? {
        val regex = Regex("(?:v=|youtu\\.be/|shorts/)([a-zA-Z0-9_-]{11})")
        return regex.find(text)?.groupValues?.getOrNull(1)
    }
}
