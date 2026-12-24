package com.coach.overlay
import android.app.Service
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

class OverlayService : Service() {
    private lateinit var web: WebView
    private lateinit var wm: WindowManager

    inner class JS {
        @JavascriptInterface fun onMove(u: String) { Log.d("COACH", "mov: $u") }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            webViewClient = WebViewClient()
            addJavascriptInterface(JS(), "AndroidJS")
            loadUrl("file:///android_asset/board.html")
        }
        val d = resources.displayMetrics.density
        val w = (360 * d).toInt()
        val lp = WindowManager.LayoutParams(
            w, (w + 150 * d).toInt(),
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 120 }
        wm.addView(web, lp)
        return START_STICKY
    }

    override fun onDestroy() { if (::web.isInitialized) wm.removeView(web) }
}
