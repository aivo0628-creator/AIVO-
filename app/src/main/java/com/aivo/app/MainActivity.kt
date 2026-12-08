package com.aivo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aivo.shared.security.MicrophoneConsent
import com.aivo.shared.security.MicrophoneState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AivoApp() }
    }
}

@Composable
private fun AivoApp() {
    val microphoneConsent = remember { MicrophoneConsent.newSession() }
    var backendStatus by remember { mutableStateOf("Checking configured AIVO backend…") }

    LaunchedEffect(BuildConfig.AIVO_API_BASE_URL) {
        backendStatus = withContext(Dispatchers.IO) {
            AivoStatusClient.fetch(
                configuredBaseUrl = BuildConfig.AIVO_API_BASE_URL,
                allowLoopbackHttpForDevelopment = BuildConfig.DEBUG
            )
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "AIVO", style = MaterialTheme.typography.headlineLarge)
                Text(text = "One AI. Every Task.", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (microphoneConsent.state == MicrophoneState.OFF) "MIC OFF" else "LISTENING",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Text(
                    text = "Microphone access is not enabled in this foundation build.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = backendStatus,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 20.dp)
                )
                Text(
                    text = "Chat, voice, and AI provider features are not connected yet.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
    }
}
