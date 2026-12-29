package com.maotrack.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maotrack.app.data.AppSettings
import com.maotrack.app.data.SettingsRepository
import com.maotrack.app.tracking.HandLandmarkerTracker
import com.maotrack.app.tracking.HandOverlay
import com.maotrack.app.viewmodel.HandTrackViewModel
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Composable
fun HandTrackApp(viewModel: HandTrackViewModel = viewModel()) {
    val context = LocalContext.current
    val activity = context as ComponentActivity

    val repository = remember { SettingsRepository(context.applicationContext) }
    var settings by remember { mutableStateOf(repository.load()) }
    var menuOpen by remember { mutableStateOf(false) }
    var hasPermission by remember { mutableStateOf(isCameraGranted(context)) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted || isCameraGranted(context)
    }

    val tracker = remember {
        HandLandmarkerTracker(
            context = context.applicationContext,
            onResult = { hands, w, h -> viewModel.onResult(hands, w, h) },
            onError = { msg -> errorMessage = msg }
        )
    }
    val cameraExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    DisposableEffect(tracker) {
        onDispose { tracker.close() }
    }
    DisposableEffect(cameraExecutor) {
        onDispose { cameraExecutor.shutdownNow() }
    }

    // O HandLandmarker é criado preguiçosamente na thread do analisador
    // da câmera (tracker.init/analyze). Criar em outra thread e usar na
    // câmera derrubava o app em vários aparelhos — corrigido no tracker.

    LaunchedEffect(settings) {
        repository.save(settings)
        tracker.lightMode = settings.lightMode
        viewModel.lightMode.value = settings.lightMode
    }

    // Liga a câmera uma única vez. O modo leve NÃO religa a câmera
    // (só reduz os fps no tracker) — religar ao abrir/mexer no menu
    // era mais uma fonte de crash.
    LaunchedEffect(hasPermission) {
        if (!hasPermission) return@LaunchedEffect
        bindCamera(
            context = context,
            lifecycleOwner = activity,
            previewView = previewView,
            tracker = tracker,
            executor = cameraExecutor,
            onError = { msg -> errorMessage = msg }
        )
    }

    // frame/fps são coletados só nos componentes filhos (HandOverlayFromViewModel,
    // FpsBadge, NoHandsHint). Assim a tela — e principalmente o menu aberto —
    // não recompõe a cada frame do MediaPipe (causava travamento/crash no menu).

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hasPermission) {
            PermissionScreen(
                onRequestPermission = {
                    if (isCameraGranted(context)) {
                        hasPermission = true
                    } else {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            )
        } else {
            // ---- Prévia da câmera ----
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // ---- Contorno da mão (modo único) ----
            HandOverlayFromViewModel(
                viewModel = viewModel,
                settings = settings,
                modifier = Modifier.fillMaxSize()
            )

            // ---- FPS (canto superior esquerdo) ----
            if (settings.showFps) {
                FpsBadge(
                    viewModel = viewModel,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(16.dp)
                )
            }

            // ---- Botão do menu (canto superior direito) ----
            if (!menuOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { menuOpen = true }
                ) {
                    Text(
                        text = "☰",
                        color = Color.White,
                        fontSize = 24.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            // ---- Dica quando nenhuma mão está na tela ----
            NoHandsHint(
                viewModel = viewModel,
                hasError = errorMessage != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            )

            // ---- Mensagem de erro (ex.: modelo não iniciou) ----
            errorMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFB71C1C).copy(alpha = 0.9f))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(text = msg, color = Color.White, fontSize = 13.sp)
                }
            }

            // ---- Menu lateral (painel simples à direita) ----
            if (menuOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable { menuOpen = false }
                )
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    SettingsPanel(
                        settings = settings,
                        onSettingsChange = { settings = it },
                        onClose = { menuOpen = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun HandOverlayFromViewModel(
    viewModel: HandTrackViewModel,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val frame by viewModel.frame.collectAsState()
    val f = frame ?: return
    HandOverlay(
        hands = f.hands,
        lineColor = argbToColor(settings.lineColor),
        glowColor = argbToColor(settings.palmColor),
        dotColor = argbToColor(settings.dotColor),
        lineWidth = settings.lineWidth,
        imageWidth = f.imageWidth,
        imageHeight = f.imageHeight,
        modifier = modifier
    )
}

@Composable
private fun FpsBadge(viewModel: HandTrackViewModel, modifier: Modifier = Modifier) {
    val fps by viewModel.fps.collectAsState()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = "$fps FPS",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}

@Composable
private fun NoHandsHint(
    viewModel: HandTrackViewModel,
    hasError: Boolean,
    modifier: Modifier = Modifier
) {
    val frame by viewModel.frame.collectAsState()
    val noHands = frame == null || frame!!.hands.isEmpty()
    if (noHands && !hasError) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(horizontal = 18.dp, vertical = 9.dp)
        ) {
            Text(
                text = "Aponte sua mão para a câmera",
                color = Color.White,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun PermissionScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "MãoTrack",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Precisamos do acesso à câmera para rastrear a sua mão em tempo real e desenhar o contorno neon.",
            color = Color(0xFFB0BEC5),
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRequestPermission) {
            Text(text = "Permitir acesso à câmera")
        }
    }
}

@Composable
private fun SettingsPanel(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(340.dp)
            .fillMaxHeight()
            .background(Color(0xFF101418))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Configurações",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "MãoTrack",
                    color = Color(0xFF00E5FF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "✕",
                color = Color.White,
                fontSize = 20.sp,
                modifier = Modifier
                    .clickable { onClose() }
                    .padding(8.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ---------------- Configurações gerais ----------------
        SectionTitle("Configurações gerais")

        SwitchRow(
            title = "Modo leve",
            description = "Resolução menor e menos frames por segundo. Ideal para celulares mais fracos.",
            checked = settings.lightMode,
            onCheckedChange = { onSettingsChange(settings.copy(lightMode = it)) }
        )

        SwitchRow(
            title = "Mostrar FPS",
            description = "Exibe o contador de frames no canto superior esquerdo.",
            checked = settings.showFps,
            onCheckedChange = { onSettingsChange(settings.copy(showFps = it)) }
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Espessura do contorno",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "Quanto maior, mais grossa fica a linha neon.",
            color = Color(0xFF90A4AE),
            fontSize = 12.sp
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    onSettingsChange(
                        settings.copy(lineWidth = (settings.lineWidth - 2f).coerceIn(4f, 16f))
                    )
                }
            ) {
                Text(text = "-")
            }
            Text(
                text = settings.lineWidth.toInt().toString(),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            Button(
                onClick = {
                    onSettingsChange(
                        settings.copy(lineWidth = (settings.lineWidth + 2f).coerceIn(4f, 16f))
                    )
                }
            ) {
                Text(text = "+")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ---------------- Cores ----------------
        SectionTitle("Cores")

        ColorPicker(
            label = "Cor do contorno",
            selected = settings.lineColor,
            onSelect = { onSettingsChange(settings.copy(lineColor = it)) }
        )
        Spacer(modifier = Modifier.height(14.dp))
        ColorPicker(
            label = "Cor do brilho (glow)",
            selected = settings.palmColor,
            onSelect = { onSettingsChange(settings.copy(palmColor = it)) }
        )
        Spacer(modifier = Modifier.height(14.dp))
        ColorPicker(
            label = "Cor das pontas dos dedos",
            selected = settings.dotColor,
            onSelect = { onSettingsChange(settings.copy(dotColor = it)) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ---------------- Modo de rastreamento ----------------
        SectionTitle("Modo de rastreamento")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF00E5FF).copy(alpha = 0.12f))
                .border(2.dp, Color(0xFF00E5FF), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF00E5FF))
                ) {
                    Text(
                        text = "✓",
                        color = Color.Black,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Contorno da mão (neon)",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Único modo de rastreamento: desenha o contorno neon ao redor da mão e dos dedos, igual ao efeito das fotos. As cores são ajustáveis na seção acima.",
                color = Color(0xFFB0BEC5),
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "MãoTrack v1.0.2 • MediaPipe HandLandmarker",
            color = Color(0xFF607D8B),
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = Color(0xFF00E5FF),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                color = Color(0xFF90A4AE),
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Button(onClick = { onCheckedChange(!checked) }) {
            Text(text = if (checked) "Ligado" else "Desligado")
        }
    }
}

private val COLOR_PRESETS = listOf(
    0xFF00E5FFL, // ciano
    0xFF2979FFL, // azul
    0xFF00E676L, // verde
    0xFF76FF03L, // verde-limão
    0xFFFFFF00L, // amarelo
    0xFFFF9100L, // laranja
    0xFFFF1744L, // vermelho
    0xFFFF4081L, // rosa
    0xFFD500F9L, // roxo
    0xFFFFFFFFL, // branco
    0xFF000000L  // preto
)

@Composable
private fun ColorPicker(
    label: String,
    selected: Long,
    onSelect: (Long) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(argbToColor(selected))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (preset in COLOR_PRESETS) {
                val isSelected = preset == selected
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(argbToColor(preset))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(preset) }
                ) {
                    if (isSelected) {
                        Text(
                            text = "✓",
                            color = if (preset == 0xFFFFFFFFL || preset == 0xFFFFFF00L) {
                                Color.Black
                            } else {
                                Color.White
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Câmera
// ---------------------------------------------------------------------

private fun bindCamera(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    tracker: HandLandmarkerTracker,
    executor: ExecutorService,
    onError: (String) -> Unit
) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener(
        {
            var bound = false
            var lastError: Throwable? = null
            try {
                val provider = providerFuture.get()

                // Análise em 960x540 (bem mais leve que 720p) e prévia 720p —
                // mesma proporção 16:9, então o contorno continua alinhado.
                val previewTarget = Size(1280, 720)
                val analysisTarget = Size(960, 540)

                val frontSelector = CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                    .build()
                val selectors = listOf(
                    frontSelector to true,
                    CameraSelector.DEFAULT_BACK_CAMERA to false
                )
                val formats = listOf(
                    ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888,
                    ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888
                )

                outer@ for ((selector, isFront) in selectors) {
                    for (format in formats) {
                        try {
                            provider.unbindAll()

                            val preview = Preview.Builder()
                                .setTargetResolution(previewTarget)
                                .build()
                            preview.setSurfaceProvider(previewView.surfaceProvider)

                            val analysis = ImageAnalysis.Builder()
                                .setTargetResolution(analysisTarget)
                                .setOutputImageFormat(format)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            analysis.setAnalyzer(executor, tracker)

                            provider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                analysis
                            )
                            tracker.isFrontCamera = isFront
                            bound = true
                            break@outer
                        } catch (t: Throwable) {
                            lastError = t
                            Log.e("MaoTrackCamera", "Falha ao vincular câmera (formato=$format)", t)
                        }
                    }
                }

                if (!bound) {
                    onError("Não consegui abrir a câmera (${lastError?.message ?: "erro desconhecido"}).")
                }
            } catch (t: Throwable) {
                Log.e("MaoTrackCamera", "Falha ao abrir a câmera", t)
                if (!bound) {
                    onError("Não consegui abrir a câmera (${t.message ?: "erro desconhecido"}).")
                }
            }
        },
        ContextCompat.getMainExecutor(context)
    )
}

private fun isCameraGranted(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun argbToColor(value: Long): Color = Color(value.toULong())
