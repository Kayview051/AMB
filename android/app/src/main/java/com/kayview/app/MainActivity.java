package com.kayview.charger

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.ViewGroup
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(13, 10, 24))
        }
        val title = TextView(this).apply {
            text = "KAYVIEW CHARGER  ·  ANDROID OVERLAY"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(18, 18, 18, 12)
        }
        val overlayButton = Button(this).apply {
            text = "ENABLE FLOATING KV BALL"
            setOnClickListener { requestOverlayAndStart() }
        }
        root.addView(title)
        root.addView(overlayButton)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(KVJavascriptBridge(this@MainActivity), "KVAndroid")
            loadUrl("file:///android_asset/index.html")
        }
        root.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun requestOverlayAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }
        val serviceIntent = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent)
        else startService(serviceIntent)
    }

    override fun onResume() {
        super.onResume()
        if (::webView.isInitialized) {
            webView.evaluateJavascript(
                "window.KVOverlay && window.KVOverlay.setReady(true);", null
            )
        }
    }
}

class KVJavascriptBridge(private val activity: Activity) {
    @JavascriptInterface
    fun updateSignal(signal: String, pair: String, confidence: Int, status: String) {
        val safeConfidence = confidence.coerceIn(0, 100)
        val intent = Intent(activity, OverlayService::class.java).apply {
            action = OverlayService.ACTION_UPDATE
            putExtra("signal", signal.take(20))
            putExtra("pair", pair.take(30))
            putExtra("confidence", safeConfidence)
            putExtra("status", status.take(30))
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            activity.startForegroundService(intent)
        } else {
            activity.startService(intent)
        }
    }
}
