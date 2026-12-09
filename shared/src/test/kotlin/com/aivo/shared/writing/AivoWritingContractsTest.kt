package com.aivo.shared.writing

import com.aivo.shared.chat.AivoLocale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoWritingContractsTest {
    @Test
    fun buildsLocalizedProfessionalEmailPromptWithReviewRequirement() {
        val prompt = AivoWritingPromptBuilder.build(
            WritingRequest(
                task = WritingTask.EMAIL,
                instruction = "Write a meeting follow-up",
                locale = AivoLocale.ENGLISH,
                style = WritingStyle.PROFESSIONAL
            )
        )

        assertTrue(prompt.contains("Task: email."))
        assertTrue(prompt.contains("Output language: en."))
        assertTrue(prompt.contains("Writing style: professional."))
        assertTrue(prompt.contains("review and approve"))
        assertTrue(prompt.contains("Do not send, publish"))
    }

    @Test
    fun rewriteAndSummaryPromptsRequireMeaningAndFactPreservation() {
        val rewrite = AivoWritingPromptBuilder.build(
            WritingRequest(
                task = WritingTask.REWRITE,
                instruction = "Make this clearer",
                locale = AivoLocale.URDU,
                sourceText = "اصل متن"
            )
        )
        val summary = AivoWritingPromptBuilder.build(
            WritingRequest(
                task = WritingTask.SUMMARIZE,
                instruction = "Summarize this",
                locale = AivoLocale.HINDI,
                sourceText = "मूल पाठ"
            )
        )

        assertTrue(rewrite.contains("Preserve the original meaning"))
        assertTrue(summary.contains("Summarize only information present"))
    }

    @Test
    fun requestRejectsMissingSourceForSourceBasedTasks() {
        val error = runCatching {
            WritingRequest(
                task = WritingTask.PROOFREAD,
                instruction = "Fix grammar",
                locale = AivoLocale.ENGLISH
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun requestRejectsOversizedInputAndOutput() {
        val largeInstruction = "x".repeat(WritingRequest.MAX_INSTRUCTION_CHARACTERS + 1)
        val instructionError = runCatching {
            WritingRequest(WritingTask.EMAIL, largeInstruction, AivoLocale.ENGLISH)
        }.exceptionOrNull()
        val outputError = runCatching {
            WritingRequest(
                WritingTask.EMAIL,
                "Write an email",
                AivoLocale.ENGLISH,
                maxOutputCharacters = WritingRequest.MAX_OUTPUT_CHARACTERS + 1
            )
        }.exceptionOrNull()

        assertTrue(instructionError is IllegalArgumentException)
        assertTrue(outputError is IllegalArgumentException)
    }

    @Test
    fun generatedDraftCannotDisableUserReview() {
        val error = runCatching {
            WritingDraft(
                task = WritingTask.MESSAGE,
                locale = AivoLocale.ENGLISH,
                originalText = null,
                draftText = "Hello",
                requiresUserReview = false
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }
}
