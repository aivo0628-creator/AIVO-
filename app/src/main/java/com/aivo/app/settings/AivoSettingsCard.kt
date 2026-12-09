package com.aivo.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AivoSettingsCard(
    reminderNotificationsEnabled: Boolean,
    messagingNotificationsEnabled: Boolean,
    lockScreenUpdatesEnabled: Boolean,
    appLockEnabled: Boolean,
    onSettingChanged: (String, Boolean) -> Unit,
    onAppLockChanged: (Boolean) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Settings & personalization", style = MaterialTheme.typography.titleMedium)
            SettingToggle("Reminder notifications", "Show scheduled AIVO reminder notifications.", reminderNotificationsEnabled) {
                onSettingChanged(AivoSettingsPreferences.REMINDER_NOTIFICATIONS, it)
            }
            SettingToggle("Messaging notifications", "Allow supported WhatsApp/SMS notifications in AIVO's in-memory notification center.", messagingNotificationsEnabled) {
                onSettingChanged(AivoSettingsPreferences.MESSAGING_NOTIFICATIONS, it)
            }
            SettingToggle("Lock-screen task status", "Allow the user-started AIVO foreground status notification.", lockScreenUpdatesEnabled) {
                onSettingChanged(AivoSettingsPreferences.LOCK_SCREEN_UPDATES, it)
            }
            SettingToggle("Biometric / device PIN app lock", "Lock AIVO when it leaves the foreground. Unlock with Android biometrics or your device PIN/password; AIVO never stores your PIN.", appLockEnabled) {
                onAppLockChanged(it)
            }
            Text("Microphone: OFF by default. Only explicit on-demand voice controls are planned; background wake-word listening is not available.", style = MaterialTheme.typography.bodySmall)
            Text("Accounts: Google, Apple, Email, GitHub, and Microsoft sign-in are unavailable until real identity providers are configured.", style = MaterialTheme.typography.bodySmall)
            Text("PC devices: no paired Windows agent is configured. Pairing and cross-device synchronization remain unavailable.", style = MaterialTheme.typography.bodySmall)
            Text("Avatar: Male/Female persona selection is available above; realistic half-body avatar artwork and lip-sync remain incomplete.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}
