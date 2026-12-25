package com.vigia.app

/**
 * Cérebro de conversa do VigIA (v1, 100% offline e baseado em regras).
 */
data class ChatContext(
    val focusedEntry: KBEntry?,
    val focusedLabel: String?,
    val distanceM: Float?,
    val faceStatus: String?,
    val faceIdade: String?,
    val faceSexo: String?,
    val animalInfo: String?,
    val registeredNames: List<String>
)

object VigiaBrain {

    fun saudacao(): String =
        "Olá! Eu sou o VigIA 👁️. Aponte a câmera para algo e segure o celular parado por alguns segundos que eu foco e analiso. Você também pode tocar em um objeto na tela. Pode perguntar: o que é, pra que serve, distância, se é perigoso, idade ou status de um rosto. Como posso ajudar?"

    fun resposta(pergunta: String, ctx: ChatContext): String {
        val p = pergunta.lowercase()

        if (p.contains("oi") || p.contains("olá") || p.contains("ola") || p.contains("bom dia") || p.contains("boa tarde") || p.contains("boa noite"))
            return "Olá! 👁️ " + resumoContexto(ctx) + " O que você quer saber?"

        if (p.contains("distância") || p.contains("distancia") || p.contains("longe") || p.contains("metros"))
            return if (ctx.distanceM != null && ctx.focusedEntry != null)
                "A distância estimada até ${ctx.focusedEntry.nome} é de ${KnowledgeBase.formatarDistancia(ctx.distanceM)}. É uma estimativa calculada pelo tamanho do objeto na imagem."
            else "Ainda não estou medindo a distância de nada. Aponte a câmera para um objeto e segure parado por alguns segundos."

        if (p.contains("perigoso") || p.contains("perigo") || p.contains("seguro"))
            return when {
                ctx.focusedEntry == null -> "Para eu dizer se algo é perigoso, primeiro foque em um objeto: aponte a câmera e segure parado, ou toque nele na tela."
                ctx.focusedEntry.perigoso -> "Cuidado ⚠️ ${ctx.focusedEntry.nome} pode ser perigoso. ${ctx.focusedEntry.aviso}"
                else -> "${ctx.focusedEntry.nome} não parece ser perigoso ✅. Ainda assim, sempre mantenha atenção."
            }

        if (p.contains("idade") || p.contains("anos"))
            return ctx.faceIdade?.let { "Pela análise dos traços do rosto, a idade estimada é de $it. É uma estimativa aproximada da primeira versão." }
                ?: "Não estou vendo um rosto agora. Aponte a câmera para o rosto de uma pessoa que eu estimulo a idade."

        if (p.contains("homem") || p.contains("mulher") || p.contains("sexo") || p.contains("gênero") || p.contains("genero"))
            return ctx.faceSexo?.let { "Pela análise do rosto, aparenta ser: $it. Também é uma estimativa da primeira versão." }
                ?: "Preciso ver um rosto para isso. Aponte a câmera para a pessoa."

        if (p.contains("status") || p.contains("emoção") || p.contains("emocao") || p.contains("raiva") || p.contains("feliz") || p.contains("entediado") || p.contains("sentimento"))
            return ctx.faceStatus?.let { "O status emocional estimado do rosto é: $it." }
                ?: "Não detectei um rosto agora. Aponte para um rosto e mantenha firme para eu analisar o status."

        if (p.contains("quem") || p.contains("nome"))
            return if (ctx.registeredNames.isNotEmpty())
                "Tenho estes rostos registrados no meu bunker: ${ctx.registeredNames.joinToString(", ")}. Para identificar alguém, toque no rosto na tela e escolha o nome."
            else "Ainda não tenho nenhum rosto registrado. Quando a câmera mostrar um rosto, toque em 'Registrar rosto', coloque o nome e eu guardo uma foto. Depois é só ver na Central."

        if (p.contains("animal") || p.contains("cachorro") || p.contains("gato") || p.contains("agressiv") || p.contains("calmo"))
            return ctx.animalInfo
                ?: "Não estou analisando um animal agora. Aponte a câmera para o bichinho que eu mostro qual é e o comportamento estimado."

        if (p.contains("pix") || p.contains("apoie") || p.contains("apoiar") || p.contains("doar") || p.contains("doação"))
            return "Você pode apoiar o projeto na Central, aba 'Apoie o projeto' 💛. Lá tem minha chave Pix Nubank. Muito obrigado pelo apoio!"

        if (p.contains("o que é") || p.contains("oque e") || p.contains("que é isso") || p.contains("o que isso") || p.contains("identific") || p.contains("o que estou vendo"))
            return ctx.focusedEntry?.let { KnowledgeBase.descricaoLonga(it, ctx.distanceM) }
                ?: resumoContexto(ctx)

        if (p.contains("serve") || p.contains("como usa") || p.contains("pra que") || p.contains("para que") || p.contains("função") || p.contains("funcao"))
            return ctx.focusedEntry?.let { "${it.nome}: ${it.praQueServe} ${it.comoUsar}" }
                ?: "Foque primeiro em um objeto: aponte a câmera e segure parado, ou toque nele na tela. Aí eu conto pra que serve e como usar."

        if (p.contains("obrigad"))
            return "Por nada! 👁️ Estou aqui pra isso. Qualquer coisa, é só chamar o VigIA."

        if (p.contains("tchau"))
            return "Até logo! 👁️ O VigIA fica de olho por aqui."

        return "Posso ajudar com o que estou vendo agora. " + resumoContexto(ctx) +
            " Pergunte, por exemplo: 'o que é isso?', 'é perigoso?', 'qual a distância?', 'qual o status do rosto?' ou 'quem você tem registrado?'."
    }

    private fun resumoContexto(ctx: ChatContext): String {
        val partes = mutableListOf<String>()
        if (ctx.focusedEntry != null) partes.add("Estou focado em: ${ctx.focusedEntry.nome}.")
        if (ctx.faceStatus != null) partes.add("Vejo um rosto com status ${ctx.faceStatus}.")
        if (ctx.animalInfo != null) partes.add(ctx.animalInfo)
        return if (partes.isEmpty())
            "Ainda não estou focado em nada — aponte a câmera para algo e segure o celular parado alguns segundos."
        else partes.joinToString(" ")
    }
}
