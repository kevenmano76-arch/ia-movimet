package com.vigia.app

/**
 * Controla o "foco" do VigIA: o rastreio não foca em todos os objetos;
 * quando o celular fica parado alguns segundos diante de um objeto, ele foca.
 */
class FocusTracker(private val stableMs: Long = 2500L) {

    private var candidate: String = ""
    private var candidateSince: Long = 0L
    var focused: String? = null
        private set

    /** Retorna o rótulo recém-focado (uma única vez) ou null. */
    fun update(label: String?, now: Long): String? {
        if (label.isNullOrBlank()) {
            candidate = ""
            focused = null
            return null
        }
        if (label == candidate) {
            if (focused != label && now - candidateSince >= stableMs) {
                focused = label
                return label
            }
        } else {
            candidate = label
            candidateSince = now
            if (focused != label) focused = null
        }
        return null
    }

    fun clear() {
        candidate = ""
        candidateSince = 0L
        focused = null
    }
}
