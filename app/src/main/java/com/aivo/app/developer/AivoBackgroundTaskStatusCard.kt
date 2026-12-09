package com.aivo.app.developer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun AivoBackgroundTaskStatusCard(enabled: Boolean) {
    val context = LocalContext.current
    var running by remember { mutableStateOf(TaskServiceState.running) }
    var paused by remember { mutableStateOf(TaskServiceState.paused) }
    var status by remember { mutableStateOf("Background status is OFF. Microphone remains OFF.") }

    LaunchedEffect(enabled) {
        if (!enabled && TaskServiceState.running) {
            sendAction(AivoTaskProgressService.ACTION_STOP)
            status = "Lock-screen status was stopped because the setting is OFF."
        }
    }

    fun startService() {
        if (!enabled) {
            status = "Enable lock-screen task status in Settings before starting the service."
            return
        }
        try {
            context.startForegroundService(
                Intent(context, AivoTaskProgressService::class.java).setAction(AivoTaskProgressService.ACTION_START)
            )
            running = true
            paused = false
            status = "Foreground status service started. Waiting for a paired PC agent; no remote task is running."
        } catch (_: Exception) {
            status = "Android could not start the foreground status service."
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startService()
        else status = "Notification permission denied. The background status service was not started."
    }

    fun sendAction(action: String) {
        try {
            context.startService(Intent(context, AivoTaskProgressService::class.java).setAction(action))
            paused = action == AivoTaskProgressService.ACTION_PAUSE
            running = action != AivoTaskProgressService.ACTION_STOP
            status = when (action) {
                AivoTaskProgressService.ACTION_PAUSE -> "Status updates paused."
                AivoTaskProgressService.ACTION_RESUME -> "Status updates resumed."
                else -> "Background status service stopped."
            }
        } catch (_: Exception) {
            status = "Could not update the background status service."
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Background AI & lock-screen status", style = MaterialTheme.typography.titleMedium)
            Text("The foreground service shows truthful task status in the notification shade and lock screen. It does not use the microphone.", style = MaterialTheme.typography.bodySmall)
            if (!enabled) {
                Text("Lock-screen task updates are OFF in Settings.")
            } else if (!running) {
                Button(onClick = {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        startService()
                    }
                }) { Text("Start background status") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        sendAction(if (paused) AivoTaskProgressService.ACTION_RESUME else AivoTaskProgressService.ACTION_PAUSE)
                    }) { Text(if (paused) "Resume" else "Pause") }
                    Button(onClick = { sendAction(AivoTaskProgressService.ACTION_STOP) }) { Text("Stop") }
                }
            }
            Text("PC pairing and live remote task progress are not connected yet.", style = MaterialTheme.typography.bodySmall)
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
