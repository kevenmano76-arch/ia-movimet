package com.vigia.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

const val PIX_KEY = "89994005010"
const val PIX_KEY_FORMATADA = "(88) 99400-5010"

/**
 * Central do VigIA: um botão no topo da câmera abre esta área com
 * Configurações, Rostos registrados, Como funciona e Apoie o projeto.
 * As opções rolam para o lado (pager horizontal).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CentralPanel(
    cfg: VigiaSettings,
    updateCfg: (VigiaSettings) -> Unit,
    faceRepo: FaceRepository,
    registeredFaces: List<RegisteredFace>,
    onFacesChanged: () -> Unit,
    onClose: () -> Unit
) {
    val cores = LocalVigiaColors.current
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val titulos = listOf("Configurações", "Rostos registrados", "Como funciona", "Apoie o projeto")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cores.background.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.94f)
                .align(Alignment.CenterEnd)
                .padding(vertical = 18.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(cores.surface)
                .border(1.dp, cores.cardBorder, RoundedCornerShape(26.dp))
                .padding(16.dp)
        ) {
            // Cabeçalho
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row {
                        Text("Central ", color = cores.text, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("vig", color = LaranjaVigia, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("IA", color = LaranjaClaro, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                    Text(titulos[pagerState.currentPage], color = cores.textSoft, fontSize = 13.sp)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar central", tint = cores.text)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Indicador das abas (rola para o lado)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                titulos.forEachIndexed { i, _ ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (pagerState.currentPage == i) 22.dp else 8.dp, height = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (pagerState.currentPage == i) cores.orange else cores.cardBorder)
                            .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                when (page) {
                    0 -> PaginaConfiguracoes(cfg, updateCfg)
                    1 -> PaginaRostos(faceRepo, registeredFaces, onFacesChanged)
                    2 -> PaginaComoFunciona()
                    else -> PaginaApoie()
                }
            }

            Text(
                text = "← deslize para o lado para ver as opções →",
                color = cores.textSoft,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun PaginaConfiguracoes(cfg: VigiaSettings, updateCfg: (VigiaSettings) -> Unit) {
    val cores = LocalVigiaColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ItemSwitch(
            titulo = "Modo escuro (dark preto)",
            subtitulo = if (cfg.dark) "Usando o modo dark preto" else "Usando o modo light branco",
            checked = cfg.dark
        ) { updateCfg(cfg.copy(dark = it)) }

        ItemSwitch(
            titulo = "Detecção rigorosa (recomendado)",
            subtitulo = "Ligado, o VigIA só mostra o que tem certeza — bem menos detecção falsa",
            checked = cfg.strictMode
        ) { updateCfg(cfg.copy(strictMode = it)) }

        ItemSwitch(
            titulo = "Chat de voz",
            subtitulo = "Ligado, o VigIA fala tudo que rastreia: o que é, status e mais",
            checked = cfg.voiceChat
        ) { updateCfg(cfg.copy(voiceChat = it)) }

        ItemSwitch(
            titulo = "Falar ao focar objeto",
            subtitulo = "Ao parar o celular diante de um objeto, o VigIA fala o que é",
            checked = cfg.speakOnFocus
        ) { updateCfg(cfg.copy(speakOnFocus = it)) }

        ItemSwitch(
            titulo = "Rastrear objetos",
            subtitulo = "Detecta objetos, mostra nome, distância e perigo",
            checked = cfg.detectObjects
        ) { updateCfg(cfg.copy(detectObjects = it)) }

        ItemSwitch(
            titulo = "Rastrear rostos",
            subtitulo = "Analisa rostos, status, idade e sexo estimados",
            checked = cfg.detectFaces
        ) { updateCfg(cfg.copy(detectFaces = it)) }

        ItemSwitch(
            titulo = "Rastrear mãos",
            subtitulo = "Mostra os pontos das mãos de humanos e animais",
            checked = cfg.detectHands
        ) { updateCfg(cfg.copy(detectHands = it)) }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "VigIA v1.0 — bunker de dados local, tudo funciona sem internet 🔒",
            color = cores.textSoft,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ItemSwitch(titulo: String, subtitulo: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val cores = LocalVigiaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cores.card)
            .border(1.dp, cores.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, color = cores.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitulo, color = cores.textSoft, fontSize = 11.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = cores.orange,
                uncheckedThumbColor = cores.textSoft,
                uncheckedTrackColor = cores.cardBorder
            )
        )
    }
}

@Composable
private fun PaginaRostos(
    faceRepo: FaceRepository,
    registeredFaces: List<RegisteredFace>,
    onFacesChanged: () -> Unit
) {
    val cores = LocalVigiaColors.current
    var editando by remember { mutableStateOf<RegisteredFace?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        if (registeredFaces.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("👤", fontSize = 42.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Nenhum rosto registrado ainda",
                    color = cores.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Na câmera, quando um rosto aparecer na tela, toque em 'Registrar rosto', escolha um nome e o VigIA guarda uma foto aqui.",
                    color = cores.textSoft,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            registeredFaces.forEach { rf ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cores.card)
                        .border(1.dp, cores.cardBorder, RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = File(rf.photoPath),
                        contentDescription = "Foto de ${rf.nome}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cores.cardBorder)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        rf.nome,
                        color = cores.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { editando = rf }) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = cores.orange)
                    }
                    IconButton(onClick = {
                        faceRepo.delete(rf.id)
                        onFacesChanged()
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remover", tint = cores.danger)
                    }
                }
            }
        }
    }

    val alvo = editando
    if (alvo != null) {
        var novoNome by remember(alvo.id) { mutableStateOf(alvo.nome) }
        AlertDialog(
            onDismissRequest = { editando = null },
            containerColor = cores.surface,
            title = { Text("Editar rosto ✏️", color = cores.text) },
            text = {
                OutlinedTextField(
                    value = novoNome,
                    onValueChange = { novoNome = it },
                    label = { Text("Nome") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        faceRepo.rename(alvo.id, novoNome.ifBlank { alvo.nome })
                        onFacesChanged()
                        editando = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cores.orange)
                ) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { editando = null }) { Text("Cancelar", color = cores.textSoft) }
            }
        )
    }
}

@Composable
private fun PaginaComoFunciona() {
    val cores = LocalVigiaColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ItemInfo("👁️", "Rastreio inteligente", "Aponte a câmera: o VigIA detecta objetos, rostos e mãos em tempo real, tudo no próprio aparelho, sem internet.")
        ItemInfo("🎯", "Foco automático", "O rastreio não foca em tudo. Deixe o celular parado alguns segundos diante de um objeto e ele foca, destacando o quadrado.")
        ItemInfo("👆", "Toque para pesquisar", "Toque em um objeto na tela: o VigIA fala 'Pesquisando…' e depois conta o que é, pra que serve e como usar.")
        ItemInfo("📏", "Distância e perigo", "Embaixo de cada quadrado aparece o nome, o que é, a distância estimada e se é perigoso ou não.")
        ItemInfo("👤", "Rostos registrados", "Registrou um rosto? Ele guarda foto e nome aqui na Central. Toque em um rosto na câmera para dizer quem é.")
        ItemInfo("😊", "Status, idade e sexo", "No rastreio de rosto o VigIA estima o status (feliz, normal, entediado, possível raiva), a idade e se aparenta ser homem ou mulher. São estimativas da primeira versão.")
        ItemInfo("🐾", "Animais", "Mostra qual animal é e estima o comportamento: calmo, normal ou sinais de agressividade.")
        ItemInfo("✋", "Mãos", "Os pontinhos mostram o rastreio das mãos, como os 'poros' do rastreio do rosto.")
        ItemInfo("🗣️", "Falar com VigIA", "Na aba lateral você conversa por texto ou voz. Ligue o chat de voz e ele fala tudo que rastreia.")
        ItemInfo("📱", "Modo em pé / deitado", "O VigIA mostra um selo discreto quando o celular está em pé ou deitado.")
        Spacer(Modifier.height(8.dp))
        Text(
            "Na versão 2: reconhecimento automático dos rostos registrados, idade e sexo com modelos de IA treinados e muito mais. 🚀",
            color = cores.orange,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun ItemInfo(emoji: String, titulo: String, texto: String) {
    val cores = LocalVigiaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cores.card)
            .border(1.dp, cores.cardBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(titulo, color = cores.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(texto, color = cores.textSoft, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun PaginaApoie() {
    val cores = LocalVigiaColors.current
    val context = LocalContext.current
    var copiado by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))
        Text("💛", fontSize = 46.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            "Apoie o projeto VigIA",
            color = cores.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "O VigIA está nascendo e vai crescer muito. Se ele te ajuda e você quiser apoiar o desenvolvimento das próximas versões, qualquer valor é bem-vindo. Obrigado de coração! 🧡",
            color = cores.textSoft,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cores.card)
                .border(1.dp, cores.orange.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Pix • Nubank", color = cores.orange, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                PIX_KEY_FORMATADA,
                color = cores.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
            Text("chave: $PIX_KEY", color = cores.textSoft, fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Chave Pix VigIA", PIX_KEY))
                    copiado = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = cores.orange)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (copiado) "Chave copiada! ✅" else "Copiar chave Pix", color = Color.Black)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("VigIA agradece. 👁️🧡", color = cores.textSoft, fontSize = 12.sp)
    }
}
