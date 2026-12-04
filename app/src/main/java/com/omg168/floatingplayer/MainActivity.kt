package com.omg168.floatingplayer

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var btnOverlay: Button
    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        btnOverlay = Button(this).apply {
            text = "Grant Display Over Other Apps (Required for Floating Player)"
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

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            addJavascriptInterface(YouTubeBridge(), "Omg168Bridge")
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return false
                    val videoId = extractYouTubeId(url)
                    if (videoId != null) {
                        startFloatingService(videoId)
                        return true
                    }
                    return false
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.evaluateJavascript(
                        """
                        (function() {
                          if (window.__omg168Hooked) return;
                          window.__omg168Hooked = true;
                          document.addEventListener('click', function(e) {
                            var a = e.target && e.target.closest ? e.target.closest('a[href]') : null;
                            if (!a) return;
                            var href = a.getAttribute('href') || '';
                            var m = href.match(/(?:v=|\/shorts\/)([a-zA-Z0-9_-]{11})/);
                            if (m && m[1]) {
                              e.preventDefault();
                              e.stopPropagation();
                              Omg168Bridge.onVideoClicked(m[1]);
                            }
                          }, true);
                        })();
                        """.trimIndent(),
                        null
                    )
                }
            }
            loadUrl("https://m.youtube.com")
        }

        layout.addView(btnOverlay)
        layout.addView(
            webView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        setContentView(layout)

        handleShareIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        btnOverlay.visibility = if (Settings.canDrawOverlays(this)) View.GONE else View.VISIBLE
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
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

    inner class YouTubeBridge {
        @JavascriptInterface
        fun onVideoClicked(videoId: String) {
            runOnUiThread {
                startFloatingService(videoId)
            }
        }
    }
}
