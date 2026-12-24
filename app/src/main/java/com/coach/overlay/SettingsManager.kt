package com.coach.overlay

import android.content.Context
import org.json.JSONObject

object SettingsManager {
    private const val PREFS = "coach_live_prefs"
    private const val KEY_JSON = "prefs_json"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getJSON(ctx: Context): String = prefs(ctx).getString(KEY_JSON, "{}") ?: "{}"

    private fun obj(ctx: Context): JSONObject =
        try { JSONObject(getJSON(ctx)) } catch (_: Exception) { JSONObject() }

    fun setKey(ctx: Context, key: String, value: String) {
        val o = obj(ctx)
        val parsed: Any = when {
            value == "true" || value == "false" -> value.toBoolean()
            value.toIntOrNull() != null && !value.contains(".") -> value.toInt()
            value.toDoubleOrNull() != null -> value.toDouble()
            else -> value
        }
        o.put(key, parsed)
        prefs(ctx).edit().putString(KEY_JSON, o.toString()).apply()
    }

    private fun getBool(ctx: Context, k: String, d: Boolean): Boolean {
        val v = obj(ctx).opt(k) ?: return d
        return when (v) {
            is Boolean -> v
            is Number -> v.toInt() != 0
            is String -> v == "1" || v.equals("true", true)
            else -> d
        }
    }
    private fun getInt(ctx: Context, k: String, d: Int): Int {
        val v = obj(ctx).opt(k) ?: return d
        return when (v) {
            is Number -> v.toInt()
            is String -> v.toIntOrNull() ?: d
            else -> d
        }
    }
    private fun getStr(ctx: Context, k: String, d: String): String {
        val v = obj(ctx).opt(k) ?: return d
        return v.toString().ifEmpty { d }
    }

    // API nueva (JSON) usada por el overlay
    fun getSfDepth(ctx: Context) = getInt(ctx, "depth", 3)
    fun setSfDepth(ctx: Context, v: Int) = setKey(ctx, "depth", v.toString())
    fun getPersonality(ctx: Context) = getStr(ctx, "mode", "normal")
    fun setPersonality(ctx: Context, v: String) = setKey(ctx, "mode", v)
    fun getMaiaElo(ctx: Context) = getInt(ctx, "elo", 1500)
    fun setMaiaElo(ctx: Context, v: Int) = setKey(ctx, "elo", v.toString())

    // Compatibilidad con código antiguo (SettingsActivity legacy)
    fun isSfEnabled(ctx: Context) = getBool(ctx, "sfEnabled", true)
    fun setSfEnabled(ctx: Context, v: Boolean) = setKey(ctx, "sfEnabled", v.toString())
    fun getSfMode(ctx: Context) = getStr(ctx, "sfMode", "online")
    fun setSfMode(ctx: Context, v: String) = setKey(ctx, "sfMode", v)
    fun getSfAnalysis(ctx: Context) = getStr(ctx, "sfAnalysis", "after_move")
    fun setSfAnalysis(ctx: Context, v: String) = setKey(ctx, "sfAnalysis", v)
    fun isSfDownloaded(ctx: Context) = getBool(ctx, "sfDownloaded", false)
    fun setSfDownloaded(ctx: Context, v: Boolean) = setKey(ctx, "sfDownloaded", v.toString())
    fun getMaiaMode(ctx: Context) = getStr(ctx, "maiaMode", "online")
    fun setMaiaMode(ctx: Context, v: String) = setKey(ctx, "maiaMode", v)
    fun isMaiaDownloaded(ctx: Context) = getBool(ctx, "maiaDownloaded", false)
    fun setMaiaDownloaded(ctx: Context, v: Boolean) = setKey(ctx, "maiaDownloaded", v.toString())
}
