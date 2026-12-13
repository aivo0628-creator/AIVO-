package com.aivo.app.photo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.view.PreviewView
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal object AivoImageIntakePolicy {
    const val MAX_IMAGE_BYTES = 20L * 1024L * 1024L

    private val allowedMimeTypes = setOf("image/jpeg", "image/png", "image/webp")

    fun isAllowed(mimeType: String?, sizeBytes: Long?): Boolean =
        mimeType?.trim()?.lowercase() in allowedMimeTypes &&
            sizeBytes != null &&
            sizeBytes in 1L..MAX_IMAGE_BYTES
}

@Composable
fun AivoPhotoIntakeCard(language: String) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val cameraProviderFuture = remember(context) { ProcessCameraProvider.getInstance(context) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraActive by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var captureFile by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf("Camera is OFF. Choose an image or explicitly enable the camera.") }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
        cameraActive = granted
        status = if (granted) "Camera enabled while this screen is visible." else "Camera permission denied; image selection remains available."
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                        context.contentResolver.takePersistableUriPermission(uri, flags)
                        val details = context.contentResolver.query(
                            uri,
                            arrayOf(OpenableColumns.SIZE),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (!cursor.moveToFirst()) null else {
                                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else null
                            }
                        }
                        val mime = context.contentResolver.getType(uri)
                        if (!AivoImageIntakePolicy.isAllowed(mime, details)) {
                            runCatching { context.contentResolver.releasePersistableUriPermission(uri, flags) }
                            null
                        } else {
                            decodeImage(context, uri)
                        }
                    } catch (_: Exception) {
                        runCatching { context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        null
                    }
                }
                if (result != null) {
                    clearCapture(captureFile)
                    captureFile = null
                    if (selectedUri != uri) {
                        selectedUri?.let { old ->
                            runCatching { context.contentResolver.releasePersistableUriPermission(old, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        }
                    }
                    selectedUri = uri
                    previewBitmap = result
                    status = "Image preview ready. The image remains on this device; no upload occurred."
                } else {
                    status = "Image rejected or unavailable. Select an image up to 20 MiB."
                }
            }
        }
    }

    val latestCameraActive by rememberUpdatedState(cameraActive)

    DisposableEffect(lifecycleOwner, cameraActive) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                cameraActive = false
            } else if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                cameraGranted = granted
                if (!granted) cameraActive = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cameraProviderFuture.addListener({
                runCatching { cameraProviderFuture.get().unbindAll() }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    LaunchedEffect(cameraActive, lifecycleOwner) {
        if (!cameraActive || !cameraGranted) {
            // Stop the camera as soon as the user disables it or the app leaves the foreground.
            // Lifecycle binding alone is not sufficient for the explicit in-app OFF control.
            cameraProviderFuture.addListener({
                runCatching { cameraProviderFuture.get().unbindAll() }
            }, ContextCompat.getMainExecutor(context))
        } else {
            cameraProviderFuture.addListener({
                if (!shouldBindCamera(latestCameraActive, lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))) {
                    return@addListener
                }
                runCatching {
                    val provider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture
                    )
                    status = "Live camera preview active. Capture only when you tap Capture."
                }.onFailure {
                    cameraActive = false
                    status = "Camera preview unavailable on this device."
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    fun clearPreview() {
        cameraActive = false
        selectedUri?.let { uri ->
            runCatching { context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        selectedUri = null
        clearCapture(captureFile)
        captureFile = null
        previewBitmap = null
        status = "Image preview cleared. No image was uploaded."
    }

    val labels = when (language) {
        "ur" -> listOf("AIVO Photo Studio — تصویر اور کیمرہ", "تصویر منتخب کریں", "کیمرہ آن کریں", "کیپچر کریں", "کیمرہ بند کریں", "پیش نظارہ صاف کریں")
        "hi" -> listOf("AIVO Photo Studio — इमेज और कैमरा", "छवि चुनें", "कैमरा चालू करें", "कैप्चर करें", "कैमरा बंद करें", "प्रीव्यू साफ़ करें")
        else -> listOf("AIVO Photo Studio — Image and Camera", "Choose image", "Enable camera", "Capture", "Turn camera off", "Clear preview")
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(labels[0], style = MaterialTheme.typography.titleMedium)
            Text("Images are selected explicitly and previewed locally. Camera permission is requested only after you tap Enable camera.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/*")) }) { Text(labels[1]) }
                OutlinedButton(onClick = {
                    if (cameraGranted) cameraActive = true
                    else cameraPermission.launch(Manifest.permission.CAMERA)
                }) { Text(labels[2]) }
            }
            if (cameraActive && cameraGranted) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val output = File(context.cacheDir, "aivo-photo-" + System.currentTimeMillis() + ".jpg")
                        val options = ImageCapture.OutputFileOptions.Builder(output).build()
                        imageCapture.takePicture(
                            options,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                    scope.launch {
                                        val bitmap = withContext(Dispatchers.IO) {
                                            if (output.length() in 1L..AivoImageIntakePolicy.MAX_IMAGE_BYTES) {
                                                decodeImageFile(output)
                                            } else null
                                        }
                                        if (bitmap == null) {
                                            clearCapture(output)
                                            status = "Captured image exceeds the 20 MiB limit or could not be decoded."
                                        } else {
                                            clearCapture(captureFile)
                                            selectedUri?.let { old ->
                                                runCatching { context.contentResolver.releasePersistableUriPermission(old, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                                            }
                                            selectedUri = null
                                            captureFile = output
                                            previewBitmap = bitmap
                                            status = "Photo captured to private app cache. It has not been uploaded."
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    clearCapture(output)
                                    status = "Camera capture failed. Check camera availability and try again."
                                }
                            }
                        )
                    }) { Text(labels[3]) }
                    OutlinedButton(onClick = { cameraActive = false }) { Text(labels[4]) }
                }
            }
            previewBitmap?.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Locally selected AIVO image preview",
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
                OutlinedButton(onClick = { clearPreview() }) { Text(labels[5]) }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
            Text("AI image understanding is unavailable until a multimodal AIVO provider is configured. AIVO does not upload this image. Photo editing will be handled inside AIVO Photo Studio; no external editor is launched.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

internal fun shouldBindCamera(cameraActive: Boolean, lifecycleStarted: Boolean): Boolean =
    cameraActive && lifecycleStarted

private fun clearCapture(file: File?) {
    if (file != null && file.exists()) runCatching { file.delete() }
}

private fun decodeImage(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun decodeImageFile(file: File): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    return BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight) }
    )
}

internal fun calculateSampleSize(width: Int, height: Int): Int {
    var sample = 1
    while (width / sample > 1280 || height / sample > 1280) sample *= 2
    return sample
}
