package com.aivo.shared.video

enum class VideoProcessingStatus {
    IMPORTED,
    QUEUED,
    PROCESSING,
    READY,
    FAILED,
    NOT_SUPPORTED
}

enum class VideoExportStatus {
    NOT_STARTED,
    QUEUED,
    EXPORTING,
    COMPLETED,
    FAILED
}

data class VideoTimelineClip(
    val clipId: String,
    val sourceUri: String,
    val sourceStartMillis: Long,
    val sourceEndMillis: Long,
    val timelineStartMillis: Long
) {
    init {
        require(clipId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Clip ID is invalid." }
        require(sourceUri.startsWith("content://") && sourceUri.length <= 2_048) {
            "Video source must be a bounded content URI."
        }
        require(sourceStartMillis >= 0 && sourceEndMillis > sourceStartMillis) {
            "Video clip source range is invalid."
        }
        require(timelineStartMillis >= 0) { "Timeline start cannot be negative." }
    }

    val durationMillis: Long get() = sourceEndMillis - sourceStartMillis
}

data class VideoProject(
    val projectId: String,
    val title: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val clips: List<VideoTimelineClip>,
    val processingStatus: VideoProcessingStatus = VideoProcessingStatus.IMPORTED,
    val exportStatus: VideoExportStatus = VideoExportStatus.NOT_STARTED
) {
    init {
        require(projectId.matches(Regex("[a-fA-F0-9-]{16,64}"))) { "Video project ID is invalid." }
        require(title.isNotBlank() && title.length <= MAX_TITLE_LENGTH) { "Video project title must contain 1–120 characters." }
        require(createdAtEpochMillis > 0 && updatedAtEpochMillis >= createdAtEpochMillis) {
            "Video project timestamps are invalid."
        }
        require(clips.isNotEmpty() && clips.size <= MAX_CLIPS) { "Video projects must contain 1–100 clips." }
        require(clips.map { it.clipId }.distinct().size == clips.size) { "Video clip IDs must be unique." }
    }

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_CLIPS = 100
    }
}
