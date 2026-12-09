package com.aivo.app.health

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.time.ZonedDateTime
import com.aivo.app.recovery.AivoSelfHealingRepository
import com.aivo.shared.recovery.AivoFailureCategory

private const val HEALTH_CONNECT_PROVIDER = "com.google.android.apps.healthdata"

@Composable
fun AivoHealthConnectCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stepsPermission = remember { HealthPermission.getReadPermission(StepsRecord::class) }
    var stepsToday by remember { mutableStateOf<Long?>(null) }
    var stepsPermissionGranted by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Health data is disconnected. AIVO requests read-only steps access only after you tap Connect.") }

    val availability = remember(context) {
        HealthConnectClient.getSdkStatus(context, HEALTH_CONNECT_PROVIDER)
    }

    fun readTodaySteps() {
        scope.launch {
            loading = true
            try {
                val client = withContext(Dispatchers.IO) { HealthConnectClient.getOrCreate(context) }
                val granted = withContext(Dispatchers.IO) { client.permissionController.getGrantedPermissions() }
                if (stepsPermission !in granted) {
                    stepsPermissionGranted = false
                    status = "Steps permission is not granted. Tap Connect to choose access."
                    return@launch
                }
                val zone = ZoneId.systemDefault()
                val start = ZonedDateTime.now(zone).toLocalDate().atStartOfDay(zone).toInstant()
                val end = start.atZone(zone).plusDays(1).toInstant()
                val result = withContext(Dispatchers.IO) {
                    client.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(start, end)
                        )
                    )
                }
                stepsToday = result[StepsRecord.COUNT_TOTAL] ?: 0L
                status = "Read from Health Connect on this device. AIVO does not save or upload these health records."
            } catch (_: SecurityException) {
                stepsPermissionGranted = false
                AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.PERMISSION_DENIED)
                status = "Health Connect permission is missing or was revoked. Reconnect to grant read-only access."
            } catch (_: Exception) {
                AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.HEALTH_CONNECT_UNAVAILABLE)
                status = "Health Connect data is unavailable right now. Try again later."
            } finally {
                loading = false
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(context, availability) {
        if (availability == HealthConnectClient.SDK_AVAILABLE) {
            try {
                val client = withContext(Dispatchers.IO) { HealthConnectClient.getOrCreate(context) }
                val granted = withContext(Dispatchers.IO) { client.permissionController.getGrantedPermissions() }
                stepsPermissionGranted = stepsPermission in granted
            } catch (_: Exception) {
                stepsPermissionGranted = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        stepsPermissionGranted = stepsPermission in granted
        if (stepsPermissionGranted) readTodaySteps()
        else status = "Steps access was not granted. No health data was read."
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Health & smartwatch connection", style = MaterialTheme.typography.titleMedium)
            Text("Optional read-only Health Connect integration. No diagnosis, background reading, or cloud upload.", style = MaterialTheme.typography.bodySmall)
            when (availability) {
                HealthConnectClient.SDK_UNAVAILABLE -> Text("Health Connect is not available on this device.")
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Text("Install or update Health Connect to use this feature.")
                else -> {
                    Button(
                        enabled = !loading,
                        onClick = {
                            if (stepsPermissionGranted) readTodaySteps()
                            else permissionLauncher.launch(setOf(stepsPermission))
                        }
                    ) { Text(if (loading) "Loading…" else "Connect / refresh steps") }
                    OutlinedButton(onClick = {
                        try {
                            context.startActivity(HealthConnectClient.getHealthConnectManageDataIntent(context, HEALTH_CONNECT_PROVIDER))
                        } catch (_: Exception) {
                            status = "Health Connect settings are unavailable."
                        }
                    }) { Text("Manage Health Connect access") }
                }
            }
            stepsToday?.let { Text("Steps today: $it", style = MaterialTheme.typography.headlineSmall) }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
