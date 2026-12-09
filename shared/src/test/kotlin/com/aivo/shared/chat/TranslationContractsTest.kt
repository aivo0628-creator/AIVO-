package com.aivo.shared.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TranslationContractsTest {
    @Test fun requestKeepsExplicitSourceAndTargetLanguages() {
        val request = TranslationRequest("Good morning", AivoLocale.ENGLISH, AivoLocale.URDU)
        assertEquals(AivoLocale.ENGLISH, request.sourceLocale)
        assertEquals(AivoLocale.URDU, request.targetLocale)
    }

    @Test fun requestAllowsUnknownSourceForAutomaticDetection() {
        val request = TranslationRequest("صبح بخیر", null, AivoLocale.ENGLISH)
        assertEquals(null, request.sourceLocale)
    }

    @Test fun requestRejectsBlankOrOversizedText() {
        assertThrows(IllegalArgumentException::class.java) {
            TranslationRequest("  ", AivoLocale.ENGLISH, AivoLocale.URDU)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TranslationRequest("x".repeat(TranslationRequest.MAX_INPUT_CHARACTERS + 1),
                AivoLocale.ENGLISH, AivoLocale.URDU)
        }
    }

    @Test fun requestRejectsSameKnownSourceAndTarget() {
        assertThrows(IllegalArgumentException::class.java) {
            TranslationRequest("hello", AivoLocale.ENGLISH, AivoLocale.ENGLISH)
        }
    }

    @Test fun resultRetainsOriginalAlongsideBoundedTranslation() {
        val original = "Hello"
        val result = TranslationResult(original, "السلام علیکم", AivoLocale.ENGLISH, AivoLocale.URDU)
        assertEquals(original, result.originalText)
        assertEquals("السلام علیکم", result.translatedText)
    }

    @Test fun resultRejectsBlankOrOversizedTranslation() {
        assertThrows(IllegalArgumentException::class.java) {
            TranslationResult("hello", " ", AivoLocale.ENGLISH, AivoLocale.URDU)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TranslationResult("hello", "x".repeat(TranslationRequest.MAX_OUTPUT_CHARACTERS + 1),
                AivoLocale.ENGLISH, AivoLocale.URDU)
        }
    }
}
