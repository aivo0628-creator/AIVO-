package com.aivo.app.photo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoImageIntakePolicyTest {
    @Test
    fun acceptsSupportedImageWithinBound() {
        assertTrue(AivoImageIntakePolicy.isAllowed("image/jpeg", 1024L))
        assertTrue(AivoImageIntakePolicy.isAllowed("image/png", AivoImageIntakePolicy.MAX_IMAGE_BYTES))
        assertTrue(AivoImageIntakePolicy.isAllowed(" IMAGE/WEBP ", 2048L))
    }

    @Test
    fun previewDownsamplingKeepsSmallImagesAndBoundsLargeImages() {
        assertTrue(calculateSampleSize(800, 600) == 1)
        assertTrue(calculateSampleSize(4000, 3000) == 4)
        assertTrue(4000 / calculateSampleSize(4000, 3000) <= 1280)
        assertTrue(3000 / calculateSampleSize(4000, 3000) <= 1280)
    }

    @Test
    fun cameraBindingRequiresCurrentUserEnabledStateAndForegroundLifecycle() {
        assertTrue(shouldBindCamera(cameraActive = true, lifecycleStarted = true))
        assertFalse(shouldBindCamera(cameraActive = false, lifecycleStarted = true))
        assertFalse(shouldBindCamera(cameraActive = true, lifecycleStarted = false))
        assertFalse(shouldBindCamera(cameraActive = false, lifecycleStarted = false))
    }

    @Test
    fun rejectsNonImageUnknownEmptyAndOversizedContent() {
        assertFalse(AivoImageIntakePolicy.isAllowed("application/pdf", 1024L))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/svg+xml", 1024L))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/gif", 1024L))
        assertFalse(AivoImageIntakePolicy.isAllowed(null, 1024L))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/jpeg", null))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/jpeg", 0L))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/jpeg", AivoImageIntakePolicy.MAX_IMAGE_BYTES + 1L))
    }
}
