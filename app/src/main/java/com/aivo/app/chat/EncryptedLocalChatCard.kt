package com.aivo.app.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aivo.shared.chat.AivoLocale
import com.aivo.shared.chat.ChatMessage
import com.aivo.shared.chat.ConversationStatus
import com.aivo.shared.chat.ConversationSummary
import com.aivo.shared.chat.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * A real, device-local conversation journal. It deliberately does not pretend
 * that an AI response exists while no chat inference provider is configured.
 */
@Composable
fun EncryptedLocalChatCard(language: String) {
    val context = LocalContext.current
    val store = remember(context) { AndroidEncryptedConversationHistoryStore(context) }
    val localAccountId = remember(context) {
        val preferences = context.getSharedPreferences("aivo_preferences", android.content.Context.MODE_PRIVATE)
        preferences.getString("local_offline_account_id", null) ?: UUID.randomUUID().toString().also { generated ->
            check(preferences.edit().putString("local_offline_account_id", generated).commit()) {
                "Unable to initialize the local offline account."
            }
        }
    }
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var draft by remember { mutableStateOf("") }
    var conversationId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var historyStatus by remember { mutableStateOf("Loading encrypted local history…") }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val locale = when (language) {
        "ur" -> AivoLocale.URDU
        "hi" -> AivoLocale.HINDI
        else -> AivoLocale.ENGLISH
    }
    val labels = when (language) {
        "ur" -> listOf("مقامی محفوظ چیٹ", "یہ گفتگو اس ڈیوائس پر AES-GCM کے ذریعے محفوظ ہے۔ AI جواب سروس ابھی منسلک نہیں۔", "پیغام لکھیں", "پیغام شامل کریں", "نئی گفتگو", "محفوظ گفتگوئیں", "محفوظ چیٹ محفوظ کریں", "آخری محفوظ گفتگو کھولیں", "محفوظ گفتگو حذف کریں", "محفوظ گفتگو حذف کریں؟", "یہ عمل واپس نہیں ہو سکتا۔", "حذف کریں", "منسوخ")
        "hi" -> listOf("एन्क्रिप्टेड स्थानीय चैट", "यह बातचीत इस डिवाइस पर AES-GCM से सुरक्षित है। AI उत्तर सेवा अभी जुड़ी नहीं है।", "संदेश लिखें", "संदेश जोड़ें", "नई बातचीत", "सहेजी गई बातचीत", "एन्क्रिप्टेड चैट सहेजें", "नवीनतम सहेजी गई बातचीत खोलें", "सहेजी गई बातचीत हटाएँ", "सहेजी गई बातचीत हटाएँ?", "यह कार्रवाई वापस नहीं की जा सकती।", "हटाएँ", "रद्द करें")
        else -> listOf("Encrypted local chat", "This conversation is encrypted on this device with AES-GCM. The AI response service is not connected yet.", "Write a message", "Add message", "New conversation", "Saved conversations", "Save encrypted chat", "Load latest saved conversation", "Delete saved conversation", "Delete saved conversation?", "This action cannot be undone.", "Delete", "Cancel")
    }

    LaunchedEffect(store) {
        historyStatus = try {
            val count = withContext(Dispatchers.IO) {
                store.list(localAccountId, limit = 20).size
            }
            "$count saved conversation(s) on this device."
        } catch (_: Exception) {
            "Encrypted history is unavailable. Check device lock-screen security and try again."
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(labels[0], style = MaterialTheme.typography.titleMedium)
            Text(labels[1], style = MaterialTheme.typography.bodySmall)
            messages.takeLast(50).forEach { message ->
                Text(
                    text = (if (message.role == MessageRole.USER) "You: " else "AIVO: ") + message.content,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(labels[2]) },
                minLines = 2
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotEmpty()) {
                            val now = System.currentTimeMillis()
                            messages.add(
                                ChatMessage(
                                    id = UUID.randomUUID().toString(),
                                    role = MessageRole.USER,
                                    content = text,
                                    createdAtEpochMillis = now,
                                    locale = locale
                                )
                            )
                            draft = ""
                            historyStatus = "Message added. Tap Save to encrypt it on this device."
                        }
                    },
                    enabled = draft.isNotBlank()
                ) { Text(labels[3]) }
                OutlinedButton(onClick = {
                    conversationId = UUID.randomUUID().toString()
                    createdAt = System.currentTimeMillis()
                    messages.clear()
                    historyStatus = "New local conversation ready."
                }) { Text(labels[4]) }
            }
            OutlinedButton(
                onClick = {
                    if (messages.isNotEmpty()) {
                        val now = System.currentTimeMillis()
                        val firstUserText = messages.firstOrNull { it.role == MessageRole.USER }?.content
                        val summary = ConversationSummary(
                            id = conversationId,
                            title = firstUserText?.take(60) ?: "AIVO conversation",
                            createdAtEpochMillis = createdAt,
                            updatedAtEpochMillis = now,
                            status = ConversationStatus.ACTIVE,
                            messageCount = messages.size
                        )
                        val messageSnapshot = messages.toList()
                        historyStatus = "Saving encrypted conversation…"
                        scope.launch {
                            historyStatus = try {
                                withContext(Dispatchers.IO) {
                                    store.save(localAccountId, summary, messageSnapshot)
                                }
                                "Conversation encrypted and saved on this device."
                            } catch (error: Exception) {
                                "Could not save encrypted history: ${error.message ?: "unknown error"}"
                            }
                        }
                    }
                },
                enabled = messages.isNotEmpty()
            ) { Text(labels[6]) }
            Text(labels[5], style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = {
                scope.launch {
                    historyStatus = try {
                        val summaries = withContext(Dispatchers.IO) { store.list(localAccountId, 20) }
                        if (summaries.isEmpty()) {
                            "No saved conversations yet."
                        } else {
                            val latest = summaries.first()
                            val restored = withContext(Dispatchers.IO) {
                                store.find(localAccountId, latest.id)
                            }
                            conversationId = latest.id
                            createdAt = latest.createdAtEpochMillis
                            messages.clear()
                            messages.addAll(restored)
                            "Loaded: ${latest.title}"
                        }
                    } catch (error: Exception) {
                        "Could not load encrypted history: ${error.message ?: "unknown error"}"
                    }
                }
            }) { Text(labels[7]) }
            OutlinedButton(
                onClick = { showDeleteConfirmation = true },
                enabled = messages.isNotEmpty()
            ) { Text(labels[8]) }
            Text(historyStatus, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(labels[9]) },
            text = { Text(labels[10]) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    scope.launch {
                        try {
                            val exists = withContext(Dispatchers.IO) {
                                store.list(localAccountId, 200).any { it.id == conversationId }
                            }
                            if (!exists) {
                                historyStatus = "This conversation has not been saved."
                            } else {
                                withContext(Dispatchers.IO) { store.delete(localAccountId, conversationId) }
                                conversationId = UUID.randomUUID().toString()
                                createdAt = System.currentTimeMillis()
                                messages.clear()
                                historyStatus = "Saved conversation deleted."
                            }
                        } catch (error: Exception) {
                            historyStatus = "Could not delete encrypted history: ${error.message ?: "unknown error"}"
                        }
                    }
                }) { Text(labels[11]) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text(labels[12]) }
            }
        )
    }
}

