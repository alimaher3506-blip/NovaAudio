package com.nova.audio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nova.audio.ui.library.LibraryScreen
import com.nova.audio.ui.theme.NovaAudioTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NovaAudioTheme {
                LibraryScreen()
            }
        }
    }
}
