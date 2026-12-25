package com.vigia.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.MaterialTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val settings = SettingsRepository(this)
        val faceRepo = FaceRepository(this)
        setContent {
            VigiaApp(settings = settings, faceRepo = faceRepo)
        }
    }
}

@Composable
fun VigiaApp(settings: SettingsRepository, faceRepo: FaceRepository) {
    val context = LocalContext.current
    var cfg by remember { mutableStateOf(settings.load()) }
    var screen by remember { mutableStateOf("splash") } // splash | loading | camera
    val voice = remember { VoiceManager(context) }

    DisposableEffect(Unit) {
        onDispose { voice.shutdown() }
    }

    val cores = vigiaColors(cfg.dark)

    CompositionLocalProvider(LocalVigiaColors provides cores) {
        MaterialTheme(colorScheme = vigiaColorScheme(cfg.dark)) {
            when (screen) {
                "splash" -> SplashScreen(onFinished = { screen = "loading" })
                "loading" -> LoadingScreen(voice = voice, onReady = { screen = "camera" })
                else -> CameraRootScreen(
                    cfg = cfg,
                    updateCfg = { novo ->
                        cfg = novo
                        settings.save(novo)
                    },
                    faceRepo = faceRepo,
                    voice = voice
                )
            }
        }
    }
}
