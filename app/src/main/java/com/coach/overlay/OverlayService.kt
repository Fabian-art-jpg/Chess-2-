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
import android.view.MotionEvent
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import java.io.File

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
    private var mainParams: WindowManager.LayoutParams? = null

    inner class JS {
        @JavascriptInterface fun onMove(uci: String) { Log.d("COACH", "mov: $uci") }
        @JavascriptInterface fun onUndo() { Log.d("COACH", "undo") }
        @JavascriptInterface fun onReset() { Log.d("COACH", "reset") }
        @JavascriptInterface fun onMinimize() {
            android.os.Handler(android.os.Looper.getMainLooper()).post { toggleMinimize() }
        }
        @JavascriptInterface fun onClose() {
            android.os.Handler(android.os.Looper.getMainLooper()).post { stopSelf() }
        }
@JavascriptInterface fun getSettings(): String {
    val sfEnabled = SettingsManager.isSfEnabled(this@OverlayService)
    val sfMode = SettingsManager.getSfMode(this@OverlayService)
    val sfDepth = SettingsManager.getSfDepth(this@OverlayService)
    val sfAnalysis = SettingsManager.getSfAnalysis(this@OverlayService)
    val maiaMode = SettingsManager.getMaiaMode(this@OverlayService)
    val maiaElo = SettingsManager.getMaiaElo(this@OverlayService)
    val personality = SettingsManager.getPersonality(this@OverlayService)
    return """{"sfEnabled":$sfEnabled,"sfMode":"$sfMode","sfDepth":$sfDepth,"sfAnalysis":"$sfAnalysis","maiaMode":"$maiaMode","maiaElo":$maiaElo,"personality":"$personality"}"""
}
        @JavascriptInterface fun saveSetting(key: String, value: String) {
            when(key) {
                "personality" -> SettingsManager.setPersonality(this@OverlayService, value)
                "sfEnabled" -> SettingsManager.setSfEnabled(this@OverlayService, value.toBoolean())
                "sfMode" -> SettingsManager.setSfMode(this@OverlayService, value)
                "sfDepth" -> SettingsManager.setSfDepth(this@OverlayService, value.toInt())
                "sfAnalysis" -> SettingsManager.setSfAnalysis(this@OverlayService, value)
                "maiaMode" -> SettingsManager.setMaiaMode(this@OverlayService, value)
                "maiaElo" -> SettingsManager.setMaiaElo(this@OverlayService, value.toInt())
            }
        }
        @JavascriptInterface fun saveSetting(key: String, value: Boolean) {
            if(key=="sfEnabled")SettingsManager.setSfEnabled(this@OverlayService,value)
        }
        @JavascriptInterface fun saveSetting(key: String, value: Int) {
            when(key){
                "sfDepth"->SettingsManager.setSfDepth(this@OverlayService,value)
                "maiaElo"->SettingsManager.setMaiaElo(this@OverlayService,value)
            }
        }
        @JavascriptInterface fun downloadFile(type: String, url: String) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                try {
                    val dir = File(filesDir, "engines")
                    if(!dir.exists())dir.mkdirs()
                    val file = File(dir, if(type=="stockfish")"stockfish.js" else "maia.onnx")
                    val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 30000
                    conn.readTimeout = 60000
                    conn.inputStream.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if(type=="stockfish")SettingsManager.setSfDownloaded(this@OverlayService,true)
                    else SettingsManager.setMaiaDownloaded(this@OverlayService,true)
                    web?.evaluateJavascript("onDownloadComplete('$type',true)", null)
                } catch(e: Exception) {
                    Log.e("COACH","download error",e)
                    web?.evaluateJavascript("onDownloadComplete('$type',false)", null)
                }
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
            settings.allowUniversalAccessFromFileURLs = true
            settings.allowFileAccessFromFileURLs = true
            webViewClient = WebViewClient()
            addJavascriptInterface(JS(), "AndroidJS")
            setBackgroundColor(Color.TRANSPARENT)
            loadUrl("file:///android_asset/board.html")
        }
        web = webView
        frame.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val btnMinimize = Button(this).apply {
            text = "−"; textSize = 18f; setTextColor(Color.BLACK)
            setBackgroundColor(Color.parseColor("#fbbf24")); setPadding(0,0,0,0)
            val size = (36 * density).toInt()
            layoutParams = FrameLayout.LayoutParams(size, size).apply {
                gravity = Gravity.TOP or Gravity.END
                marginEnd = (8 * density).toInt(); topMargin = (8 * density).toInt()
            }
            setOnClickListener { toggleMinimize() }
        }
        val btnClose = Button(this).apply {
            text = "✕"; textSize = 18f; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#ef4444")); setPadding(0,0,0,0)
            val size = (36 * density).toInt()
            layoutParams = FrameLayout.LayoutParams(size, size).apply {
                gravity = Gravity.TOP or Gravity.END
                marginEnd = (50 * density).toInt(); topMargin = (8 * density).toInt()
            }
            setOnClickListener { stopSelf() }
        }
        frame.addView(btnMinimize)
        frame.addView(btnClose)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            width, height, layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 200 }
        mainParams = params

        try { wm?.addView(frame, params) } catch (e: Exception) { Log.e("COACH", "add view", e) }
    }

    private fun createMiniButton() {
        val density = resources.displayMetrics.density
        val size = (56 * density).toInt()
        val btn = Button(this).apply {
            text = "♟"; textSize = 24f; setTextColor(Color.WHITE)
            setPadding(0,0,0,0)
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#7c3aed"))
            }
            background = bg
            elevation = 8f
            layoutParams = FrameLayout.LayoutParams(size, size)
        }
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            size, size,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 200 }

        var initX = 0f; var initY = 0f; var startX = 0; var startY = 0; var moved = false
        btn.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = event.rawX; initY = event.rawY
                    startX = params.x; startY = params.y; moved = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initX
                    val dy = event.rawY - initY
                    if (Math.abs(dx) > 10 * density || Math.abs(dy) > 10 * density) moved = true
                    params.x = startX + dx.toInt()
                    params.y = startY + dy.toInt()
                    try { wm?.updateViewLayout(v, params) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleMinimize()
                    true
                }
                else -> false
            }
        }
        miniButton = btn
        try { wm?.addView(btn, params) } catch (e: Exception) { Log.e("COACH", "mini", e) }
    }

    private fun toggleMinimize() {
        if (isMinimized) {
            miniButton?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
            miniButton = null
            val frame = container ?: return
            val params = mainParams ?: return
            try { wm?.addView(frame, params) } catch (e: Exception) { Log.e("COACH", "restore", e) }
            isMinimized = false
        } else {
            container?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
            createMiniButton()
            isMinimized = true
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { container?.let { wm?.removeView(it) } } catch (_: Exception) {}
        try { miniButton?.let { wm?.removeView(it) } } catch (_: Exception) {}
        container = null; web = null; miniButton = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Coach Overlay", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Overlay de ajedrez activo" }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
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
