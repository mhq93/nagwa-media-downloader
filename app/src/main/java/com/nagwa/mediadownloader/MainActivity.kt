package com.nagwa.mediadownloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nagwa.mediadownloader.ui.container.MediaScreenContainer
import com.nagwa.mediadownloader.ui.theme.NagwaMediaDownloaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NagwaMediaDownloaderTheme {
                MediaScreenContainer()
            }
        }
    }
}