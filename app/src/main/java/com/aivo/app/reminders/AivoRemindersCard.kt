package com.aivo.app.reminders

import android.Manifest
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
import androidx.compose.material3.OutlinedTextField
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
import java.util.Calendar
import java.util.Date
import java.util.UUID
import com.aivo.app.recovery.AivoSelfHealingRepository
import com.aivo.shared.recovery.AivoFailureCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AivoRemindersCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var reminders by remember { mutableStateOf<List<AivoReminder>>(emptyList()) }
    var title by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("10") }
    var recurrence by remember { mutableStateOf("none") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingTitle by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Reminders are stored encrypted on this device.") }
    var loaded by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        status = if (granted) "Notification permission granted." else
            "Notification permission denied. Reminder data is saved, but Android may hide reminder notifications."
    }

    LaunchedEffect(context) {
        try {
            reminders = withContext(Dispatchers.IO) { AivoReminderStore(context).load() }
            reminders.filter { !it.isCompleted }
                .forEach { AivoReminderScheduler.schedule(context, it) }
            loaded = true
        } catch (_: Exception) {
            AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.ENCRYPTED_STORAGE_READ_FAILED)
            status = "Encrypted reminders could not be loaded. Existing data was not overwritten."
        }
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            status = "Notification permission is available."
        }
    }

    fun persist(updated: List<AivoReminder>) {
        saving = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { AivoReminderStore(context).save(updated) }
                reminders = updated
                status = "Reminder changes saved with Android Keystore encryption."
            } catch (error: Exception) {
                AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.ENCRYPTED_STORAGE_WRITE_FAILED)
                status = error.message ?: "Unable to save reminder changes."
            } finally {
                saving = false
            }
        }
    }

    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val tomorrowStart = Calendar.getInstance().apply { timeInMillis = todayStart; add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
    val completedToday = reminders.count { it.isCompleted && (it.completedAtEpochMillis ?: 0L) >= todayStart }
    val dueToday = reminders.count { !it.isCompleted && it.dueAtEpochMillis in todayStart until tomorrowStart }
    val pending = reminders.count { !it.isCompleted }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Reminders & productivity", style = MaterialTheme.typography.titleMedium)
            Text("Today: $completedToday completed · $dueToday due today · $pending pending", style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Reminder or task") },
                singleLine = true
            )
            OutlinedTextField(
                value = minutes,
                onValueChange = { minutes = it.filter(Char::isDigit).take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Remind me in minutes (1–525600)") },
                singleLine = true
            )
            Text("Repeat")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("none" to "Once", "daily" to "Daily", "weekly" to "Weekly").forEach { (value, label) ->
                    if (recurrence == value) Button(onClick = { recurrence = value }) { Text(label) }
                    else OutlinedButton(onClick = { recurrence = value }) { Text(label) }
                }
            }
            Button(
                enabled = loaded && !saving && title.isNotBlank() && (minutes.toLongOrNull() ?: 0L) in 1L..525600L && reminders.size < AivoReminderStore.MAX_REMINDERS,
                onClick = {
                    requestNotificationPermission()
                    val delayMillis = (minutes.toLongOrNull() ?: 10L) * 60_000L
                    val reminder = AivoReminder(
                        id = UUID.randomUUID().toString(),
                        title = title.trim(),
                        dueAtEpochMillis = System.currentTimeMillis() + delayMillis,
                        recurrence = recurrence
                    )
                    val updated = reminders + reminder
                    saving = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { AivoReminderStore(context).save(updated) }
                            reminders = updated
                            AivoReminderScheduler.schedule(context, reminder)
                            title = ""
                            status = "Reminder scheduled. Android may deliver inexact alarms later to save battery."
                        } catch (error: Exception) {
                            AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.ENCRYPTED_STORAGE_WRITE_FAILED)
                            status = error.message ?: "Unable to schedule reminder."
                        } finally {
                            saving = false
                        }
                    }
                }
            ) { Text("Save and schedule reminder") }

            reminders.sortedBy { it.dueAtEpochMillis }.forEach { reminder ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (reminder.isCompleted) "Completed" else "Pending", style = MaterialTheme.typography.labelSmall)
                    if (editingId == reminder.id) {
                        OutlinedTextField(
                            value = editingTitle,
                            onValueChange = { editingTitle = it.take(120) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Edit task title") },
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                if (editingTitle.isNotBlank()) {
                                    persist(reminders.map { if (it.id == reminder.id) it.copy(title = editingTitle.trim()) else it })
                                    editingId = null
                                }
                            }, enabled = editingTitle.isNotBlank()) { Text("Save edit") }
                            OutlinedButton(onClick = { editingId = null }) { Text("Cancel") }
                        }
                    } else {
                        Text(reminder.title, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(reminder.dueAtEpochMillis)) +
                            " · " + reminder.recurrence,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (editingId != reminder.id) {
                            OutlinedButton(onClick = {
                                editingId = reminder.id
                                editingTitle = reminder.title
                            }) { Text("Edit") }
                        }
                        if (!reminder.isCompleted) {
                            OutlinedButton(onClick = {
                                AivoReminderScheduler.cancel(context, reminder.id)
                                persist(reminders.map {
                                    if (it.id == reminder.id) it.copy(isCompleted = true, completedAtEpochMillis = System.currentTimeMillis()) else it
                                })
                            }) { Text("Complete") }
                        }
                        OutlinedButton(onClick = {
                            AivoReminderScheduler.cancel(context, reminder.id)
                            persist(reminders.filterNot { it.id == reminder.id })
                        }) { Text("Delete") }
                    }
                }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
