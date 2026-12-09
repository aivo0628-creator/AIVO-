package com.aivo.app.photo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoImageIntakePolicyTest {
    @Test
    fun acceptsSupportedImageWithinBound() {
        assertTrue(AivoImageIntakePolicy.isAllowed("image/jpeg", 1024L))
        assertTrue(AivoImageIntakePolicy.isAllowed("image/png", AivoImageIntakePolicy.MAX_IMAGE_BYTES))
    }

    @Test
    fun rejectsNonImageUnknownEmptyAndOversizedContent() {
        assertFalse(AivoImageIntakePolicy.isAllowed("application/pdf", 1024L))
        assertFalse(AivoImageIntakePolicy.isAllowed(null, 1024L))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/jpeg", null))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/jpeg", 0L))
        assertFalse(AivoImageIntakePolicy.isAllowed("image/jpeg", AivoImageIntakePolicy.MAX_IMAGE_BYTES + 1L))
    }
}
