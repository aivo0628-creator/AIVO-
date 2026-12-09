package com.aivo.app.video

import androidx.test.platform.app.InstrumentationRegistry
import com.aivo.shared.video.VideoProject
import com.aivo.shared.video.VideoTimelineClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.util.UUID

class AivoVideoProjectStoreTest {
    @Test
    fun savesAndRestoresEncryptedProjectMetadata() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AivoVideoProjectStore(context)
        val title = "private-video-project-${UUID.randomUUID()}"
        val project = VideoProject(
            projectId = UUID.randomUUID().toString(),
            title = title,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 2_000L,
            clips = listOf(
                VideoTimelineClip(
                    UUID.randomUUID().toString(),
                    "content://media/external/video/1",
                    0L,
                    15_000L,
                    0L
                )
            )
        )
        store.save(listOf(project))
        assertEquals(listOf(project), store.load())
        val preferences = context.getSharedPreferences("aivo_encrypted_secrets", android.content.Context.MODE_PRIVATE)
        assertFalse(preferences.all.values.joinToString("|").contains(title))
        store.save(emptyList())
    }
}
