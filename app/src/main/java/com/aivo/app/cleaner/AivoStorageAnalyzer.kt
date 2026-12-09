package com.aivo.app.cleaner

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.documentfile.provider.DocumentFile
import java.security.MessageDigest

data class StorageFileCandidate(
    val uri: String,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String?,
    val reasons: Set<String>
)

data class StorageScanResult(
    val selectedFolderName: String,
    val scannedFileCount: Int,
    val selectedFolderBytes: Long,
    val deviceTotalBytes: Long,
    val deviceAvailableBytes: Long,
    val candidates: List<StorageFileCandidate>,
    val hashingWasLimited: Boolean
)

internal object AivoStorageAnalyzer {
    fun analyze(context: Context, treeUri: Uri): StorageScanResult {
        require(treeUri.scheme == "content") { "Choose a valid shared-storage folder." }
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IllegalArgumentException("The selected folder is not accessible.")
        require(root.isDirectory && root.canRead()) { "The selected folder cannot be read." }

        val files = mutableListOf<DocumentFile>()
        collectFiles(root, 0, files)
        val totalBytes = files.sumOf { it.length().coerceAtLeast(0L) }
        val reasons = mutableMapOf<String, MutableSet<String>>()
        files.filter { it.length() >= LARGE_FILE_BYTES }.forEach { file ->
            reasons.getOrPut(file.uri.toString()) { mutableSetOf() }.add("Large file")
        }

        var hashedBytes = 0L
        var hashingLimited = files.size >= MAX_SCANNED_FILES || files.any { it.length() > MAX_SINGLE_HASH_BYTES }
        val duplicateGroups = files
            .filter { it.length() > 0L && it.length() <= MAX_SINGLE_HASH_BYTES }
            .groupBy { it.length() }
            .values
            .filter { it.size > 1 }

        duplicateGroups.forEach { sameSizeFiles ->
            val hashes = mutableMapOf<String, MutableList<DocumentFile>>()
            sameSizeFiles.forEach fileLoop@ { file ->
                if (hashedBytes + file.length() > MAX_TOTAL_HASH_BYTES) {
                    hashingLimited = true
                    return@fileLoop
                }
                val digest = sha256(context, file.uri) ?: return@fileLoop
                hashedBytes += file.length()
                hashes.getOrPut(digest) { mutableListOf() }.add(file)
            }
            hashes.values.filter { it.size > 1 }.forEach { duplicates ->
                duplicates.forEach { file ->
                    reasons.getOrPut(file.uri.toString()) { mutableSetOf() }.add("Duplicate content")
                }
            }
        }

        val stat = StatFs(Environment.getDataDirectory().absolutePath)
        val candidates = files.mapNotNull { file ->
            val fileReasons = reasons[file.uri.toString()] ?: return@mapNotNull null
            StorageFileCandidate(
                uri = file.uri.toString(),
                displayName = file.name ?: "Unnamed file",
                sizeBytes = file.length().coerceAtLeast(0L),
                mimeType = file.type,
                reasons = fileReasons
            )
        }.sortedByDescending { it.sizeBytes }

        return StorageScanResult(
            selectedFolderName = root.name ?: "Selected folder",
            scannedFileCount = files.size,
            selectedFolderBytes = totalBytes,
            deviceTotalBytes = stat.blockSizeLong * stat.blockCountLong,
            deviceAvailableBytes = stat.blockSizeLong * stat.availableBlocksLong,
            candidates = candidates,
            hashingWasLimited = hashingLimited
        )
    }

    private fun collectFiles(directory: DocumentFile, depth: Int, output: MutableList<DocumentFile>) {
        if (depth > MAX_DIRECTORY_DEPTH || output.size >= MAX_SCANNED_FILES) return
        for (child in directory.listFiles()) {
            if (output.size >= MAX_SCANNED_FILES) return
            when {
                child.isFile -> output.add(child)
                child.isDirectory -> collectFiles(child, depth + 1, output)
            }
        }
    }

    private fun sha256(context: Context, uri: Uri): String? {
        val digest = MessageDigest.getInstance("SHA-256")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8_192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_SINGLE_HASH_BYTES) return null
                    digest.update(buffer, 0, count)
                }
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    const val MAX_SCANNED_FILES = 1_000
    const val MAX_DIRECTORY_DEPTH = 6
    const val LARGE_FILE_BYTES = 100L * 1024L * 1024L
    const val MAX_SINGLE_HASH_BYTES = 128L * 1024L * 1024L
    const val MAX_TOTAL_HASH_BYTES = 512L * 1024L * 1024L
}
