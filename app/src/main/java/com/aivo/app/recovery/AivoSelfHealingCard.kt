package com.aivo.app.recovery

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.health.connect.client.HealthConnectClient
import com.aivo.shared.recovery.AivoRecoveryAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private const val HEALTH_CONNECT_PROVIDER = "com.google.android.apps.healthdata"

@Composable
fun AivoSelfHealingCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var events by remember { mutableStateOf<List<AivoRecoveryEvent>>(emptyList()) }
    var status by remember { mutableStateOf("AIVO records safe recovery suggestions locally. It never edits source code or deletes projects automatically.") }

    fun refresh() {
        scope.launch {
            try {
                events = withContext(Dispatchers.IO) { AivoSelfHealingRepository.load(context).takeLast(10).reversed() }
                status = "Showing recent recovery events. No raw error text or personal content is stored."
            } catch (_: Exception) {
                status = "Encrypted recovery history is unavailable. Existing data was not overwritten."
            }
        }
    }

    LaunchedEffect(context) { refresh() }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("AIVO self-healing & recovery", style = MaterialTheme.typography.titleMedium)
            Text("Safe recovery suggestions only. AIVO will not rewrite code, overwrite projects, or delete user data without approval.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { refresh() }) { Text("Refresh recovery history") }
            events.forEach { event ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(event.category.name.replace('_', ' '), style = MaterialTheme.typography.titleSmall)
                    Text("Action: ${event.action.name.replace('_', ' ')} · ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(event.occurredAtEpochMillis))}", style = MaterialTheme.typography.bodySmall)
                    when (event.action) {
                        AivoRecoveryAction.RETRY_WITH_BACKOFF ->
                            Text("A bounded retry may be attempted after ${(1_000L * (1 shl event.retryCount)) / 1_000L} second(s).", style = MaterialTheme.typography.bodySmall)
                        AivoRecoveryAction.STOP_AND_PRESERVE_DATA ->
                            Text("Automatic repair stopped to protect encrypted data. Do not clear app data; use a verified backup or support review.", style = MaterialTheme.typography.bodySmall)
                        AivoRecoveryAction.REENTER_BACKUP_PASSPHRASE ->
                            Text("Check the backup passphrase and choose the backup file again. The original data remains unchanged.", style = MaterialTheme.typography.bodySmall)
                        AivoRecoveryAction.RESELECT_MEDIA_SOURCE ->
                            Text("Choose the original video again to restore its document permission.", style = MaterialTheme.typography.bodySmall)
                        AivoRecoveryAction.CONFIGURE_PROVIDER ->
                            Text("A real identity or AI provider configuration is required. No simulated service is used.", style = MaterialTheme.typography.bodySmall)
                        else -> Unit
                    }
                    if (event.action == AivoRecoveryAction.OPEN_APP_SETTINGS) {
                        OutlinedButton(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            )
                        }) { Text("Open app permissions") }
                    }
                    if (event.action == AivoRecoveryAction.OPEN_HEALTH_CONNECT_SETTINGS) {
                        OutlinedButton(onClick = {
                            try {
                                context.startActivity(HealthConnectClient.getHealthConnectManageDataIntent(context, HEALTH_CONNECT_PROVIDER))
                            } catch (_: Exception) {
                                status = "Health Connect settings are unavailable on this device."
                            }
                        }) { Text("Open Health Connect settings") }
                    }
                }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
