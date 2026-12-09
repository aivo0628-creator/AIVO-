package com.aivo.shared.chat

/**
 * Deterministic, offline script-based language detection for the three AIVO UI languages.
 *
 * This is intentionally a lightweight hint, not a translation engine or a substitute for
 * provider-backed language identification. Mixed/short/unsupported text returns no locale.
 */
data class LanguageDetectionResult(
    val locale: AivoLocale?,
    val confidence: Double,
    val sampleLetterCount: Int
) {
    init {
        require(confidence in 0.0..1.0)
        require(sampleLetterCount >= 0)
        require(locale != null || confidence == 0.0)
    }
}

object AivoLanguageDetector {
    private const val MIN_LETTERS = 2
    private const val MIN_DOMINANCE = 0.60

    fun detect(text: String): LanguageDetectionResult {
        var urdu = 0
        var hindi = 0
        var latin = 0
        text.codePoints().forEach { codePoint ->
            if (!Character.isLetter(codePoint)) return@forEach
            when (Character.UnicodeBlock.of(codePoint)) {
                Character.UnicodeBlock.ARABIC,
                Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_A,
                Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_B -> urdu++
                Character.UnicodeBlock.DEVANAGARI -> hindi++
                Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.LATIN_1_SUPPLEMENT,
                Character.UnicodeBlock.LATIN_EXTENDED_A,
                Character.UnicodeBlock.LATIN_EXTENDED_B -> latin++
            }
        }

        val counts = listOf(
            AivoLocale.URDU to urdu,
            AivoLocale.HINDI to hindi,
            AivoLocale.ENGLISH to latin
        )
        val total = urdu + hindi + latin
        if (total < MIN_LETTERS) return LanguageDetectionResult(null, 0.0, total)

        val winner = counts.maxBy { it.second }
        val confidence = winner.second.toDouble() / total
        if (confidence < MIN_DOMINANCE || winner.second == 0) {
            return LanguageDetectionResult(null, 0.0, total)
        }
        return LanguageDetectionResult(winner.first, confidence, total)
    }
}
