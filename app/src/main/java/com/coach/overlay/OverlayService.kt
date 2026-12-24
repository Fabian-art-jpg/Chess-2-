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
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    companion object {
        private const val CHANNEL_ID = "coach_overlay_channel"
        private const val NOTIFICATION_ID = 1001
    }

    private var web: WebView? = null
    private var miniButton: View? = null
    private var wm: WindowManager? = null
    private var isMinimized = false

    inner class JS {
        @JavascriptInterface
        fun onMove(uci: String) {
            Log.d("COACH", "mov: $uci")
        }

        @JavascriptInterface
        fun minimize() {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                showMiniButton()
            }
        }

        @JavascriptInterface
        fun close() {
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
        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            webViewClient = WebViewClient()
            addJavascriptInterface(JS(), "AndroidJS")
            setBackgroundColor(0x00000000)
            loadUrl("file:///android_asset/board.html")
        }
        web = webView

        val density = resources.displayMetrics.density
        val width = (340 * density).toInt()
        val height = (520 * density).toInt()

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
    }

    private fun showMiniButton() {
        if (isMinimized) return
        isMinimized = true

        // Ocultar WebView
        web?.let {
            try { wm?.removeView(it) } catch (_: Exception) {}
        }

        // Crear botón flotante pequeño para restaurar
        val btn = Button(this).apply {
            text = "♟"
            textSize = 18f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#7c3aed"))
            setPadding(0, 0, 0, 0)
            val size = (56 * resources.displayMetrics.density).toInt()
            val params = android.widget.FrameLayout.LayoutParams(size, size)
            layoutParams = params
            elevation = 8f
            setOnClickListener {
                restoreMainView()
            }
        }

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

        miniButton = btn
        try {
            wm?.addView(btn, params)
        } catch (e: Exception) {
            Log.e("COACH", "Error adding mini button", e)
        }
    }

    private fun restoreMainView() {
        if (!isMinimized) return
        isMinimized = false

        miniButton?.let {
            try { wm?.removeView(it) } catch (_: Exception) {}
        }
        miniButton = null

        createMainView()
    }

    override fun onDestroy() {
        super.onDestroy()
        try { web?.let { wm?.removeView(it) } } catch (_: Exception) {}
        try { miniButton?.let { wm?.removeView(it) } } catch (_: Exception) {}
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
