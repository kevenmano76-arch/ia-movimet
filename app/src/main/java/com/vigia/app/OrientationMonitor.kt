package com.vigia.app

import android.content.Context
import android.view.OrientationEventListener

/**
 * Detecta se o celular está em pé (retrato) ou deitado (deitado/corrido ou plano na mesa)
 * e avisa o app para falar "Modo em pé" / "Modo deitado".
 */
class OrientationMonitor(
    context: Context,
    private val onMode: (String) -> Unit
) : OrientationEventListener(context) {

    private var current: String = ""

    override fun onOrientationChanged(orientation: Int) {
        val mode = when {
            orientation == ORIENTATION_UNKNOWN -> "Modo deitado"
            orientation in 315..360 || orientation in 0..45 -> "Modo em pé"
            orientation in 135..225 -> "Modo em pé"
            else -> "Modo deitado"
        }
        if (mode != current) {
            current = mode
            onMode(mode)
        }
    }
}
