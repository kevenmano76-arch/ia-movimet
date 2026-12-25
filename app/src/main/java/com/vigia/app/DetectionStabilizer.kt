package com.vigia.app

/**
 * Filtros anti-falsos-positivos do VigIA v1.1.
 * Um objeto/rosto só aparece na tela depois de ser detectado de forma
 * estável por vários quadros seguidos. Se não tem nada real na frente,
 * nada é exibido — acabou o spam de detecção.
 */

class LabelStabilizer(private val maxMisses: Int = 2) {

    private class Track {
        var count: Int = 0
        var misses: Int = 0
    }

    private val tracks = HashMap<String, Track>()

    /** Só deixa passar objetos vistos minConsecutive vezes seguidas com o mesmo nome. */
    fun filter(objects: List<TrackedObj>, minConsecutive: Int): List<TrackedObj> {
        val vistos = HashSet<String>()
        val aprovados = mutableListOf<TrackedObj>()

        objects.forEach { o ->
            vistos.add(o.label)
            val t = tracks.getOrPut(o.label) { Track() }
            t.count++
            t.misses = 0
            if (t.count >= minConsecutive) aprovados.add(o)
        }

        // Rótulos que sumiram da cena perdem a sequência
        tracks.keys.toList().forEach { chave ->
            if (chave !in vistos) {
                val t = tracks[chave]
                if (t != null) {
                    t.misses++
                    t.count = 0
                    if (t.misses > maxMisses) tracks.remove(chave)
                }
            }
        }
        return aprovados
    }

    fun reset() = tracks.clear()
}

class FaceStabilizer(
    private val minConsecutive: Int = 4,
    private val maxMisses: Int = 1
) {
    private var count = 0
    private var misses = 0

    /** true = pode mostrar o rosto (já é estável há vários quadros). */
    fun update(facePresent: Boolean): Boolean {
        if (facePresent) {
            count++
            misses = 0
        } else {
            misses++
            if (misses > maxMisses) count = 0
        }
        return count >= minConsecutive
    }

    fun reset() {
        count = 0
        misses = 0
    }
}
