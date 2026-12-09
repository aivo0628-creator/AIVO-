package com.aivo.shared.chat

/** Provider-neutral bounded translation boundary; no network/provider implementation is included. */
data class TranslationRequest(
    val text: String,
    val sourceLocale: AivoLocale?,
    val targetLocale: AivoLocale
) {
    init {
        require(text.isNotBlank()) { "Text to translate must not be blank." }
        require(text.length <= MAX_INPUT_CHARACTERS) { "Text exceeds the translation input limit." }
        require(sourceLocale == null || sourceLocale != targetLocale) {
            "Source and target languages must differ when the source is specified."
        }
    }

    companion object {
        const val MAX_INPUT_CHARACTERS = 12_000
        const val MAX_OUTPUT_CHARACTERS = 20_000
    }
}

/** Retains the exact source alongside a translated draft for user verification. */
data class TranslationResult(
    val originalText: String,
    val translatedText: String,
    val sourceLocale: AivoLocale?,
    val targetLocale: AivoLocale
) {
    init {
        require(originalText.isNotBlank()) { "Original text must not be blank." }
        require(originalText.length <= TranslationRequest.MAX_INPUT_CHARACTERS) {
            "Original text exceeds the translation input limit."
        }
        require(translatedText.isNotBlank()) { "Translated text must not be blank." }
        require(translatedText.length <= TranslationRequest.MAX_OUTPUT_CHARACTERS) {
            "Translated text exceeds the translation output limit."
        }
        require(sourceLocale == null || sourceLocale != targetLocale) {
            "Source and target languages must differ when the source is specified."
        }
    }
}

/** Implementations must retain the original text and perform no external side effects. */
fun interface AivoTranslationGateway {
    suspend fun translate(request: TranslationRequest): TranslationResult
}
