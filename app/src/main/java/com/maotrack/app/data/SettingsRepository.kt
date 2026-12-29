package com.maotrack.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("maotrack_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        lightMode = prefs.getBoolean("lightMode", false),
        showFps = prefs.getBoolean("showFps", true),
        lineColor = prefs.getLong("lineColor", 0xFF00E5FF),
        dotColor = prefs.getLong("dotColor", 0xFFFFFFFF),
        palmColor = prefs.getLong("palmColor", 0xFF00B0FF),
        lineWidth = prefs.getFloat("lineWidth", 8f)
            .takeIf { it.isFinite() }?.coerceIn(4f, 16f) ?: 8f
    )

    fun save(s: AppSettings) {
        prefs.edit {
            putBoolean("lightMode", s.lightMode)
            putBoolean("showFps", s.showFps)
            putLong("lineColor", s.lineColor)
            putLong("dotColor", s.dotColor)
            putLong("palmColor", s.palmColor)
            putFloat("lineWidth", s.lineWidth)
        }
    }
}
