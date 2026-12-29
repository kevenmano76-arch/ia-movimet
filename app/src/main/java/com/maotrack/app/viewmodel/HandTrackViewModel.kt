package com.maotrack.app.viewmodel

import androidx.lifecycle.ViewModel
import com.maotrack.app.data.HandFrame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HandTrackViewModel : ViewModel() {
    private val _frame = MutableStateFlow<HandFrame?>(null)
    val frame: StateFlow<HandFrame?> = _frame.asStateFlow()

    private val _fps = MutableStateFlow(0)
    val fps: StateFlow<Int> = _fps.asStateFlow()

    /** Espelho do "modo leve" das configurações (usado pelo analisador de câmera). */
    val lightMode = MutableStateFlow(false)

    private val stamps = mutableListOf<Long>()

    fun onResult(
        hands: List<List<Pair<Float, Float>>>,
        imageWidth: Int = 640,
        imageHeight: Int = 480
    ) {
        val safeHands = hands.filter { hand ->
            hand.size == 21 && hand.all { it.first.isFinite() && it.second.isFinite() }
        }
        _frame.value = HandFrame(
            safeHands,
            imageWidth.coerceAtLeast(1),
            imageHeight.coerceAtLeast(1)
        )
        val now = System.currentTimeMillis()
        synchronized(stamps) {
            stamps.add(now)
            stamps.removeAll { now - it > 1000 }
            _fps.value = stamps.size
        }
    }

    fun clearFrame() {
        _frame.value = null
    }
}
