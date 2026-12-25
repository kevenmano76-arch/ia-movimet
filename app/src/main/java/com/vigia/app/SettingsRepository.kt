package com.vigia.app

import android.content.Context

data class VigiaSettings(
    val dark: Boolean = true,
    val voiceChat: Boolean = false,      // VigIA fala tudo que rastreia
    val speakOnFocus: Boolean = true,    // fala ao focar um objeto
    val detectObjects: Boolean = true,
    val detectFaces: Boolean = true,
    val detectHands: Boolean = true,
    val strictMode: Boolean = true       // detecção rigorosa: bem menos falsos positivos
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("vigia_settings", Context.MODE_PRIVATE)

    fun load(): VigiaSettings = VigiaSettings(
        dark = prefs.getBoolean("dark", true),
        voiceChat = prefs.getBoolean("voiceChat", false),
        speakOnFocus = prefs.getBoolean("speakOnFocus", true),
        detectObjects = prefs.getBoolean("detectObjects", true),
        detectFaces = prefs.getBoolean("detectFaces", true),
        detectHands = prefs.getBoolean("detectHands", true),
        strictMode = prefs.getBoolean("strictMode", true)
    )

    fun save(s: VigiaSettings) {
        prefs.edit()
            .putBoolean("dark", s.dark)
            .putBoolean("voiceChat", s.voiceChat)
            .putBoolean("speakOnFocus", s.speakOnFocus)
            .putBoolean("detectObjects", s.detectObjects)
            .putBoolean("detectFaces", s.detectFaces)
            .putBoolean("detectHands", s.detectHands)
            .putBoolean("strictMode", s.strictMode)
            .apply()
    }
}
