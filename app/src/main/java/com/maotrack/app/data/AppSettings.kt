package com.maotrack.app.data

data class AppSettings(
    /** Modo leve: resolução menor + pula frames (para celulares fracos). */
    val lightMode: Boolean = false,
    val showFps: Boolean = true,
    /** Cor principal do contorno (centro do traço neon). */
    val lineColor: Long = 0xFF00E5FF,   // ciano
    /** Cor das bolinhas na ponta dos dedos. */
    val dotColor: Long = 0xFFFFFFFF,    // branco
    /** Cor do brilho (glow) ao redor do contorno. */
    val palmColor: Long = 0xFF00B0FF,   // azul
    val lineWidth: Float = 8f
)
