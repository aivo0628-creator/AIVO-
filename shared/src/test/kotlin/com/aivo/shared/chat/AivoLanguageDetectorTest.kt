package com.aivo.shared.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoLanguageDetectorTest {
    @Test
    fun detectsUrduArabicScript() {
        val result = AivoLanguageDetector.detect("یہ ایک اردو جملہ ہے")
        assertEquals(AivoLocale.URDU, result.locale)
        assertTrue(result.confidence >= 0.60)
    }

    @Test
    fun detectsHindiDevanagariScript() {
        val result = AivoLanguageDetector.detect("यह हिंदी भाषा है")
        assertEquals(AivoLocale.HINDI, result.locale)
    }

    @Test
    fun detectsEnglishLatinScript() {
        val result = AivoLanguageDetector.detect("This is an English sentence")
        assertEquals(AivoLocale.ENGLISH, result.locale)
    }

    @Test
    fun shortAndMixedScriptsRemainUndetermined() {
        assertNull(AivoLanguageDetector.detect("A").locale)
        assertNull(AivoLanguageDetector.detect("hello नमस्ते").locale)
    }

    @Test
    fun punctuationAndDigitsDoNotAffectDetection() {
        assertEquals(AivoLocale.ENGLISH, AivoLanguageDetector.detect("123 — Hello!").locale)
    }
}
