package com.aivo.app.device

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

private data class LaunchableApp(val label: String, val packageName: String)

@Composable
fun AndroidDeviceControlsCard() {
    val context = LocalContext.current
    var deviceInfo by remember(context) { mutableStateOf(readDeviceInfo(context)) }
    var status by remember { mutableStateOf("No device setting has been changed by AIVO.") }
    val launchableApps = remember(context) {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        context.packageManager.queryIntentActivities(query, 0)
            .mapNotNull { info ->
                val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                if (packageName == context.packageName) return@mapNotNull null
                LaunchableApp(info.loadLabel(context.packageManager).toString(), packageName)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
            .take(12)
    }

    fun openSettings(action: String, label: String) {
        try {
            context.startActivity(Intent(action))
            status = "Opened Android $label settings. Changes remain under your control."
        } catch (_: ActivityNotFoundException) {
            status = "Android $label settings are unavailable on this device."
        } catch (error: Exception) {
            status = "Could not open $label settings: ${error.message ?: "unknown error"}"
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Android device controls", style = MaterialTheme.typography.titleMedium)
            Text(
                "AIVO opens Android's own settings screens. It does not silently toggle protected system controls.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(deviceInfo, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { deviceInfo = readDeviceInfo(context) }) {
                Text("Refresh device information")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { openSettings(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi") }) {
                    Text("Wi-Fi settings")
                }
                OutlinedButton(onClick = { openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth") }) {
                    Text("Bluetooth settings")
                }
            }
            OutlinedButton(onClick = { openSettings(Settings.ACTION_DISPLAY_SETTINGS, "Display and brightness") }) {
                Text("Display and brightness")
            }
            Text("Open an installed app", style = MaterialTheme.typography.titleSmall)
            launchableApps.forEach { app ->
                OutlinedButton(
                    onClick = {
                        try {
                            val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (launchIntent == null) status = "This app does not expose a launch activity."
                            else {
                                context.startActivity(launchIntent)
                                status = "Opened ${app.label}."
                            }
                        } catch (error: Exception) {
                            status = "Could not open ${app.label}: ${error.message ?: "unknown error"}"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(app.label) }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun readDeviceInfo(context: android.content.Context): String {
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val batteryText = if (level >= 0 && scale > 0) "${(level * 100) / scale}%" else "Unavailable"
    val stats = StatFs(Environment.getDataDirectory().path)
    val total = stats.totalBytes
    val available = stats.availableBytes
    val model = listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.joinToString(" ")
    return "Device: $model\nAndroid: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nBattery: $batteryText\nStorage: ${formatBytes(available)} available of ${formatBytes(total)}"
}

private fun formatBytes(value: Long): String =
    String.format(Locale.ROOT, "%.1f GB", value / 1_000_000_000.0)
