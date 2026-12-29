package com.kayview.charger

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    companion object {
        const val ACTION_UPDATE = "com.kayview.charger.UPDATE_SIGNAL"
        private const val CHANNEL_ID = "kayview_overlay"
        private const val NOTIFICATION_ID = 4301
    }

    private lateinit var windowManager: WindowManager
    private var ball: TextView? = null
    private var panel: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var signal = "WAIT"
    private var pair = "—"
    private var confidence = 0
    private var status = "IDLE"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, makeNotification())
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBall()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_UPDATE) {
            signal = intent.getStringExtra("signal") ?: "WAIT"
            pair = intent.getStringExtra("pair") ?: "—"
            confidence = intent.getIntExtra("confidence", 0).coerceIn(0, 100)
            status = intent.getStringExtra("status") ?: "IDLE"
            refreshViews()
        }
        return START_STICKY
    }

    private fun showBall() {
        if (ball != null) return
        val view = TextView(this).apply {
            text = "KV"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(105, 45, 190))
            elevation = 12f
            setOnClickListener { togglePanel() }
        }
        val params = WindowManager.LayoutParams(
            58, 58,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 220
        }
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragged = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = params.x; startY = params.y
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) > 5 || kotlin.math.abs(dy) > 5) dragged = true
                    params.x = startX + dx; params.y = startY + dy
                    windowManager.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) togglePanel()
                    else {
                        val screenWidth = resources.displayMetrics.widthPixels
                        params.x = if (params.x + 58 / 2 < screenWidth / 2) 0 else screenWidth - 58
                        windowManager.updateViewLayout(view, params)
                    }
                    true
                }
                else -> false
            }
        }
        ball = view
        windowManager.addView(view, params)
    }

    private fun togglePanel() {
        if (panel != null) {
            try { windowManager.removeView(panel) } catch (_: Exception) {}
            panel = null
            return
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            setBackgroundColor(Color.rgb(25, 18, 42))
            elevation = 16f
        }
        val heading = label("KAYVIEW  ·  SIGNAL", 15f, Color.WHITE)
        val signalView = label("", 22f, Color.rgb(190, 140, 255))
        val details = label("", 14f, Color.LTGRAY)
        val close = label("CLOSE", 12f, Color.WHITE).apply {
            setPadding(0, 12, 0, 0)
            setOnClickListener { togglePanel() }
        }
        box.addView(heading); box.addView(signalView); box.addView(details); box.addView(close)
        val p = WindowManager.LayoutParams(
            245, WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 85; y = 230 }
        panel = box
        panelParams = p
        windowManager.addView(box, p)
        refreshViews()
        box.tag = Pair(signalView, details)
    }

    private fun refreshViews() {
        ball?.text = if (signal.equals("BUY", true) || signal.equals("LONG", true)) "KV +" else
            if (signal.equals("SELL", true) || signal.equals("SHORT", true)) "KV −" else "KV"
        val current = panel ?: return
        @Suppress("UNCHECKED_CAST")
        val views = current.tag as? Pair<TextView, TextView> ?: return
        views.first.text = signal.uppercase()
        views.second.text = "$pair   ·   CONF $confidence%\n$status"
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID, "KAYVIEW floating scanner", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun makeNotification(): Notification {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val pending = PendingIntent.getActivity(
            this, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID)
            else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setContentTitle("KAYVIEW overlay active")
            .setContentText("Floating signal display is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        try { ball?.let { windowManager.removeView(it) } } catch (_: Exception) {}
        try { panel?.let { windowManager.removeView(it) } } catch (_: Exception) {}
        ball = null; panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
