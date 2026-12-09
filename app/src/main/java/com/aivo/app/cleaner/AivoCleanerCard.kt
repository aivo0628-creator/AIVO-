package com.aivo.app.cleaner

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AivoCleanerCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var treeUri by remember { mutableStateOf<Uri?>(null) }
    var result by remember { mutableStateOf<StorageScanResult?>(null) }
    var selectedUris by remember { mutableStateOf(setOf<String>()) }
    var loading by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Choose a folder to analyze. AIVO will not scan other folders or delete anything without confirmation.") }

    fun analyzeFolder(uri: Uri) {
        loading = true
        status = "Analyzing the selected folder…"
        scope.launch {
            try {
                result = withContext(Dispatchers.IO) { AivoStorageAnalyzer.analyze(context, uri) }
                selectedUris = emptySet()
                status = "Analysis complete. Review every candidate before selecting anything for deletion."
            } catch (error: Exception) {
                status = error.message ?: "The selected folder could not be analyzed."
            } finally {
                loading = false
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                try {
                    context.contentResolver.takePersistableUriPermission(uri, flags)
                    status = "Folder selected with read/write access. Deletion still requires a separate confirmation."
                } catch (_: SecurityException) {
                    context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    status = "Folder selected read-only. Analysis is available; deletion depends on provider write access."
                }
                treeUri = uri
                result = null
                selectedUris = emptySet()
            } catch (_: Exception) {
                status = "Folder access could not be retained. Select the folder again."
            }
        }
    }

    fun deleteSelectedFiles() {
        val selectedTree = treeUri ?: return
        val targets = selectedUris.toList()
        loading = true
        scope.launch {
            val deleted = withContext(Dispatchers.IO) {
                val root = DocumentFile.fromTreeUri(context, selectedTree)
                targets.count { target ->
                    val document = root?.let { findDocument(it, Uri.parse(target), 0) }
                    document?.isFile == true && document.canWrite() && document.delete()
                }
            }
            selectedUris = emptySet()
            confirmDelete = false
            try {
                result = withContext(Dispatchers.IO) { AivoStorageAnalyzer.analyze(context, selectedTree) }
                status = "$deleted of ${targets.size} selected files deleted. Original files not selected remain untouched."
            } catch (_: Exception) {
                status = "$deleted of ${targets.size} selected files deleted, but the folder could not be rescanned."
            } finally {
                loading = false
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Cleaner & storage optimizer", style = MaterialTheme.typography.titleMedium)
            Text("Scoped access only: AIVO analyzes only the folder you choose. It never deletes automatically.", style = MaterialTheme.typography.bodySmall)
            Button(enabled = !loading, onClick = { folderPicker.launch(null) }) { Text("Choose folder") }
            if (treeUri != null) {
                OutlinedButton(enabled = !loading, onClick = { analyzeFolder(treeUri!!) }) { Text("Analyze selected folder") }
            }
            result?.let { scan ->
                Text("Folder: ${scan.selectedFolderName}", style = MaterialTheme.typography.titleSmall)
                Text("Files scanned: ${scan.scannedFileCount} · Folder size: ${Formatter.formatFileSize(context, scan.selectedFolderBytes)}")
                Text("Device storage: ${Formatter.formatFileSize(context, scan.deviceAvailableBytes)} free of ${Formatter.formatFileSize(context, scan.deviceTotalBytes)}")
                Text("Review candidates: ${scan.candidates.size}", style = MaterialTheme.typography.titleSmall)
                if (scan.hashingWasLimited) {
                    Text("Duplicate hashing was limited to protect battery and storage performance.", style = MaterialTheme.typography.bodySmall)
                }
                if (scan.candidates.isEmpty()) {
                    Text("No large files or confirmed duplicate content were found within the scan limits.")
                }
                scan.candidates.forEach { candidate ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(
                            checked = candidate.uri in selectedUris,
                            onCheckedChange = { checked ->
                                selectedUris = if (checked) selectedUris + candidate.uri else selectedUris - candidate.uri
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(candidate.displayName, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${Formatter.formatFileSize(context, candidate.sizeBytes)} · ${candidate.reasons.joinToString()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                Button(
                    enabled = !loading && selectedUris.isNotEmpty(),
                    onClick = { confirmDelete = true }
                ) { Text("Review and delete selected (${selectedUris.size})") }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Confirm file deletion") },
            text = { Text("Delete ${selectedUris.size} selected file(s) from the folder you chose? This cannot be undone. AIVO will not delete any unselected file.") },
            confirmButton = {
                TextButton(onClick = { deleteSelectedFiles() }) { Text("Delete selected files") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

private fun findDocument(root: DocumentFile, target: Uri, depth: Int): DocumentFile? {
    if (root.uri == target) return root
    if (!root.isDirectory || depth > AivoStorageAnalyzer.MAX_DIRECTORY_DEPTH) return null
    for (child in root.listFiles()) {
        val found = findDocument(child, target, depth + 1)
        if (found != null) return found
    }
    return null
}
