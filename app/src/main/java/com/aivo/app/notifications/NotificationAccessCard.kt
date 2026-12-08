package com.aivo.app.notifications

import com.aivo.app.voice.AivoSpeechOutput

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.text.format.DateFormat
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Date

@Composable
fun NotificationAccessCard(language: String) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var accessGranted by remember(context) { mutableStateOf(hasNotificationAccess(context)) }
    var announcementStatus by remember { mutableStateOf("Announcements are OFF until you tap Announce.") }
    val speechOutput = remember(context, language) {
        AivoSpeechOutput(context, language) { announcementStatus = it }
    }
    val entries = AivoNotificationRepository.entries
    val listenerConnected = AivoNotificationRepository.listenerConnected

    DisposableEffect(lifecycleOwner, speechOutput) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessGranted = hasNotificationAccess(context)
            } else if (event == Lifecycle.Event.ON_STOP) {
                speechOutput.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            speechOutput.close()
        }
    }

    fun openNotificationAccessSettings() {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Messaging notifications", style = MaterialTheme.typography.titleMedium)
            Text(
                "Optional access. AIVO only displays recent notifications from supported messaging apps in memory. Notification text is not uploaded or saved to chat history.",
                style = MaterialTheme.typography.bodySmall
            )
            if (!accessGranted) {
                Text("Notification access is OFF.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { openNotificationAccessSettings() }) {
                    Text("Open notification access settings")
                }
            } else {
                Text(
                    if (listenerConnected) "Notification access is ON."
                    else "Access is granted; waiting for Android to connect the listener.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (entries.isEmpty()) {
                    Text("No supported messaging notifications are currently available.")
                } else {
                    entries.takeLast(10).asReversed().forEach { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (entry.packageName == "com.whatsapp" || entry.packageName == "com.whatsapp.w4b") "WhatsApp"
                                else "SMS",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(entry.title.ifBlank { entry.packageName }, style = MaterialTheme.typography.titleSmall)
                            Text(if (entry.isRead) "Read" else "Unread", style = MaterialTheme.typography.labelSmall)
                            if (entry.text.isNotBlank()) Text(entry.text, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    DateFormat.getTimeFormat(context).format(Date(entry.postedAtEpochMillis)),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                OutlinedButton(onClick = {
                                    speechOutput.speak(listOf(entry.title, entry.text).filter { it.isNotBlank() }.joinToString(". "))
                                }) {
                                    Text("Announce")
                                }
                                if (!entry.isRead) {
                                    OutlinedButton(onClick = { AivoNotificationRepository.markRead(entry.key) }) {
                                        Text("Mark as read")
                                    }
                                }
                                if (entry.contentIntent != null) {
                                    OutlinedButton(onClick = {
                                        try {
                                            entry.contentIntent.send()
                                        } catch (_: Exception) {
                                            // The source app removed or invalidated this notification action.
                                        }
                                    }) {
                                        Text("Open notification")
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { speechOutput.stop() }) {
                    Text("Stop announcement")
                }
                Text(announcementStatus, style = MaterialTheme.typography.bodySmall)
                if (entries.isNotEmpty()) {
                    OutlinedButton(onClick = { speechOutput.stop(); AivoNotificationRepository.clearAll() }) {
                        Text("Clear notification center")
                    }
                }
                OutlinedButton(onClick = { openNotificationAccessSettings() }) {
                    Text("Manage notification access")
                }
            }
        }
    }
}

private fun hasNotificationAccess(context: android.content.Context): Boolean {
    val expected = ComponentName(context, AivoNotificationListenerService::class.java)
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ).orEmpty()
    return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
}
