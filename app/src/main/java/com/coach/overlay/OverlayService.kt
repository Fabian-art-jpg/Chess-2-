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
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class OverlayService : Service() {

    companion object {
        private const val CHANNEL_ID = "coach_overlay_channel"
        private const val NOTIFICATION_ID = 1001
        private const val HOST = "coach.local"
        private val CDN_BASES = listOf(
            "https://github.com/nmrugg/stockfish.js/releases/download/v19.0.2/",
            "https://cdn.jsdelivr.net/npm/stockfish@19/",
            "https://cdn.jsdelivr.net/npm/stockfish@19/src/",
            "https://cdn.jsdelivr.net/npm/stockfish@latest/",
            "https://cdn.jsdelivr.net/npm/stockfish@latest/src/"
        )
    }

    private var web: WebView? = null
    private var container: FrameLayout? = null
    private var miniButton: Button? = null
    private var wm: WindowManager? = null
    private var isMinimized = false
    private var mainParams: WindowManager.LayoutParams? = null
    private val progress = ConcurrentHashMap<String, Int>()
    private val locks = ConcurrentHashMap<String, Any>()

    inner class JS {
        @JavascriptInterface fun onMove(uci: String) { Log.d("COACH", "mov: $uci") }
        @JavascriptInterface fun onUndo() {}
        @JavascriptInterface fun onReset() {}
        @JavascriptInterface fun onMinimize() {
            android.os.Handler(android.os.Looper.getMainLooper()).post { toggleMinimize() }
        }
        @JavascriptInterface fun onClose() {
            android.os.Handler(android.os.Looper.getMainLooper()).post { stopSelf() }
        }
        @JavascriptInterface fun getSettings(): String = SettingsManager.getJSON(this@OverlayService)
        @JavascriptInterface fun saveSetting(key: String, value: String) {
            SettingsManager.setKey(this@OverlayService, key, value)
        }
        @JavascriptInterface fun getSfProgress(name: String): Int = progress[name] ?: -1
        @JavascriptInterface fun sfFileReady(name: String): Boolean {
            val f = File(sfDir(), name); return f.exists() && f.length() > 0
        }
        @JavascriptInterface fun prefetchSf(name: String) {
            Thread {
                val ok = try { ensureSf(name); true } catch (_: Exception) { false }
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    web?.evaluateJavascript("window.onSfPrefetched && window.onSfPrefetched('$name', $ok)", null)
                }
            }.start()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (container != null) return START_STICKY
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createMainView()
        return START_STICKY
    }

    private fun sfDir(): File = File(cacheDir, "sf").apply { mkdirs() }

    private fun ensureSf(name: String): File {
        val dir = sfDir()
        val out = File(dir, name)
        if (out.exists() && out.length() > 0) return out
        val lock = locks.getOrPut(name) { Any() }
        synchronized(lock) {
            if (out.exists() && out.length() > 0) return out
            var lastErr: Exception? = null
            for (base in CDN_BASES) {
                var conn: HttpURLConnection? = null
                try {
                    progress[name] = 0
                    conn = URL(base + name).openConnection() as HttpURLConnection
                    conn.instanceFollowRedirects = true
                    conn.connectTimeout = 30000
                    conn.readTimeout = 180000
                    conn.requestMethod = "GET"
                    conn.setRequestProperty("User-Agent", "CoachLive/1.0")
                    val code = conn.responseCode
                    if (code != 200) { conn.disconnect(); continue }
                    val total = conn.contentLengthLong
                    val tmp = File(dir, "$name.tmp")
                    conn.inputStream.use { input ->
                        tmp.outputStream().use { output ->
                            val buf = ByteArray(1 shl 16)
                            var done = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                output.write(buf, 0, n)
                                done += n
                                if (total > 0) progress[name] = ((done * 100) / total).toInt().coerceIn(0, 99)
                            }
                        }
                    }
                    conn.disconnect()
                    if (tmp.length() > 0) { tmp.renameTo(out); progress[name] = 100; return out }
                } catch (e: Exception) { lastErr = e; try { conn?.disconnect() } catch (_: Exception) {} }
            }
            progress[name] = -1
            throw lastErr ?: Exception("download failed: $name")
        }
    }

    private fun mimeFor(path: String): String = when {
        path.endsWith(".html") -> "text/html"
        path.endsWith(".js") -> "application/javascript"
        path.endsWith(".wasm") -> "application/wasm"
        path.endsWith(".css") -> "text/css"
        path.endsWith(".png") -> "image/png"
        else -> "application/octet-stream"
    }

    private fun createMainView() {
        val density = resources.displayMetrics.density
        val width = (352 * density).toInt()
        val height = (640 * density).toInt()

        val frame = FrameLayout(this).apply { setBackgroundColor(Color.TRANSPARENT) }
        container = frame

        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.allowFileAccessFromFileURLs = true
            settings.allowUniversalAccessFromFileURLs = true
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.mediaPlaybackRequiresUserGesture = false
            overScrollMode = WebView.OVER_SCROLL_NEVER
            addJavascriptInterface(JS(), "AndroidJS")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    val uri = request?.url ?: return null
                    if (uri.host != HOST) return null
                    val path = uri.path ?: "/"
                    return try {
                        when {
                            path == "/" || path == "/board.html" ->
                                WebResourceResponse("text/html", "utf-8", assets.open("board.html"))
                            path.startsWith("/sf/") -> {
                                val name = path.removePrefix("/sf/")
                                val f = ensureSf(name)
                                WebResourceResponse(mimeFor(name), "utf-8", f.inputStream())
                            }
                            else -> WebResourceResponse(mimeFor(path), "utf-8", assets.open(path.removePrefix("/")))
                        }
                    } catch (e: Exception) {
                        Log.e("COACH", "intercept $path", e)
                        WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0)))
                    }
                }
            }
            setBackgroundColor(Color.TRANSPARENT)
            loadUrl("https://$HOST/board.html")
        }
        web = webView
        frame.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            width, height, layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 12; y = 110 }
        mainParams = params
        try { wm?.addView(frame, params) } catch (e: Exception) { Log.e("COACH", "add view", e) }
    }

    private fun createMiniButton() {
        val density = resources.displayMetrics.density
        val size = (56 * density).toInt()
        val btn = Button(this).apply {
            text = "♟"; textSize = 24f; setTextColor(Color.WHITE); setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#7c3aed")) }
            elevation = 6f
            layoutParams = FrameLayout.LayoutParams(size, size)
        }
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(size, size, layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
            .apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 200 }
        var initX = 0f; var initY = 0f; var startX = 0; var startY = 0; var moved = false
        btn.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { initX = e.rawX; initY = e.rawY; startX = params.x; startY = params.y; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - initX; val dy = e.rawY - initY
                    if (Math.abs(dx) > 10 * density || Math.abs(dy) > 10 * density) moved = true
                    params.x = startX + dx.toInt(); params.y = startY + dy.toInt()
                    try { wm?.updateViewLayout(v, params) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> { if (!moved) toggleMinimize(); true }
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
            val f = container ?: return; val p = mainParams ?: return
            try { wm?.addView(f, p) } catch (e: Exception) { Log.e("COACH", "restore", e) }
            isMinimized = false
        } else {
            container?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
            createMiniButton(); isMinimized = true
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { container?.let { wm?.removeView(it) } } catch (_: Exception) {}
        try { miniButton?.let { wm?.removeView(it) } } catch (_: Exception) {}
        web?.destroy(); container = null; web = null; miniButton = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Coach Overlay", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Overlay de ajedrez activo" }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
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
