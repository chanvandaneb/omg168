package com.omg168.floatingplayer

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat

class FloatingPlayerService : Service() {

    companion object {
        const val EXTRA_VIDEO_ID = "video_id"
        private const val CHANNEL_ID = "omg168_floating_channel"
        private const val NOTIF_ID = 168
        private const val BRIDGE_BASE = "https://floating-youtube-player.chanvandaoneone.workers.dev/"
    }

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var playerContainer: FrameLayout? = null
    private var webView: WebView? = null
    private var isPlayerVisible = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("omg168 Floating Player")
            .setContentText("Floating bubble active")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
        startForeground(NOTIF_ID, notification)
        showBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val videoId = intent?.getStringExtra(EXTRA_VIDEO_ID)
        if (!videoId.isNullOrBlank()) {
            openPlayer(videoId)
        }
        return START_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showBubble() {
        if (bubbleView != null) return

        val bubble = TextView(this).apply {
            text = "▶"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E11D48"))
            }
        }

        val sizePx = (52 * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 300
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    windowManager.updateViewLayout(bubble, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePlayer()
                    true
                }
                else -> false
            }
        }

        bubbleView = bubble
        windowManager.addView(bubble, params)
    }

    private fun togglePlayer() {
        if (isPlayerVisible) {
            playerContainer?.visibility = View.GONE
            isPlayerVisible = false
        } else {
            openPlayer(null)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun openPlayer(videoId: String?) {
        if (playerContainer == null) {
            val container = FrameLayout(this).apply {
                setBackgroundColor(Color.parseColor("#0F0F10"))
            }
            val wv = WebView(this).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                webViewClient = WebViewClient()
            }
            container.addView(
                wv,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )

            val closeBtn = TextView(this).apply {
                text = "✕"
                textSize = 14f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#AA000000"))
                }
                setOnClickListener {
                    playerContainer?.visibility = View.GONE
                    isPlayerVisible = false
                }
            }
            val closeSize = (28 * resources.displayMetrics.density).toInt()
            val closeParams = FrameLayout.LayoutParams(closeSize, closeSize).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = (6 * resources.displayMetrics.density).toInt()
                rightMargin = (6 * resources.displayMetrics.density).toInt()
            }
            container.addView(closeBtn, closeParams)

            val widthPx = (340 * resources.displayMetrics.density).toInt()
            val heightPx = (220 * resources.displayMetrics.density).toInt()
            val params = WindowManager.LayoutParams(
                widthPx,
                heightPx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = 140
            }

            playerContainer = container
            webView = wv
            windowManager.addView(container, params)
        }

        playerContainer?.visibility = View.VISIBLE
        isPlayerVisible = true
        val targetUrl = if (videoId != null) "${BRIDGE_BASE}?v=$videoId" else BRIDGE_BASE
        webView?.loadUrl(targetUrl)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "omg168 Floating Player",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bubbleView?.let { windowManager.removeView(it) }
        playerContainer?.let { windowManager.removeView(it) }
    }
}
