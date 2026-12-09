package com.aivo.app.documents

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.aivo.shared.documents.DocumentFormat
import com.aivo.shared.documents.DocumentMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun AivoDocumentLibraryCard(language: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { AndroidEncryptedDocumentLibraryStore(context) }
    val accountId = remember(context) {
        val preferences = context.getSharedPreferences("aivo_preferences", android.content.Context.MODE_PRIVATE)
        preferences.getString("local_offline_document_account_id", null) ?: UUID.randomUUID().toString().also {
            check(preferences.edit().putString("local_offline_document_account_id", it).commit()) {
                "Unable to initialize the local document account."
            }
        }
    }
    val documents = remember { mutableStateListOf<DocumentMetadata>() }
    var search by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Choose files explicitly; AIVO never scans your storage.") }

    val labels = when (language) {
        "ur" -> listOf("محفوظ فائل لائبریری", "فائل منتخب کریں", "AIVO سے ہٹائیں", "کھولیں", "فائل کا نام تلاش کریں", "کوئی فائل درآمد نہیں ہوئی۔", "فائل دستیاب نہیں", "صرف منتخب PDF، DOCX، TXT، Markdown، CSV اور تصاویر سپورٹ ہیں۔", "فائل 100 MiB سے بڑی ہے یا سائز معلوم نہیں۔", "فائل تک مستقل محفوظ رسائی نہیں مل سکی۔")
        "hi" -> listOf("सुरक्षित फ़ाइल लाइब्रेरी", "फ़ाइल चुनें", "AIVO से हटाएँ", "खोलें", "फ़ाइल नाम खोजें", "कोई फ़ाइल आयात नहीं हुई।", "फ़ाइल उपलब्ध नहीं", "केवल चुनी हुई PDF, DOCX, TXT, Markdown, CSV और छवियाँ समर्थित हैं।", "फ़ाइल 100 MiB से बड़ी है या आकार उपलब्ध नहीं है।", "फ़ाइल की स्थायी सुरक्षित पहुँच नहीं मिली।")
        else -> listOf("Secure file library", "Choose files", "Remove from AIVO", "Open", "Search file names", "No files imported.", "File unavailable", "Only selected PDF, DOCX, TXT, Markdown, CSV and image formats are supported.", "File is over 100 MiB or its size is unknown.", "Persistent read access could not be granted.")
    }

    fun refresh(query: String = search) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (query.isBlank()) store.list(accountId, 100)
                else store.search(accountId, com.aivo.shared.documents.DocumentSearchQuery(query, 100))
            }
            documents.clear()
            documents.addAll(result)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    val details = context.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (!cursor.moveToFirst()) null else {
                            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                            val name = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                            val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else null
                            name to size
                        }
                    }
                    val name = details?.first?.takeIf { it.isNotBlank() } ?: "Selected document"
                    val size = details?.second
                    if (size == null || size < 0 || size > MAX_DOCUMENT_BYTES) {
                        context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        return@withContext labels[8]
                    }
                    val suppliedMimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
                    val format = DocumentFormat.fromMimeType(suppliedMimeType) ?: DocumentFormat.fromFileName(name)
                    if (format == null) {
                        context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        return@withContext labels[7]
                    }
                    val mimeType = resolveDocumentMimeType(suppliedMimeType, name, format)
                    val metadata = DocumentMetadata(
                        id = UUID.randomUUID().toString(),
                        accountId = accountId,
                        displayName = name.take(255),
                        mimeType = mimeType.take(128),
                        format = format,
                        sizeBytes = size,
                        importedAtEpochMillis = System.currentTimeMillis(),
                        contentUri = uri.toString()
                    )
                    store.upsert(accountId, metadata)
                    "Imported: ${metadata.displayName}"
                } catch (_: SecurityException) {
                    runCatching { context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    labels[9]
                } catch (_: Exception) {
                    runCatching { context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    labels[5]
                }
            }
            status = result
            refresh()
        }
    }

    LaunchedEffect(accountId) { refresh("") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(labels[0], style = MaterialTheme.typography.titleMedium)
            Text("Metadata is AES-GCM encrypted. Files stay with their original document provider; no file bytes are uploaded or copied.")
            OutlinedButton(onClick = {
                picker.launch(arrayOf(
                    "application/pdf",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "text/plain",
                    "text/markdown",
                    "text/csv",
                    "image/*"
                ))
            }) { Text(labels[1]) }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it; refresh(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(labels[4]) },
                singleLine = true
            )
            if (documents.isEmpty()) Text(labels[5], style = MaterialTheme.typography.bodySmall)
            documents.forEach { document ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(document.displayName, style = MaterialTheme.typography.titleSmall)
                    Text("${document.format.name} · ${document.sizeBytes / 1024} KiB", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val uri = document.contentUri?.let(Uri::parse)
                            if (uri == null) {
                                status = labels[6]
                            } else {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, document.mimeType)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    status = labels[6]
                                }
                            }
                        }) { Text(labels[3]) }
                        OutlinedButton(onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    store.delete(accountId, document.id)
                                    document.contentUri?.let { value ->
                                        runCatching {
                                            context.contentResolver.releasePersistableUriPermission(
                                                Uri.parse(value),
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                            )
                                        }
                                    }
                                }
                                refresh()
                                status = labels[2] + ": " + document.displayName
                            }
                        }) { Text(labels[2]) }
                    }
                }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private const val MAX_DOCUMENT_BYTES = 100L * 1024 * 1024

private fun resolveDocumentMimeType(supplied: String, fileName: String, format: DocumentFormat): String {
    if (supplied in format.mimeTypes) return supplied
    val inferred = when (fileName.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "txt" -> "text/plain"
        "md", "markdown" -> "text/markdown"
        "csv" -> "text/csv"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> null
    }
    return inferred?.takeIf { it in format.mimeTypes } ?: format.mimeTypes.first()
}
