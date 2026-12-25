package com.vigia.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.delay

/**
 * Tela de carregamento: pede permissões da câmera e microfone,
 * mostra "Espere pelo bunker de dados..." e "Carregando dados...".
 */
@Composable
fun LoadingScreen(voice: VoiceManager, onReady: () -> Unit) {
    val cores = LocalVigiaColors.current
    val context = LocalContext.current

    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var step by remember { mutableIntStateOf(0) } // 0 = bunker, 1 = carregando dados, 2 = negado

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (!cameraGranted) step = 2
    }

    LaunchedEffect(Unit) {
        if (!cameraGranted) {
            permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    LaunchedEffect(cameraGranted) {
        if (cameraGranted) {
            voice.speak("Iniciando VigIA. Espere pelo bunker de dados.", flush = true)
            delay(2000)
            step = 1
            voice.speak("Carregando dados.")
            delay(2300)
            onReady()
        }
    }

    val progresso by animateFloatAsState(
        targetValue = if (step >= 1) 1f else 0.45f,
        animationSpec = tween(1800),
        label = "progresso"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cores.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_vigia),
                contentDescription = "Logo VigIA",
                modifier = Modifier
                    .size(190.dp)
                    .clip(RoundedCornerShape(28.dp))
            )

            Spacer(Modifier.height(36.dp))

            if (step == 2 && !cameraGranted) {
                Text(
                    text = "O VigIA precisa da câmera para enxergar o mundo 👁️",
                    color = cores.text,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cores.orange)
                ) {
                    Text("Permitir câmera e microfone")
                }
            } else {
                CircularProgressIndicator(
                    color = cores.orange,
                    modifier = Modifier.size(46.dp),
                    strokeWidth = 4.dp
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = if (step == 0) "Espere pelo bunker de dados…" else "Carregando dados…",
                    color = cores.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { progresso },
                    color = cores.orange,
                    trackColor = cores.cardBorder,
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "tudo roda no seu aparelho, sem internet 🔒",
                    color = cores.textSoft,
                    fontSize = 12.sp,
                    modifier = Modifier.alpha(0.8f)
                )
            }
        }
    }
}
