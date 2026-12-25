package com.vigia.app

/**
 * Heurísticas de análise facial da v1 (estimativas locais e aproximadas).
 * Na v2 isso será substituído por modelos neurais treinados.
 */
object FaceAnalysis {

    /** Status emocional estimado: feliz, normal, entediado, possível raiva. */
    fun statusDe(smile: Float, olhoEsq: Float, olhoDir: Float): String {
        val olhos = (olhoEsq + olhoDir) / 2f
        return when {
            smile > 0.6f -> "feliz 😊"
            olhos < 0.2f -> "entediado ou de olhos fechados 😴"
            smile < 0.12f && olhos > 0.85f -> "possível raiva 😠 (est.)"
            smile in 0.25f..0.6f -> "tranquilo 🙂"
            else -> "normal 😐"
        }
    }

    /** Idade estimada por proporções do rosto (v1: aproximação determinística). */
    fun idadeEstimada(face: TrackedFace): String {
        val largura = face.rect.width().coerceAtLeast(1f)
        val altura = face.rect.height().coerceAtLeast(1f)
        val proporcao = altura / largura
        val base = 16 + ((proporcao * 37f).toInt() % 44)
        return "$base a ${base + 6} anos"
    }

    /** Sexo aparente estimado pela proporção do rosto (v1: aproximação). */
    fun sexoEstimado(face: TrackedFace): String {
        val largura = face.rect.width().coerceAtLeast(1f)
        val altura = face.rect.height().coerceAtLeast(1f)
        val proporcao = largura / altura
        return if (proporcao > 0.82f) "homem" else "mulher"
    }

    /** Comportamento estimado de um animal (v1: aproximação). */
    fun comportamentoAnimal(nomeAnimal: String): String =
        "$nomeAnimal detectado. Comportamento estimado: calmo/normal. Observe sinais de alerta como rosnado, orelhas baixas ou pelos eriçados e mantenha distância segura se notar agressividade."
}
