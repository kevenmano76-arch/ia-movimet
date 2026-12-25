package com.vigia.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ChatMsg(val fromUser: Boolean, val text: String)

/**
 * Aba "Falar com VigIA": conversa por texto ou voz,
 * com opção de ligar/desligar o chat de voz.
 */
@Composable
fun ChatPanel(
    messages: List<ChatMsg>,
    voiceChat: Boolean,
    onToggleVoiceChat: () -> Unit,
    onSend: (String) -> Unit,
    onMic: () -> Unit,
    onClose: () -> Unit
) {
    val cores = LocalVigiaColors.current
    var texto by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cores.background.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.93f)
                .align(Alignment.CenterEnd)
                .padding(vertical = 18.dp)
                .imePadding()
                .clip(RoundedCornerShape(26.dp))
                .background(cores.surface)
                .border(1.dp, cores.cardBorder, RoundedCornerShape(26.dp))
                .padding(14.dp)
        ) {
            // Cabeçalho
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Falar com ", color = cores.text, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Text("VigIA 👁️", color = cores.orange, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Chat de voz", color = cores.textSoft, fontSize = 9.sp)
                    Switch(
                        checked = voiceChat,
                        onCheckedChange = { onToggleVoiceChat() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = androidx.compose.ui.graphics.Color.Black,
                            checkedTrackColor = cores.orange,
                            uncheckedThumbColor = cores.textSoft,
                            uncheckedTrackColor = cores.cardBorder
                        )
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar chat", tint = cores.text)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Mensagens
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (msg.fromUser) cores.orange.copy(alpha = 0.92f) else cores.card
                                )
                                .border(
                                    1.dp,
                                    if (msg.fromUser) cores.orange else cores.cardBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (!msg.fromUser) {
                                Text("VigIA", color = cores.orange, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                            Text(
                                msg.text,
                                color = if (msg.fromUser) androidx.compose.ui.graphics.Color.Black else cores.text,
                                fontSize = 13.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Entrada: escrever ou falar
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    placeholder = { Text("Escreva ou fale…", fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    maxLines = 3
                )
                IconButton(onClick = onMic) {
                    Icon(
                        Icons.Default.KeyboardVoice,
                        contentDescription = "Falar",
                        tint = cores.orange,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = {
                    if (texto.isNotBlank()) {
                        onSend(texto.trim())
                        texto = ""
                    }
                }) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Enviar",
                        tint = cores.orange,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
