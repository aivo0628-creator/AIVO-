package com.aivo.app.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AivoTextScaleTest {
    @Test
    fun acceptsOnlySupportedTextScaleOptions() {
        assertEquals(100, AivoTextScale.normalize(100))
        assertEquals(115, AivoTextScale.normalize(115))
        assertEquals(130, AivoTextScale.normalize(130))
        assertEquals(100, AivoTextScale.normalize(101))
        assertEquals(100, AivoTextScale.normalize(Int.MAX_VALUE))
    }

    @Test
    fun multiplierPreservesSupportedPercentages() {
        assertEquals(1.0f, AivoTextScale.factor(100))
        assertEquals(1.15f, AivoTextScale.factor(115))
        assertEquals(1.3f, AivoTextScale.factor(130))
        assertEquals(1.0f, AivoTextScale.factor(-1))
    }
}
