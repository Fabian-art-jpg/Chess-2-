package com.coach.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    companion object {
        private const val CHANNEL_ID = "coach_overlay_channel"
        private const val NOTIFICATION_ID = 1001
    }

    private var web: WebView? = null
    private var container: FrameLayout? = null
    private var miniButton: Button? = null
    private var wm: WindowManager? = null
    private var isMinimized = false
    private var miniButton: Button? = null

    inner class JS {
        @JavascriptInterface
        fun onMove(uci: String) {
            Log.d("COACH", "mov: $uci")
        }
        @JavascriptInterface
        fun onUndo() {
            Log.d("COACH", "undo")
        }
        @JavascriptInterface
        fun onReset() {
            Log.d("COACH", "reset")
        }
        @JavascriptInterface
        fun onMinimize() {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                toggleMinimize()
            }
        }
        @JavascriptInterface
        fun onClose() {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                stopSelf()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createMainView()
        return START_STICKY
    }

    private fun createMainView() {
        val density = resources.displayMetrics.density
        val width = (340 * density).toInt()
        val height = (560 * density).toInt()

        val frame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0b0e14"))
        }
        container = frame

        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            addJavascriptInterface(JS(), "AndroidJS")
            setBackgroundColor(Color.TRANSPARENT)
            loadUrl("file:///android_asset/board.html")
        }
        web = webView

        val webParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        frame.addView(webView, webParams)

        val btnMinimize = Button(this).apply {
            text = "−"
            textSize = 18f
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.parseColor("#fbbf24"))
            setPadding(0, 0, 0, 0)
            val size = (36 * density).toInt()
            val params = FrameLayout.LayoutParams(size, size).apply {
                gravity = Gravity.TOP or Gravity.END
                marginEnd = (8 * density).toInt()
                topMargin = (8 * density).toInt()
            }
            layoutParams = params
            setOnClickListener {
                toggleMinimize()
            }
        }

        val btnClose = Button(this).apply {
            text = "✕"
            textSize = 18f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#ef4444"))
            setPadding(0, 0, 0, 0)
            val size = (36 * density).toInt()
            val params = FrameLayout.LayoutParams(size, size).apply {
                gravity = Gravity.TOP or Gravity.END
                marginEnd = (50 * density).toInt()
                topMargin = (8 * density).toInt()
            }
            layoutParams = params
            setOnClickListener {
                stopSelf()
            }
        }

        frame.addView(btnMinimize)
        frame.addView(btnClose)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            width, height,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 200
        }

        try {
            wm?.addView(frame, params)
        } catch (e: Exception) {
            Log.e("COACH", "Error adding view", e)
        }
    }

    private fun createMiniButton() {
        val density = resources.displayMetrics.density
        val btn = Button(this).apply {
            text = "♟"
            textSize = 24f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#7c3aed"))
            setPadding(0, 0, 0, 0)
            val size = (56 * density).toInt()
            val params = FrameLayout.LayoutParams(size, size)
            layoutParams = params
            elevation = 8f
            setOnClickListener {
                toggleMinimize()
            }
        }
        miniButton = btn

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 200
        }

        try {
            wm?.addView(btn, params)
        } catch (e: Exception) {
            Log.e("COACH", "Error adding mini button", e)
        }
    }

private fun toggleMinimize() {
    val density = resources.displayMetrics.density
    if (isMinimized) {
        miniButton?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        miniButton = null
        container?.let {
            val params = it.layoutParams as? WindowManager.LayoutParams ?: return
            params.width = (340 * density).toInt()
            params.height = (560 * density).toInt()
            try { wm?.updateViewLayout(it, params) } catch (_: Exception) {}
        }
        isMinimized = false
    } else {
        container?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        val btn = Button(this).apply {
            text = "♟"; textSize = 24f; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#7c3aed"))
            setPadding(0,0,0,0)
            val s = (56 * density).toInt()
            layoutParams = FrameLayout.LayoutParams(s, s)
            elevation = 8f
            setOnClickListener { toggleMinimize() }
        }
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 200 }
        miniButton = btn
        try { wm?.addView(btn, params) } catch (e: Exception) { Log.e("COACH", "mini", e) }
        isMinimized = true
    }
}

    override fun onDestroy() {
        super.onDestroy()
        try {
            container?.let { wm?.removeView(it) }
        } catch (_: Exception) {}
        try {
            miniButton?.let { wm?.removeView(it) }
        } catch (_: Exception) {}
        container = null
        web = null
        miniButton = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Coach Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene el overlay de ajedrez activo"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification() =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Coach Live")
            .setContentText("Overlay de ajedrez activo")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
}
