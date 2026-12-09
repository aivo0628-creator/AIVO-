package com.aivo.app.backup

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aivo.app.reminders.AivoReminderScheduler
import com.aivo.app.reminders.AivoReminderStore
import com.aivo.app.settings.AivoSettingsPreferences
import com.aivo.app.recovery.AivoSelfHealingRepository
import com.aivo.shared.recovery.AivoFailureCategory
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

@Composable
fun AivoBackupCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var pendingRestore by remember { mutableStateOf<AivoBackupBundle?>(null) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Backups are encrypted with a passphrase you choose. AIVO does not store the passphrase.") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            val password = passphrase.toCharArray()
            loading = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val preferences = context.getSharedPreferences(AivoSettingsPreferences.PREFERENCES_NAME, Context.MODE_PRIVATE)
                        val bundle = AivoBackupBundle(
                            formatVersion = AivoBackupBundle.CURRENT_FORMAT_VERSION,
                            backupId = UUID.randomUUID().toString(),
                            createdAtEpochMillis = System.currentTimeMillis(),
                            reminders = AivoReminderStore(context).load(),
                            settings = AivoBackupSettings(
                                language = preferences.getString("language", "en") ?: "en",
                                persona = preferences.getString("persona", "male") ?: "male",
                                theme = preferences.getString("theme", "dark") ?: "dark",
                                reminderNotificationsEnabled = AivoSettingsPreferences.reminderNotificationsEnabled(context),
                                messagingNotificationsEnabled = AivoSettingsPreferences.messagingNotificationsEnabled(context)
                            )
                        )
                        bundle.validate()
                        val payload = Gson().toJson(bundle).toByteArray(Charsets.UTF_8)
                        try {
                            val encrypted = AivoBackupManager.encrypt(payload, password)
                            try {
                                context.contentResolver.openOutputStream(uri, "w")?.use { it.write(encrypted) }
                                    ?: throw IllegalStateException("Could not open the selected backup destination.")
                            } finally {
                                encrypted.fill(0)
                            }
                        } finally {
                            payload.fill(0)
                        }
                    }
                    status = "Encrypted AIVO backup exported. It contains reminders and selected preferences only."
                } catch (error: Exception) {
                    status = error.message ?: "Backup export failed."
                } finally {
                    password.fill('\u0000')
                    passphrase = ""
                    confirmPassphrase = ""
                    loading = false
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val password = passphrase.toCharArray()
            loading = true
            scope.launch {
                var decrypted: ByteArray? = null
                try {
                    val bundle = withContext(Dispatchers.IO) {
                        val encrypted = readBounded(context, uri, AivoBackupManager.MAX_BACKUP_FILE_BYTES)
                        try {
                            decrypted = AivoBackupManager.decrypt(encrypted, password)
                        } finally {
                            encrypted.fill(0)
                        }
                        val parsed = Gson().fromJson(String(decrypted!!, Charsets.UTF_8), AivoBackupBundle::class.java)
                            ?: throw IllegalArgumentException("Backup file is empty or invalid.")
                        parsed.validate()
                        parsed
                    }
                    pendingRestore = bundle
                    status = "Backup verified. Review its contents before restoring."
                } catch (error: Exception) {
                    if (error is SecurityException) {
                        AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.BACKUP_AUTHENTICATION_FAILED)
                    }
                    status = error.message ?: "Backup import or passphrase verification failed."
                } finally {
                    decrypted?.fill(0)
                    password.fill('\u0000')
                    passphrase = ""
                    confirmPassphrase = ""
                    loading = false
                }
            }
        }
    }

    fun restoreBackup(bundle: AivoBackupBundle) {
        loading = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val store = AivoReminderStore(context)
                    val existingReminders = store.load()
                    store.save(bundle.reminders)
                    existingReminders.forEach { AivoReminderScheduler.cancel(context, it.id) }
                    bundle.reminders.filter { !it.isCompleted }.forEach { AivoReminderScheduler.schedule(context, it) }

                    val preferences = context.getSharedPreferences(AivoSettingsPreferences.PREFERENCES_NAME, Context.MODE_PRIVATE)
                    preferences.edit()
                        .putString("language", bundle.settings.language)
                        .putString("persona", bundle.settings.persona)
                        .putString("theme", bundle.settings.theme)
                        .apply()
                    AivoSettingsPreferences.writeBoolean(context, AivoSettingsPreferences.REMINDER_NOTIFICATIONS, bundle.settings.reminderNotificationsEnabled)
                    AivoSettingsPreferences.writeBoolean(context, AivoSettingsPreferences.MESSAGING_NOTIFICATIONS, bundle.settings.messagingNotificationsEnabled)
                }
                status = "Backup restored. Device-specific app lock, PC pairing, chat history, video projects/media, health data, and account tokens were not changed."
                pendingRestore = null
            } catch (error: Exception) {
                status = error.message ?: "Backup restore failed."
            } finally {
                loading = false
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Encrypted backup & restore", style = MaterialTheme.typography.titleMedium)
            Text("Export includes encrypted reminders and language/persona/theme plus notification preferences. It does not include chat history, video files/projects, accounts, health data, or pairing secrets. No cloud upload is used.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it.take(AivoBackupManager.MAX_PASSPHRASE_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Backup passphrase (12–128 characters)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            OutlinedTextField(
                value = confirmPassphrase,
                onValueChange = { confirmPassphrase = it.take(AivoBackupManager.MAX_PASSPHRASE_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Confirm passphrase for export") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            Button(
                enabled = !loading && passphrase.length in AivoBackupManager.MIN_PASSPHRASE_LENGTH..AivoBackupManager.MAX_PASSPHRASE_LENGTH && passphrase == confirmPassphrase,
                onClick = { exportLauncher.launch("AIVO-backup.aivobak") }
            ) { Text("Export encrypted backup") }
            Button(
                enabled = !loading && passphrase.length in AivoBackupManager.MIN_PASSPHRASE_LENGTH..AivoBackupManager.MAX_PASSPHRASE_LENGTH,
                onClick = { importLauncher.launch(arrayOf("application/octet-stream", "*/*")) }
            ) { Text("Select backup to verify") }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }

    pendingRestore?.let { bundle ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore AIVO backup?") },
            text = {
                Text("This will replace local reminders and restore language/persona/theme plus reminder and messaging notification preferences. Backup created at ${bundle.createdAtEpochMillis}; reminders: ${bundle.reminders.size}. Other local data remains unchanged.")
            },
            confirmButton = {
                TextButton(enabled = !loading, onClick = { restoreBackup(bundle) }) { Text("Restore backup") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } }
        )
    }
}

private fun readBounded(context: Context, uri: Uri, maxBytes: Int): ByteArray {
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("Could not open the selected backup file.")
    input.use { stream ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "Backup file exceeds the supported size limit." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
}
