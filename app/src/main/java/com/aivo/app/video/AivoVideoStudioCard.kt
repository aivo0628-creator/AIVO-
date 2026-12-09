package com.aivo.app.video

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.media.MediaMetadataRetriever
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aivo.shared.video.VideoProject
import com.aivo.shared.video.VideoTimelineClip
import com.aivo.shared.video.VideoProcessingStatus
import com.aivo.shared.video.VideoExportStatus
import com.aivo.app.recovery.AivoSelfHealingRepository
import com.aivo.shared.recovery.AivoFailureCategory
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AivoVideoStudioCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var projects by remember { mutableStateOf<List<VideoProject>>(emptyList()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Video projects are stored encrypted on this device.") }
    var deleteTarget by remember { mutableStateOf<VideoProject?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        try {
            projects = withContext(Dispatchers.IO) { AivoVideoProjectStore(context).load() }
            selectedId = projects.firstOrNull()?.projectId
            loaded = true
        } catch (_: Exception) {
            status = "Encrypted video projects could not be loaded. Existing data was not overwritten."
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                loading = true
                scope.launch {
                    try {
                        val metadata = withContext(Dispatchers.IO) {
                            readDisplayName(context, uri) to readDurationMillis(context, uri).coerceAtLeast(1L)
                        }
                        val now = System.currentTimeMillis()
                        val project = VideoProject(
                            projectId = UUID.randomUUID().toString(),
                            title = metadata.first.substringBeforeLast('.', metadata.first).take(120).ifBlank { "Untitled video" },
                            createdAtEpochMillis = now,
                            updatedAtEpochMillis = now,
                            clips = listOf(
                                VideoTimelineClip(
                                    clipId = UUID.randomUUID().toString(),
                                    sourceUri = uri.toString(),
                                    sourceStartMillis = 0L,
                                    sourceEndMillis = metadata.second,
                                    timelineStartMillis = 0L
                                )
                            ),
                            processingStatus = VideoProcessingStatus.IMPORTED,
                            exportStatus = VideoExportStatus.NOT_STARTED
                        )
                        val updated = projects + project
                        withContext(Dispatchers.IO) { AivoVideoProjectStore(context).save(updated) }
                        projects = updated
                        selectedId = project.projectId
                        status = "Video imported. Project metadata is encrypted; timeline editing and export are not available yet."
                    } catch (error: Exception) {
                        status = "Could not import this video: ${error.message ?: "permission or media access failed"}"
                    } finally {
                        loading = false
                    }
                }
            } catch (error: Exception) {
                status = error.message ?: "Video permission could not be retained."
            }
        }
    }

    val selectedProject = projects.firstOrNull { it.projectId == selectedId }
    val selectedUri = selectedProject?.clips?.firstOrNull()?.sourceUri
    val preview = remember(selectedUri) {
        selectedUri?.let { uriString ->
            VideoView(context).apply {
                setVideoURI(Uri.parse(uriString))
                setOnPreparedListener { player ->
                    player.pause()
                    status = "Preview ready. Tap Play preview to start playback."
                }
                setOnErrorListener { _, _, _ ->
                    AivoSelfHealingRepository.recordAsync(context, AivoFailureCategory.VIDEO_SOURCE_ACCESS_LOST)
                    status = "Preview unavailable. The source file may have moved or its permission was revoked."
                    true
                }
            }
        }
    }

    DisposableEffect(preview) {
        onDispose { preview?.stopPlayback() }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AIVO Video Studio", style = MaterialTheme.typography.titleMedium)
            Text("Import and organize video projects with local preview. This foundation is not a complete video editor.", style = MaterialTheme.typography.bodySmall)
            Button(
                enabled = loaded && !loading && projects.size < AivoVideoProjectStore.MAX_PROJECTS,
                onClick = { picker.launch(arrayOf("video/*")) }
            ) { Text("Select video") }

            if (projects.isEmpty()) {
                Text("No video projects yet.")
            } else {
                Text("Projects (${projects.size}/${AivoVideoProjectStore.MAX_PROJECTS})", style = MaterialTheme.typography.titleSmall)
                projects.forEach { project ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { selectedId = project.projectId }) {
                            Text(if (selectedId == project.projectId) "Selected: ${project.title}" else project.title)
                        }
                        OutlinedButton(onClick = { deleteTarget = project }) { Text("Delete") }
                    }
                }
            }

            if (selectedProject != null && preview != null) {
                Text("Preview: ${selectedProject.title}", style = MaterialTheme.typography.titleSmall)
                AndroidView(factory = { preview }, modifier = Modifier.fillMaxWidth().height(210.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { preview.start() }) { Text("Play preview") }
                    OutlinedButton(onClick = { preview.pause() }) { Text("Pause") }
                }
                Text("Timeline: 1 imported clip · Processing: ${selectedProject.processingStatus} · Export: ${selectedProject.exportStatus}", style = MaterialTheme.typography.bodySmall)
                Text("Timeline editing, effects, rendering, and export are not available in this foundation build.", style = MaterialTheme.typography.bodySmall)
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete video project?") },
            text = { Text("This removes the encrypted project record and its saved URI permission. The original video file will not be deleted.") },
            confirmButton = {
                TextButton(enabled = !loading, onClick = {
                    val target = deleteTarget!!
                    loading = true
                    scope.launch {
                        try {
                            val updated = projects.filterNot { it.projectId == target.projectId }
                            withContext(Dispatchers.IO) { AivoVideoProjectStore(context).save(updated) }
                            try {
                                context.contentResolver.releasePersistableUriPermission(
                                    Uri.parse(target.clips.first().sourceUri),
                                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                            } catch (_: Exception) { }
                            projects = updated
                            if (selectedId == target.projectId) selectedId = updated.firstOrNull()?.projectId
                            status = "Video project removed. Original media file was not deleted."
                        } catch (error: Exception) {
                            status = error.message ?: "Unable to delete video project."
                        } finally {
                            deleteTarget = null
                            loading = false
                        }
                    }
                }) { Text("Delete project") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

private fun readDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) return cursor.getString(index).orEmpty()
        }
    }
    return "Untitled video"
}

private fun readDurationMillis(context: Context, uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1L
    } catch (_: Exception) {
        1L
    } finally {
        retriever.release()
    }
}
