package com.coach.overlay

import android.app.AlertDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
            setBackgroundColor(0xFF0b0e14.toInt())
        }
        
        val scrollView = ScrollView(this)
        scrollView.addView(layout)
        setContentView(scrollView)
        
        // Título
        val title = TextView(this).apply {
            text = "⚙️ Configuración"
            textSize = 22f
            setTextColor(0xFFa78bfa.toInt())
            setPadding(0, 0, 0, 40)
        }
        layout.addView(title)
        
        // ===== STOCKFISH =====
        val sfTitle = TextView(this).apply {
            text = "🤖 Stockfish"
            textSize = 18f
            setTextColor(0xFF7dd3fc.toInt())
            setPadding(0, 20, 0, 10)
        }
        layout.addView(sfTitle)
        
        val sfEnabled = Switch(this).apply {
            text = "Activar Stockfish"
            isChecked = SettingsManager.isSfEnabled(this@SettingsActivity)
            setTextColor(0xFFdddddd.toInt())
            setOnCheckedChangeListener { _, isChecked ->
                SettingsManager.setSfEnabled(this@SettingsActivity, isChecked)
            }
        }
        layout.addView(sfEnabled)
        
        val depthLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 0)
        }
        val depthLabel = TextView(this).apply {
            text = "Profundidad: ${SettingsManager.getSfDepth(this@SettingsActivity)}"
            setTextColor(0xFFdddddd.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val depthSlider = SeekBar(this).apply {
            max = 30
            min = 1
            progress = SettingsManager.getSfDepth(this@SettingsActivity)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    depthLabel.text = "Profundidad: $progress"
                    SettingsManager.setSfDepth(this@SettingsActivity, progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        depthLayout.addView(depthLabel)
        depthLayout.addView(depthSlider)
        layout.addView(depthLayout)
        
        val modeLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 0)
        }
        val modeLabel = TextView(this).apply {
            text = "Modo:"
            setTextColor(0xFFdddddd.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val modeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@SettingsActivity, android.R.layout.simple_spinner_dropdown_item,
                arrayOf("Después de jugada", "Análisis continuo"))
            setSelection(if (SettingsManager.getSfMode(this@SettingsActivity) == "continuous") 1 else 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
            setOnItemSelectedListener(object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    SettingsManager.setSfMode(this@SettingsActivity, if (position == 0) "after_move" else "continuous")
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            })
        }
        modeLayout.addView(modeLabel)
        modeLayout.addView(modeSpinner)
        layout.addView(modeLayout)
        
        // ===== MAIA =====
        val maiaTitle = TextView(this).apply {
            text = "🧠 Maia"
            textSize = 18f
            setTextColor(0xFF7dd3fc.toInt())
            setPadding(0, 30, 0, 10)
        }
        layout.addView(maiaTitle)
        
        val maiaModeLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 0)
        }
        val maiaModeLabel = TextView(this).apply {
            text = "Modo:"
            setTextColor(0xFFdddddd.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val maiaModeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@SettingsActivity, android.R.layout.simple_spinner_dropdown_item,
                arrayOf("Internet (Lichess)", "Local (descargado)"))
            setSelection(if (SettingsManager.getMaiaMode(this@SettingsActivity) == "local") 1 else 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
            setOnItemSelectedListener(object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    val mode = if (position == 0) "online" else "local"
                    SettingsManager.setMaiaMode(this@SettingsActivity, mode)
                    if (mode == "local" && !SettingsManager.isMaiaDownloaded(this@SettingsActivity)) {
                        showDownloadDialog()
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            })
        }
        maiaModeLayout.addView(maiaModeLabel)
        maiaModeLayout.addView(maiaModeSpinner)
        layout.addView(maiaModeLayout)
        
        val eloLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 0)
        }
        val eloLabel = TextView(this).apply {
            text = "ELO: ${SettingsManager.getMaiaElo(this@SettingsActivity)}"
            setTextColor(0xFFdddddd.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val eloSlider = SeekBar(this).apply {
            max = 2000
            min = 1000
            progress = SettingsManager.getMaiaElo(this@SettingsActivity)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    eloLabel.text = "ELO: $progress"
                    SettingsManager.setMaiaElo(this@SettingsActivity, progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        eloLayout.addView(eloLabel)
        eloLayout.addView(eloSlider)
        layout.addView(eloLayout)
        
        val maiaStatus = TextView(this).apply {
            text = if (SettingsManager.isMaiaDownloaded(this@SettingsActivity)) "✅ Maia descargado" else "⚠️ Maia no descargado"
            setTextColor(if (SettingsManager.isMaiaDownloaded(this@SettingsActivity)) 0xFF27c93f.toInt() else 0xFFf2d33f.toInt())
            setPadding(0, 10, 0, 0)
        }
        layout.addView(maiaStatus)
        
        // Botón volver
        val backBtn = Button(this).apply {
            text = "← Volver"
            setPadding(0, 20, 0, 0)
            setBackgroundColor(0xFFa78bfa.toInt())
            setTextColor(0xFF0b0e14.toInt())
            setOnClickListener { finish() }
        }
        layout.addView(backBtn)
    }
    
    private fun showDownloadDialog() {
        AlertDialog.Builder(this)
            .setTitle("Descargar Maia local")
            .setMessage("Maia necesita descargar ~100MB. ¿Continuar?")
            .setPositiveButton("Descargar") { _, _ ->
                // TODO: implementar descarga real
                Toast.makeText(this, "Descarga iniciada (pendiente de implementar)", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}
