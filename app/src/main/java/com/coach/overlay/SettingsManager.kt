package com.coach.overlay

import android.content.Context
import android.content.SharedPreferences

object SettingsManager {
    private const val PREFS_NAME = "coach_live_settings"
    
    // Stockfish
    const val KEY_SF_DEPTH = "sf_depth"
    const val KEY_SF_MODE = "sf_mode" // "continuous" o "after_move"
    const val KEY_SF_ENABLED = "sf_enabled"
    
    // Maia
    const val KEY_MAIA_MODE = "maia_mode" // "online" o "local"
    const val KEY_MAIA_ELO = "maia_elo"
    const val KEY_MAIA_DOWNLOADED = "maia_downloaded"
    
    // Valores por defecto
    const val DEFAULT_SF_DEPTH = 18
    const val DEFAULT_SF_MODE = "after_move"
    const val DEFAULT_SF_ENABLED = true
    const val DEFAULT_MAIA_MODE = "online"
    const val DEFAULT_MAIA_ELO = 1500
    const val DEFAULT_MAIA_DOWNLOADED = false

    const val KEY_SF_ANALYSIS = "sf_analysis"
    const val KEY_SF_DOWNLOADED = "sf_downloaded"
    const val DEFAULT_SF_ANALYSIS = "after_move"
    const val DEFAULT_SF_DOWNLOADED = false
    const val KEY_PERSONALITY = "personality"
    const val DEFAULT_PERSONALITY = "normal"
    
    fun getPersonality(context: Context): String =
        prefs(context).getString(KEY_PERSONALITY, DEFAULT_PERSONALITY) ?: DEFAULT_PERSONALITY
    fun setPersonality(context: Context, v: String) =
        prefs(context).edit().putString(KEY_PERSONALITY, v).apply()
    fun getSfAnalysis(context: Context): String =
        prefs(context).getString(KEY_SF_ANALYSIS, DEFAULT_SF_ANALYSIS) ?: DEFAULT_SF_ANALYSIS
    fun setSfAnalysis(context: Context, mode: String) =
        prefs(context).edit().putString(KEY_SF_ANALYSIS, mode).apply()
    
    fun isSfDownloaded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SF_DOWNLOADED, DEFAULT_SF_DOWNLOADED)
    fun setSfDownloaded(context: Context, downloaded: Boolean) =
        prefs(context).edit().putBoolean(KEY_SF_DOWNLOADED, downloaded).apply()
    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    // Stockfish
    fun getSfDepth(context: Context): Int =
        prefs(context).getInt(KEY_SF_DEPTH, DEFAULT_SF_DEPTH)
    fun setSfDepth(context: Context, depth: Int) =
        prefs(context).edit().putInt(KEY_SF_DEPTH, depth).apply()
    
    fun getSfMode(context: Context): String =
        prefs(context).getString(KEY_SF_MODE, DEFAULT_SF_MODE) ?: DEFAULT_SF_MODE
    fun setSfMode(context: Context, mode: String) =
        prefs(context).edit().putString(KEY_SF_MODE, mode).apply()
    
    fun isSfEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SF_ENABLED, DEFAULT_SF_ENABLED)
    fun setSfEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SF_ENABLED, enabled).apply()
    
    // Maia
    fun getMaiaMode(context: Context): String =
        prefs(context).getString(KEY_MAIA_MODE, DEFAULT_MAIA_MODE) ?: DEFAULT_MAIA_MODE
    fun setMaiaMode(context: Context, mode: String) =
        prefs(context).edit().putString(KEY_MAIA_MODE, mode).apply()
    
    fun getMaiaElo(context: Context): Int =
        prefs(context).getInt(KEY_MAIA_ELO, DEFAULT_MAIA_ELO)
    fun setMaiaElo(context: Context, elo: Int) =
        prefs(context).edit().putInt(KEY_MAIA_ELO, elo).apply()
    
    fun isMaiaDownloaded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MAIA_DOWNLOADED, DEFAULT_MAIA_DOWNLOADED)
    fun setMaiaDownloaded(context: Context, downloaded: Boolean) =
        prefs(context).edit().putBoolean(KEY_MAIA_DOWNLOADED, downloaded).apply()
}
