package com.maotrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.maotrack.app.ui.HandTrackApp
import com.maotrack.app.ui.theme.MaotrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaotrackTheme {
                HandTrackApp()
            }
        }
    }
}
