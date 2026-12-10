package com.aivo.shared.knowledge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeContractsTest {
    private fun note(
        id: String,
        account: String = "account-a",
        title: String = "Project notes",
        content: String = "AIVO private knowledge",
        approved: Boolean = true,
        updated: Long = 20L
    ) = KnowledgeNote(
        id = id,
        accountId = account,
        title = title,
        content = content,
        category = "Projects",
        tags = setOf("aivo", "design"),
        approval = if (approved) KnowledgeApproval.APPROVED else KnowledgeApproval.PENDING,
        createdAtEpochMillis = 10L,
        updatedAtEpochMillis = updated,
        approvedAtEpochMillis = if (approved) minOf(15L, updated) else null
    )

    @Test
    fun noteRequiresValidBoundsAndApprovalTimestamp() {
        assertTrue(runCatching { note("one") }.isSuccess)
        assertFalse(runCatching { note(" ") }.isSuccess)
        assertFalse(runCatching { note("two", title = "") }.isSuccess)
        assertFalse(runCatching {
            KnowledgeNote("x", "a", "title", "body", "category", createdAtEpochMillis = 5, updatedAtEpochMillis = 4)
        }.isSuccess)
        assertFalse(runCatching {
            KnowledgeNote("x", "a", "title", "body", "category", approval = KnowledgeApproval.APPROVED,
                createdAtEpochMillis = 5, updatedAtEpochMillis = 8, approvedAtEpochMillis = null)
        }.isSuccess)
    }

    @Test
    fun searchAndRetrievalRequestsAreBounded() {
        assertTrue(runCatching { KnowledgeSearchQuery("notes") }.isSuccess)
        assertFalse(runCatching { KnowledgeSearchQuery(" ") }.isSuccess)
        assertFalse(runCatching { KnowledgeSearchQuery("notes", limit = 101) }.isSuccess)
        assertFalse(runCatching { KnowledgeRetrievalRequest("a", "query", maxContextChars = 499) }.isSuccess)
    }

    @Test
    fun retrievalExcludesUnapprovedAndOtherAccountNotesAndRanksMatches() {
        val request = KnowledgeRetrievalRequest("account-a", "AIVO design")
        val context = KnowledgeContextBuilder.build(
            request,
            listOf(
                note("old", title = "AIVO", content = "design", updated = 10),
                note("new", title = "AIVO design", content = "approved", updated = 30),
                note("pending", approved = false, title = "AIVO design"),
                note("other", account = "account-b", title = "AIVO design")
            )
        )
        assertEquals(listOf("new", "old"), context.notes.map { it.id })
        assertTrue(context.contextText.contains("AIVO design"))
        assertFalse(context.contextText.contains("pending"))
        assertFalse(context.contextText.contains("account-b"))
    }

    @Test
    fun retrievalHonorsContextSizeAndNoteCount() {
        val request = KnowledgeRetrievalRequest("account-a", "knowledge", maxNotes = 2, maxContextChars = 500)
        val notes = (1..4).map { note("n$it", title = "Knowledge $it", content = "x".repeat(300)) }
        val result = KnowledgeContextBuilder.build(request, notes)
        assertTrue(result.notes.size <= 2)
        assertTrue(result.contextText.length <= 500)
    }

    @Test
    fun contextCannotContainUnapprovedNotes() {
        assertFalse(runCatching {
            KnowledgeContext(listOf(note("pending", approved = false)), "text")
        }.isSuccess)
    }
}
