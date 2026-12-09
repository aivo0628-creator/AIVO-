package com.aivo.app.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AivoSecurityAuditCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var events by remember { mutableStateOf<List<AivoSecurityAuditEvent>>(emptyList()) }
    var status by remember { mutableStateOf("Security events are stored encrypted on this device.") }

    fun refresh() {
        scope.launch {
            try {
                events = withContext(Dispatchers.IO) { AivoSecurityAuditLog.load(context).takeLast(20).reversed() }
                status = "Showing the latest local security events. No event content is uploaded."
            } catch (_: Exception) {
                status = "The encrypted security audit log could not be read."
            }
        }
    }

    LaunchedEffect(context) { refresh() }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Security audit log", style = MaterialTheme.typography.titleMedium)
            Text("Recent permission and privacy-setting changes are encrypted locally. The log stores event types and timestamps only.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { refresh() }) { Text("Refresh audit log") }
            events.forEach { event ->
                Text(
                    event.type.name.replace('_', ' ') + " · " +
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(event.occurredAtEpochMillis)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
