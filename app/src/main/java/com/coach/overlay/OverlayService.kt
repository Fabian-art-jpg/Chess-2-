package com.coach.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    companion object {
        private const val CHANNEL_ID = "coach_overlay_channel"
        private const val NOTIFICATION_ID = 1001
    }

    private var web: WebView? = null
    private var wm: WindowManager? = null
    private var isMinimized = false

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
            minimize()
        }
        @JavascriptInterface
        fun onClose() {
            stopSelf()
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

        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            addJavascriptInterface(JS(), "AndroidJS")
            setBackgroundColor(0x00000000)
            loadUrl("file:///android_asset/board.html")
        }
        web = webView

        val density = resources.displayMetrics.density
        val width = (340 * density).toInt()
        val height = (560 * density).toInt()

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
            wm?.addView(webView, params)
        } catch (e: Exception) {
            Log.e("COACH", "Error adding view", e)
        }

        return START_STICKY
    }

    private fun minimize() {
        if (isMinimized) {
            // Restaurar tamaño completo
            val webView = web ?: return
            val density = resources.displayMetrics.density
            val width = (340 * density).toInt()
            val height = (560 * density).toInt()
            val params = webView.layoutParams as WindowManager.LayoutParams
            params.width = width
            params.height = height
            wm?.updateViewLayout(webView, params)
            isMinimized = false
        } else {
            // Minimizar a solo título
            val webView = web ?: return
            val density = resources.displayMetrics.density
            val width = (340 * density).toInt()
            val height = (50 * density).toInt()
            val params = webView.layoutParams as WindowManager.LayoutParams
            params.width = width
            params.height = height
            wm?.updateViewLayout(webView, params)
            isMinimized = true
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            web?.let { wm?.removeView(it) }
        } catch (_: Exception) {}
        web = null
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
