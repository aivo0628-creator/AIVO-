package com.aivo.shared.writing

import com.aivo.shared.chat.AivoLocale

enum class WritingTask {
    EMAIL,
    MESSAGE,
    DOCUMENT,
    REWRITE,
    PROOFREAD,
    SUMMARIZE,
    SOCIAL_POST
}

enum class WritingStyle {
    NEUTRAL,
    PROFESSIONAL,
    FRIENDLY,
    FORMAL,
    CONCISE,
    PERSUASIVE,
    CREATIVE
}

/**
 * Validated, provider-neutral input for AIVO writing features.
 *
 * This contract prepares a bounded instruction; it does not pretend to generate content
 * when no model provider is configured. Returned model text must be shown for user review.
 */
data class WritingRequest(
    val task: WritingTask,
    val instruction: String,
    val locale: AivoLocale,
    val style: WritingStyle = WritingStyle.NEUTRAL,
    val sourceText: String? = null,
    val maxOutputCharacters: Int = DEFAULT_MAX_OUTPUT_CHARACTERS
) {
    init {
        require(instruction.isNotBlank()) { "Writing instruction must not be blank." }
        require(instruction.length <= MAX_INSTRUCTION_CHARACTERS) {
            "Writing instruction exceeds the 12,000-character limit."
        }
        require(sourceText == null || sourceText.length <= MAX_SOURCE_CHARACTERS) {
            "Source text exceeds the 50,000-character limit."
        }
        require(maxOutputCharacters in 1..MAX_OUTPUT_CHARACTERS) {
            "Requested output length must be between 1 and 20,000 characters."
        }
        require(task !in setOf(WritingTask.REWRITE, WritingTask.PROOFREAD, WritingTask.SUMMARIZE) ||
            !sourceText.isNullOrBlank()) {
            "This writing task requires source text."
        }
    }

    companion object {
        const val MAX_INSTRUCTION_CHARACTERS = 12_000
        const val MAX_SOURCE_CHARACTERS = 50_000
        const val MAX_OUTPUT_CHARACTERS = 20_000
        const val DEFAULT_MAX_OUTPUT_CHARACTERS = 4_000
    }
}

/** A model result is a draft only; callers must not send or publish it automatically. */
data class WritingDraft(
    val task: WritingTask,
    val locale: AivoLocale,
    val originalText: String?,
    val draftText: String,
    val requiresUserReview: Boolean = true
) {
    init {
        require(draftText.isNotBlank()) { "Draft text must not be blank." }
        require(requiresUserReview) { "Generated writing must always require user review." }
    }
}

object AivoWritingPromptBuilder {
    fun build(request: WritingRequest): String = buildString {
        appendLine("You are AIVO's writing assistant.")
        appendLine("Task: ${request.task.name.lowercase().replace('_', ' ')}.")
        appendLine("Output language: ${request.locale.languageTag}.")
        appendLine("Writing style: ${request.style.name.lowercase()}.")
        appendLine("Maximum output: ${request.maxOutputCharacters} characters.")
        appendLine("Follow the user's instruction while preserving factual accuracy.")
        if (request.task == WritingTask.REWRITE || request.task == WritingTask.PROOFREAD) {
            appendLine("Preserve the original meaning; do not invent facts.")
        }
        if (request.task == WritingTask.SUMMARIZE) {
            appendLine("Summarize only information present in the source; do not add claims.")
        }
        appendLine("Return draft text only. Do not send, publish, or take external actions.")
        appendLine("The user must review and approve the draft before using it.")
        appendLine("User instruction:")
        appendLine(request.instruction.trim())
        request.sourceText?.let {
            appendLine("Source text:")
            appendLine(it)
        }
    }
}
