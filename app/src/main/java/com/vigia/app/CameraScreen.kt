package com.vigia.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

@Composable
fun CameraRootScreen(
    cfg: VigiaSettings,
    updateCfg: (VigiaSettings) -> Unit,
    faceRepo: FaceRepository,
    voice: VoiceManager
) {
    val cores = LocalVigiaColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var vision by remember { mutableStateOf<VisionResult?>(null) }
    var centralOpen by remember { mutableStateOf(false) }
    var chatOpen by remember { mutableStateOf(false) }
    var zoomOn by remember { mutableStateOf(false) }
    var orientationMode by remember { mutableStateOf("") }
    var focusedEntry by remember { mutableStateOf<KBEntry?>(null) }
    var focusedDist by remember { mutableStateOf<Float?>(null) }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showTagFaceId by remember { mutableStateOf<Int?>(null) }
    var registeredFaces by remember { mutableStateOf(faceRepo.list().toList()) }
    var lastVoiceKey by remember { mutableStateOf("") }
    var lastAutoDesc by remember { mutableStateOf("") }
    val faceTags = remember { mutableStateMapOf<Int, String>() }
    val messages = remember { mutableStateListOf<ChatMsg>() }
    val focusTracker = remember { FocusTracker(2500L) }

    val cfgState = rememberUpdatedState(cfg)
    var cameraControl by remember { mutableStateOf<Camera?>(null) }
    val previewViewRef = remember { mutableStateOf<PreviewView?>(null) }

    // ---------- Câmera + analisador ----------
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember {
        VisionAnalyzer(
            detectObjects = { cfgState.value.detectObjects },
            detectFaces = { cfgState.value.detectFaces },
            detectHands = { cfgState.value.detectHands },
            onResult = { result -> vision = result }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            analyzer.close()
        }
    }

    // ---------- Orientação: modo em pé / modo deitado ----------
    DisposableEffect(Unit) {
        val monitor = OrientationMonitor(context) { mode ->
            orientationMode = mode
            voice.speak(mode)
        }
        if (monitor.canDetectOrientation()) monitor.enable()
        onDispose { monitor.disable() }
    }

    // ---------- Chat / cérebro ----------
    fun adicionarMsg(fromUser: Boolean, text: String) {
        messages.add(ChatMsg(fromUser, text))
    }

    fun contextoAtual(): ChatContext {
        val v = vision
        val primaryFace = v?.faces?.maxByOrNull { it.rect.width() * it.rect.height() }
        val animalObj = v?.objects?.firstOrNull { it.entry.categoria == "animal" }
        return ChatContext(
            focusedEntry = focusedEntry,
            focusedLabel = focusedEntry?.nome,
            distanceM = focusedDist,
            faceStatus = primaryFace?.let { FaceAnalysis.statusDe(it.smile, it.olhoEsq, it.olhoDir) },
            faceIdade = primaryFace?.let { FaceAnalysis.idadeEstimada(it) },
            faceSexo = primaryFace?.let { FaceAnalysis.sexoEstimado(it) },
            animalInfo = animalObj?.let { FaceAnalysis.comportamentoAnimal(it.label) },
            registeredNames = registeredFaces.map { it.nome }
        )
    }

    fun enviarPergunta(texto: String) {
        if (texto.isBlank()) return
        adicionarMsg(true, texto)
        scope.launch {
            delay(350)
            val resp = VigiaBrain.resposta(texto, contextoAtual())
            adicionarMsg(false, resp)
            if (cfgState.value.voiceChat) voice.speak(resp)
        }
    }

    fun descreverObjeto(obj: TrackedObj) {
        scope.launch {
            adicionarMsg(false, "Pesquisando sobre ${obj.label}…")
            voice.speak("Pesquisando.", flush = true)
            delay(900)
            val desc = KnowledgeBase.descricaoLonga(obj.entry, obj.distanceM)
            adicionarMsg(false, desc)
            voice.speak(desc)
        }
    }

    // Reconhecimento de voz (botão microfone do chat)
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val falas = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val texto = falas?.firstOrNull()
            if (!texto.isNullOrBlank()) enviarPergunta(texto)
        }
    }

    fun abrirMicrofone() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale com o VigIA…")
        }
        try {
            micLauncher.launch(intent)
        } catch (_: Exception) {
            adicionarMsg(false, "O reconhecimento de voz não está disponível neste aparelho, mas você pode escrever ✍️.")
        }
    }

    // ---------- Foco: parar o celular alguns segundos frente a um objeto ----------
    LaunchedEffect(vision) {
        val v = vision ?: return@LaunchedEffect
        val cx = v.imgW / 2f
        val cy = v.imgH / 2f
        val candidato = v.objects
            .filter {
                val mx = (it.rect.centerX() - cx) / v.imgW
                val my = (it.rect.centerY() - cy) / v.imgH
                mx * mx + my * my < 0.035f
            }
            .minByOrNull {
                val dx = it.rect.centerX() - cx
                val dy = it.rect.centerY() - cy
                dx * dx + dy * dy
            }
        val novoFoco = focusTracker.update(candidato?.label, System.currentTimeMillis())
        focusedEntry = candidato?.entry?.takeIf { focusTracker.focused != null }
        focusedDist = candidato?.distanceM?.takeIf { focusTracker.focused != null }

        if (novoFoco != null && candidato != null) {
            val curto = KnowledgeBase.resumoCurto(candidato.entry) +
                ". Distância estimada: ${KnowledgeBase.formatarDistancia(candidato.distanceM)}."
            if (cfg.speakOnFocus || cfg.voiceChat) voice.speak(curto)
            adicionarMsg(false, "Foquei em: $novoFoco 🎯. Toque no objeto para eu pesquisar mais.")
        }
    }

    // ---------- Chat de voz: VigIA fala tudo que rastreia ----------
    LaunchedEffect(vision, cfg.voiceChat) {
        if (!cfg.voiceChat) return@LaunchedEffect
        val v = vision ?: return@LaunchedEffect
        val face = v.faces.maxByOrNull { it.rect.width() * it.rect.height() }
        if (face != null) {
            val tag = faceTags[face.id]
            val status = FaceAnalysis.statusDe(face.smile, face.olhoEsq, face.olhoDir)
            val idade = FaceAnalysis.idadeEstimada(face)
            val sexo = FaceAnalysis.sexoEstimado(face)
            val chave = "face-${tag ?: ""}-$status-$sexo"
            if (chave != lastVoiceKey) {
                lastVoiceKey = chave
                val quem = if (tag != null) "Rosto de $tag." else "Rosto detectado."
                voice.speak("$quem Status $status. Sexo aparente $sexo. Idade estimada $idade.")
            }
        } else {
            val obj = v.objects.firstOrNull { it.entry.categoria == "animal" } ?: v.objects.firstOrNull()
            if (obj != null) {
                val chave = "obj-${obj.label}"
                if (chave != lastVoiceKey) {
                    lastVoiceKey = chave
                    if (obj.entry.categoria == "animal") {
                        voice.speak(FaceAnalysis.comportamentoAnimal(obj.label))
                    } else {
                        voice.speak("${obj.label} à frente. ${if (obj.entry.perigoso) "Atenção, pode ser perigoso." else "Não parece perigoso."}")
                    }
                }
            }
        }
    }

    // ---------- Zoom digital no rosto ----------
    LaunchedEffect(zoomOn) {
        val cam = cameraControl ?: return@LaunchedEffect
        try {
            val maxZoom = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
            val alvo = if (zoomOn) minOf(2.2f, maxZoom) else 1f
            cam.cameraControl.setZoomRatio(alvo)
        } catch (_: Exception) {
        }
    }

    // ---------- Ao abrir "Falar com VigIA", ele escreve sobre o objeto focado ----------
    LaunchedEffect(chatOpen) {
        if (chatOpen) {
            if (messages.isEmpty()) adicionarMsg(false, VigiaBrain.saudacao())
            val entry = focusedEntry
            if (entry != null && lastAutoDesc != entry.nome) {
                lastAutoDesc = entry.nome
                adicionarMsg(false, KnowledgeBase.descricaoLonga(entry, focusedDist))
            }
        }
    }

    val perigoAFrente = vision?.objects?.any { it.entry.perigoso } == true

    // ============================ UI ============================
    Box(modifier = Modifier.fillMaxSize()) {

        // Preview da câmera
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).also { pv ->
                    previewViewRef.value = pv
                    val future = ProcessCameraProvider.getInstance(ctx)
                    future.addListener({
                        try {
                            val provider = future.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(pv.surfaceProvider)
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            analysis.setAnalyzer(analysisExecutor, analyzer)
                            provider.unbindAll()
                            cameraControl = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        } catch (_: Exception) {
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                }
            }
        )

        // Camada de rastreio (caixas, rostos, poros, mãos)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(vision) {
                    detectTapGestures { toque ->
                        val v = vision ?: return@detectTapGestures
                        val viewW = size.width.toFloat()
                        val viewH = size.height.toFloat()
                        // Tocou em um rosto?
                        val faceTocada = v.faces.firstOrNull { f ->
                            val r = mapRect(f.rect, v.imgW, v.imgH, viewW, viewH)
                            r.contains(toque.x, toque.y)
                        }
                        if (faceTocada != null) {
                            if (registeredFaces.isEmpty()) {
                                showRegisterDialog = true
                            } else {
                                showTagFaceId = faceTocada.id
                            }
                            return@detectTapGestures
                        }
                        // Tocou em um objeto?
                        val objTocado = v.objects.firstOrNull { o ->
                            val r = mapRect(o.rect, v.imgW, v.imgH, viewW, viewH)
                            val etiqueta = RectF(r.left, r.top, r.right, r.bottom + 120f)
                            etiqueta.contains(toque.x, toque.y)
                        }
                        if (objTocado != null) descreverObjeto(objTocado)
                    }
                }
        ) {
            val viewW = constraints.maxWidth.toFloat()
            val viewH = constraints.maxHeight.toFloat()
            val v = vision
            if (v != null && !centralOpen) {
                v.objects.forEach { obj ->
                    val mapped = mapRect(obj.rect, v.imgW, v.imgH, viewW, viewH)
                    ObjTrackingBox(
                        obj = obj,
                        mapped = mapped,
                        focused = focusTracker.focused == obj.label,
                        cores = cores
                    )
                }
                v.faces.forEach { face ->
                    val mapped = mapRect(face.rect, v.imgW, v.imgH, viewW, viewH)
                    FaceTrackingBox(
                        face = face,
                        mapped = mapped,
                        nomeTag = faceTags[face.id],
                        status = FaceAnalysis.statusDe(face.smile, face.olhoEsq, face.olhoDir),
                        idade = FaceAnalysis.idadeEstimada(face),
                        sexo = FaceAnalysis.sexoEstimado(face),
                        focused = false,
                        cores = cores
                    )
                    FaceMeshDots(face, v.imgW, v.imgH, viewW, viewH, cores)
                }
                if (cfg.detectHands) {
                    v.hands.forEach { hand ->
                        HandDots(hand, v.imgW, v.imgH, viewW, viewH, cores)
                    }
                }
            }
        }

        // ---------- Barra superior ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Botão da Central (topo, do lado)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, cores.cardBorder, RoundedCornerShape(50))
                    .clickable { centralOpen = true }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Apps, contentDescription = "Central", tint = cores.orange, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Central", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.weight(1f))

            // Mini logo vigIA
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("vig", color = LaranjaVigia, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text("IA", color = LaranjaClaro, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }

            Spacer(Modifier.weight(1f))

            // Chip de orientação
            if (orientationMode.isNotEmpty()) {
                Text(
                    text = if (orientationMode == "Modo em pé") "📱 Em pé" else "🛏️ Deitado",
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        // Alerta de perigo
        if (perigoAFrente && !centralOpen) {
            Text(
                text = "⚠️ Objeto possivelmente perigoso à frente",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 66.dp)
                    .clip(RoundedCornerShape(50))
                    .background(cores.danger.copy(alpha = 0.85f))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        // ---------- Abas laterais (zoom e falar com VigIA) ----------
        if (!centralOpen) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                val temRostoOuAnimal = (vision?.faces?.isNotEmpty() == true) ||
                    (vision?.objects?.any { it.entry.categoria == "animal" } == true)
                if (temRostoOuAnimal) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = if (zoomOn) 0.65f else 0.4f))
                            .border(
                                1.dp,
                                if (zoomOn) cores.orange else cores.cardBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { zoomOn = !zoomOn }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.ZoomIn,
                            contentDescription = "Zoom no rosto",
                            tint = if (zoomOn) cores.orange else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text("Zoom", color = Color.White, fontSize = 10.sp)
                    }
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .border(1.dp, cores.cardBorder, RoundedCornerShape(18.dp))
                        .clickable { chatOpen = true }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Chat, contentDescription = "Falar com VigIA", tint = cores.orange, modifier = Modifier.size(22.dp))
                    Text("Falar", color = Color.White, fontSize = 10.sp)
                    Text("com VigIA", color = Color.White, fontSize = 8.sp)
                }
            }
        }

        // ---------- Aba inferior (arredondada e translúcida) ----------
        if (!centralOpen) {
 val v = vision
            val primaryFace = v?.faces?.maxByOrNull { it.rect.width() * it.rect.height() }
            val animalObj = v?.objects?.firstOrNull { it.entry.categoria == "animal" }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp, start = 14.dp, end = 14.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Botão registrar rosto (aparece quando há um rosto na tela)
                if (primaryFace != null) {
                    Row(
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(cores.orange.copy(alpha = 0.92f))
                            .clickable { showRegisterDialog = true }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Registrar rosto", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(1.dp, cores.cardBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    when {
                        primaryFace != null -> {
                            Text(
                                text = "👤 Humano — aparenta ser ${FaceAnalysis.sexoEstimado(primaryFace)} (est.)",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Status: ${FaceAnalysis.statusDe(primaryFace.smile, primaryFace.olhoEsq, primaryFace.olhoDir)}  •  Idade: ${FaceAnalysis.idadeEstimada(primaryFace)} (est.)",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Toque no rosto para identificar ou registrar",
                                color = cores.face,
                                fontSize = 11.sp
                            )
                        }
                        animalObj != null -> {
                            Text(
                                text = "🐾 Animal: ${animalObj.label}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Comportamento: calmo/normal (est.) — observe sinais de agressividade",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Toque no animal para o VigIA analisar",
                                color = cores.orangeSoft,
                                fontSize = 11.sp
                            )
                        }
                        focusedEntry != null -> {
                            Text(
                                text = "🎯 Focado: ${focusedEntry!!.nome}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = (if (focusedEntry!!.perigoso) "⚠️ Possivelmente perigoso" else "✅ Não perigoso") +
                                    (focusedDist?.let { "  •  📏 ${KnowledgeBase.formatarDistancia(it)} (est.)" } ?: ""),
                                color = if (focusedEntry!!.perigoso) cores.danger else cores.ok,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Toque no objeto para ouvir o que é e pra que serve",
                                color = cores.orangeSoft,
                                fontSize = 11.sp
                            )
                        }
                        else -> {
                            Text(
                                text = "👁️ VigIA rastreando…",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Aponte para algo e segure o celular parado por alguns segundos para focar. Toque em um objeto para eu pesquisar.",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // ---------- Central (desliza lateralmente) ----------
        AnimatedVisibility(
            visible = centralOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            CentralPanel(
                cfg = cfg,
                updateCfg = updateCfg,
                faceRepo = faceRepo,
                registeredFaces = registeredFaces,
                onFacesChanged = { registeredFaces = faceRepo.list().toList() },
                onClose = { centralOpen = false }
            )
        }

        // ---------- Falar com VigIA (desliza lateralmente) ----------
        AnimatedVisibility(
            visible = chatOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            ChatPanel(
                messages = messages,
                voiceChat = cfg.voiceChat,
                onToggleVoiceChat = { updateCfg(cfg.copy(voiceChat = !cfg.voiceChat)) },
                onSend = { enviarPergunta(it) },
                onMic = { abrirMicrofone() },
                onClose = { chatOpen = false }
            )
        }

        // ---------- Diálogo: registrar rosto ----------
        if (showRegisterDialog) {
            var nome by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showRegisterDialog = false },
                containerColor = cores.surface,
                title = { Text("Registrar rosto 👤", color = cores.text) },
                text = {
                    Column {
                        Text(
                            "O VigIA vai guardar uma foto deste rosto com o nome que você escolher. Depois fica na Central, em Rostos registrados.",
                            color = cores.textSoft,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = nome,
                            onValueChange = { nome = it },
                            label = { Text("Nome da pessoa") },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val v = vision
                            val face = v?.faces?.maxByOrNull { it.rect.width() * it.rect.height() }
                            val bmp = previewViewRef.value?.bitmap
                            var recorte: Bitmap? = null
                            if (bmp != null && face != null && v != null) {
                                val vw = previewViewRef.value?.width?.toFloat() ?: 1f
                                val vh = previewViewRef.value?.height?.toFloat() ?: 1f
                                val mapped = mapRect(face.rect, v.imgW, v.imgH, vw, vh)
                                val sx = bmp.width / vw
                                val sy = bmp.height / vh
                                val x = (mapped.left * sx).roundToInt().coerceIn(0, bmp.width - 1)
                                val y = (mapped.top * sy).roundToInt().coerceIn(0, bmp.height - 1)
                                val w = (mapped.width() * sx).roundToInt().coerceAtMost(bmp.width - x).coerceAtLeast(1)
                                val h = (mapped.height() * sy).roundToInt().coerceAtMost(bmp.height - y).coerceAtLeast(1)
                                recorte = Bitmap.createBitmap(bmp, x, y, w, h)
                            }
                            val nomeLimpo = nome.ifBlank { "Pessoa ${registeredFaces.size + 1}" }
                            faceRepo.add(nomeLimpo, recorte)
                            registeredFaces = faceRepo.list().toList()
                            face?.let { faceTags[it.id] = nomeLimpo }
                            showRegisterDialog = false
                            adicionarMsg(false, "Rosto de $nomeLimpo registrado ✅. A foto e o nome ficam guardados na Central, em Rostos registrados.")
                            voice.speak("Rosto de $nomeLimpo registrado com sucesso.")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = cores.orange)
                    ) { Text("Salvar") }
                },
                dismissButton = {
                    TextButton(onClick = { showRegisterDialog = false }) { Text("Cancelar", color = cores.textSoft) }
                }
            )
        }

        // ---------- Diálogo: identificar rosto ----------
        val tagId = showTagFaceId
        if (tagId != null) {
            AlertDialog(
                onDismissRequest = { showTagFaceId = null },
                containerColor = cores.surface,
                title = { Text("Quem é esta pessoa? 👤", color = cores.text) },
                text = {
                    Column {
                        registeredFaces.forEach { rf ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        faceTags[tagId] = rf.nome
                                        showTagFaceId = null
                                        adicionarMsg(false, "Identificado: ${rf.nome} ✅")
                                        voice.speak("Identificado. ${rf.nome}.")
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("👤", fontSize = 18.sp)
                                Spacer(Modifier.width(10.dp))
                                Text(rf.nome, color = cores.text, fontSize = 15.sp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showTagFaceId = null
                                    showRegisterDialog = true
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("➕", fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text("Registrar novo rosto", color = cores.orange, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showTagFaceId = null }) { Text("Cancelar", color = cores.textSoft) }
                }
            )
        }
    }
}
