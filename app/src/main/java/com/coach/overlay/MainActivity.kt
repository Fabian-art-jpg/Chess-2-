package com.coach.overlay

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val REQ_OVERLAY = 42

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#0b0e14")))

        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#0b0e14"))
            setPadding(dp(24), dp(40), dp(24), dp(48))
        }

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isFillViewport = true
            setBackgroundColor(Color.parseColor("#0b0e14"))
            addView(root, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }

        val badge = TextView(this).apply {
            text = "♟"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                colors = intArrayOf(Color.parseColor("#7c3aed"), Color.parseColor("#3b82f6"))
                orientation = GradientDrawable.Orientation.TL_BR
            }
            val s = dp(72)
            layoutParams = LinearLayout.LayoutParams(s, s).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(18) }
        }
        root.addView(badge)

        val title = TextView(this).apply {
            text = "COACH LIVE"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#a78bfa"))
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
        }
        root.addView(title, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val subtitle = TextView(this).apply {
            text = "TU ENTRENADOR DE AJEDREZ FLOTANTE"
            textSize = 11f
            setTextColor(Color.parseColor("#9aa7c4"))
            letterSpacing = 0.22f
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(22))
        }
        root.addView(subtitle, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val welcome = TextView(this).apply {
            text = "¡Bienvenido! Coach Live coloca un tablero de ajedrez flotante sobre cualquier app. " +
                   "Mueve tus piezas y recibe al instante la evaluación de Stockfish, la mejor jugada con una flecha verde " +
                   "y la jugada humana con una flecha azul. Cada movimiento se clasifica como teórico, brillante, genial, " +
                   "mejor, excelente, bueno, imprecisión, error, error grave u omisión. Personaliza colores, bordes, " +
                   "transparencia y neón desde la ventana de configuración del overlay; todo se guarda automáticamente."
            textSize = 14f
            setTextColor(Color.parseColor("#e8ecf6"))
            setLineSpacing(dp(4).toFloat(), 1f)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#141b2a"))
                setStroke(dp(1), Color.parseColor("#2a3550"))
            }
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        root.addView(welcome, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(24) })

        val start = Button(this).apply {
            text = "▶  INICIAR OVERLAY"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0b0e14"))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                colors = intArrayOf(Color.parseColor("#a78bfa"), Color.parseColor("#7c3aed"))
                orientation = GradientDrawable.Orientation.LEFT_RIGHT
            }
            setPadding(0, dp(16), 0, dp(16))
            setOnClickListener { launchOverlay() }
        }
        root.addView(start, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val hint = TextView(this).apply {
            text = "Se requiere permiso de “mostrar sobre otras apps”. Si el sistema lo pide, concédelo y vuelve a pulsar el botón."
            textSize = 11f
            setTextColor(Color.parseColor("#9aa7c4"))
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
        }
        root.addView(hint, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setContentView(scroll, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun launchOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Concede el permiso de overlay", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            try { startActivityForResult(intent, REQ_OVERLAY) } catch (_: Exception) {}
            return
        }
        val svc = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
        Toast.makeText(this, "Overlay iniciado", Toast.LENGTH_SHORT).show()
        moveTaskToBack(true)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_OVERLAY) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(this)) launchOverlay()
            else Toast.makeText(this, "Permiso denegado", Toast.LENGTH_SHORT).show()
        }
    }
}
