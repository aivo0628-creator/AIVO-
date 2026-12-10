package com.aivo.app.knowledge

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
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
import com.aivo.shared.knowledge.KnowledgeApproval
import com.aivo.shared.knowledge.KnowledgeNote
import com.aivo.shared.knowledge.KnowledgeSearchQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.util.UUID

@Composable
fun AivoKnowledgeLibraryCard(language: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { AndroidEncryptedKnowledgeLibraryStore(context) }
    val accountId = remember(context) {
        val prefs = context.getSharedPreferences("aivo_preferences", android.content.Context.MODE_PRIVATE)
        prefs.getString("local_knowledge_account_id", null) ?: UUID.randomUUID().toString().also {
            check(prefs.edit().putString("local_knowledge_account_id", it).commit())
        }
    }
    val notes = remember { mutableStateListOf<KnowledgeNote>() }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var tags by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Notes are encrypted on this device. Only notes you approve can be prepared for AI retrieval.") }
    var pendingDelete by remember { mutableStateOf<KnowledgeNote?>(null) }

    val labels = when (language) {
        "ur" -> listOf("ذاتی علم کی لائبریری", "عنوان", "نوٹ", "کیٹیگری", "ٹیگز (کاما سے الگ)", "تلاش", "نیا نوٹ", "محفوظ کریں", "منظور کریں", "ایکسپورٹ منظور شدہ", "حذف", "منظور شدہ", "منظوری درکار", "منسوخ", "نوٹ محفوظ ہو گیا", "نوٹ منتخب کریں")
        "hi" -> listOf("व्यक्तिगत ज्ञान लाइब्रेरी", "शीर्षक", "नोट", "श्रेणी", "टैग (कॉमा से अलग)", "खोजें", "नया नोट", "सहेजें", "स्वीकृत करें", "स्वीकृत नोट निर्यात", "हटाएँ", "स्वीकृत", "अनुमति बाकी", "रद्द करें", "नोट सहेजा गया", "नोट चुनें")
        else -> listOf("Personal knowledge library", "Title", "Note", "Category", "Tags (comma separated)", "Search", "New note", "Save", "Approve", "Export approved", "Delete", "Approved", "Approval required", "Cancel", "Note saved", "Select a note")
    }

    fun refresh(query: String = search) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (query.isBlank()) store.list(accountId, 100)
                else store.search(accountId, KnowledgeSearchQuery(query, 100))
            }
            notes.clear()
            notes.addAll(result)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) { store.exportApproved(accountId, 100) }
            val json = com.google.gson.Gson().toJson(result)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(json.toByteArray(StandardCharsets.UTF_8))
                } ?: error("Unable to open export destination.")
            }.onSuccess { status = "Approved notes exported." }
                .onFailure { status = "Export failed: destination unavailable." }
        }
    }

    fun load(note: KnowledgeNote) {
        selectedId = note.id
        title = note.title
        content = note.content
        category = note.category
        tags = note.tags.joinToString(", ")
    }

    LaunchedEffect(accountId) { refresh("") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(labels[0], style = MaterialTheme.typography.titleMedium)
            Text("AES-GCM encrypted local storage. No notes are uploaded. AI retrieval is limited to explicitly approved notes.")
            OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text(labels[1]) }, singleLine = true)
            OutlinedTextField(content, { content = it }, modifier = Modifier.fillMaxWidth(), label = { Text(labels[2]) }, minLines = 3)
            OutlinedTextField(category, { category = it }, modifier = Modifier.fillMaxWidth(), label = { Text(labels[3]) }, singleLine = true)
            OutlinedTextField(tags, { tags = it }, modifier = Modifier.fillMaxWidth(), label = { Text(labels[4]) }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    selectedId = null
                    title = ""; content = ""; category = "General"; tags = ""
                }) { Text(labels[6]) }
                OutlinedButton(onClick = {
                    val now = System.currentTimeMillis()
                    runCatching {
                        val existing = selectedId?.let { id -> notes.firstOrNull { it.id == id } }
                        val note = KnowledgeNote(
                            id = selectedId ?: UUID.randomUUID().toString(),
                            accountId = accountId,
                            title = title.trim(),
                            content = content.trim(),
                            category = category.trim(),
                            tags = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                            approval = KnowledgeApproval.PENDING,
                            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
                            updatedAtEpochMillis = now
                        )
                        scope.launch {
                            withContext(Dispatchers.IO) { store.upsert(accountId, note) }
                            status = labels[14]
                            selectedId = note.id
                            refresh()
                        }
                    }.onFailure { status = it.message ?: "Invalid note." }
                }) { Text(labels[7]) }
                OutlinedButton(onClick = { exportLauncher.launch("aivo-approved-knowledge.json") }) { Text(labels[9]) }
            }
            OutlinedTextField(search, { search = it; refresh(it) }, modifier = Modifier.fillMaxWidth(), label = { Text(labels[5]) }, singleLine = true)
            if (notes.isEmpty()) Text(labels[15], style = MaterialTheme.typography.bodySmall)
            notes.forEach { note ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(note.title, style = MaterialTheme.typography.titleSmall)
                    Text("${note.category} · ${note.tags.joinToString()} · ${if (note.approval == KnowledgeApproval.APPROVED) labels[11] else labels[12]}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { load(note) }) { Text("Edit") }
                        if (note.approval != KnowledgeApproval.APPROVED) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { store.approve(accountId, note.id, System.currentTimeMillis()) }
                                    refresh()
                                }
                            }) { Text(labels[8]) }
                        }
                        OutlinedButton(onClick = { pendingDelete = note }) { Text(labels[10]) }
                    }
                }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }

    pendingDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(labels[10]) },
            text = { Text(note.title) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { store.delete(accountId, note.id) }
                        if (selectedId == note.id) {
                            selectedId = null; title = ""; content = ""
                        }
                        refresh()
                        pendingDelete = null
                    }
                }) { Text(labels[10]) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(labels[13]) } }
        )
    }
}
