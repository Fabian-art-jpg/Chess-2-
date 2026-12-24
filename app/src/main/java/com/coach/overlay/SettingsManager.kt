package com.coach.overlay

import android.content.Context
import org.json.JSONObject

object SettingsManager {
    private const val PREFS = "coach_live_prefs"
    private const val KEY_JSON = "prefs_json"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getJSON(ctx: Context): String = prefs(ctx).getString(KEY_JSON, "{}") ?: "{}"

    fun setKey(ctx: Context, key: String, value: String) {
        val obj = try { JSONObject(getJSON(ctx)) } catch (_: Exception) { JSONObject() }
        val parsed: Any = when {
            value == "true" || value == "false" -> value.toBoolean()
            value.toIntOrNull() != null && !value.contains(".") -> value.toInt()
            value.toDoubleOrNull() != null -> value.toDouble()
            else -> value
        }
        obj.put(key, parsed)
        prefs(ctx).edit().putString(KEY_JSON, obj.toString()).apply()
    }

    fun getSfDepth(ctx: Context): Int = try { JSONObject(getJSON(ctx)).optInt("depth", 3) } catch (_: Exception) { 3 }
    fun getPersonality(ctx: Context): String = try { JSONObject(getJSON(ctx)).optString("mode", "normal") } catch (_: Exception) { "normal" }
    fun getMaiaElo(ctx: Context): Int = try { JSONObject(getJSON(ctx)).optInt("elo", 1500) } catch (_: Exception) { 1500 }
    fun setSfDepth(ctx: Context, v: Int) = setKey(ctx, "depth", v.toString())
    fun setPersonality(ctx: Context, v: String) = setKey(ctx, "mode", v)
    fun setMaiaElo(ctx: Context, v: Int) = setKey(ctx, "elo", v.toString())
}
