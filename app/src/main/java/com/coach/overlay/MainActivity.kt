package com.coach.overlay

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Necesitas el permiso de overlay", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            finish()
            return
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 100, 40, 40)
            setBackgroundColor(0xFF0b0e14.toInt())
        }

        val startBtn = Button(this).apply {
            text = "▶️ Iniciar Overlay"
            setPadding(0, 20, 0, 20)
            setBackgroundColor(0xFFa78bfa.toInt())
            setTextColor(0xFF0b0e14.toInt())
            setOnClickListener {
                val serviceIntent = Intent(this@MainActivity, OverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
                Toast.makeText(this@MainActivity, "Overlay iniciado", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        val settingsBtn = Button(this).apply {
            text = "⚙️ Configuración"
            setPadding(0, 20, 0, 20)
            setBackgroundColor(0xFF1e293b.toInt())
            setTextColor(0xFFa78bfa.toInt())
            setOnClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
        }

        layout.addView(startBtn)
        layout.addView(settingsBtn)
        setContentView(layout)
    }
}
