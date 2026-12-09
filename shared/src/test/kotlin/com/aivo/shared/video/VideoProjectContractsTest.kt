package com.aivo.shared.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.UUID

class VideoProjectContractsTest {
    @Test
    fun acceptsProjectWithContentUriTimelineClip() {
        val clip = VideoTimelineClip(UUID.randomUUID().toString(), "content://media/video/1", 0, 5_000, 0)
        val project = VideoProject(
            UUID.randomUUID().toString(),
            "Travel edit",
            1_000,
            2_000,
            listOf(clip)
        )
        assertEquals(5_000, clip.durationMillis)
        assertEquals(VideoProcessingStatus.IMPORTED, project.processingStatus)
        assertEquals(VideoExportStatus.NOT_STARTED, project.exportStatus)
    }

    @Test
    fun rejectsFilePathsAndInvalidClipRanges() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoTimelineClip(UUID.randomUUID().toString(), "/sdcard/video.mp4", 0, 100, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            VideoTimelineClip(UUID.randomUUID().toString(), "content://media/video/1", 10, 10, 0)
        }
    }

    @Test
    fun rejectsEmptyProjectsAndDuplicateClipIds() {
        val projectId = UUID.randomUUID().toString()
        assertThrows(IllegalArgumentException::class.java) {
            VideoProject(projectId, "Empty", 1_000, 1_000, emptyList())
        }
        val clipId = UUID.randomUUID().toString()
        val clip = VideoTimelineClip(clipId, "content://media/video/1", 0, 100, 0)
        assertThrows(IllegalArgumentException::class.java) {
            VideoProject(projectId, "Duplicate", 1_000, 1_000, listOf(clip, clip))
        }
    }
}
