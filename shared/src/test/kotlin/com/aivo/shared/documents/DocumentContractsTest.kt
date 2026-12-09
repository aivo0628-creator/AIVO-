package com.aivo.shared.documents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentContractsTest {
    @Test
    fun detectsSupportedFormatsByMimeTypeAndExtension() {
        assertEquals(DocumentFormat.PDF, DocumentFormat.fromMimeType("application/pdf"))
        assertEquals(DocumentFormat.DOCX, DocumentFormat.fromFileName("report.DOCX"))
        assertEquals(DocumentFormat.TXT, DocumentFormat.fromFileName("notes.txt"))
        assertEquals(DocumentFormat.MARKDOWN, DocumentFormat.fromFileName("readme.md"))
        assertEquals(null, DocumentFormat.fromFileName("payload.exe"))
    }

    @Test
    fun validatesDocumentMetadataBoundsAndSha256() {
        val metadata = DocumentMetadata(
            id = "doc-1",
            accountId = "account-1",
            displayName = "Private report.pdf",
            mimeType = "application/pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 1_024,
            importedAtEpochMillis = 100,
            contentSha256 = "a".repeat(64)
        )
        assertEquals(DocumentProcessingState.IMPORTED, metadata.processingState)
        assertTrue(runCatching {
            metadata.copy(sizeBytes = 100L * 1024 * 1024 + 1)
        }.isFailure)
        assertTrue(runCatching { metadata.copy(contentSha256 = "not-a-hash") }.isFailure)
        assertTrue(runCatching { metadata.copy(contentUri = "https://example.org/private.pdf") }.isFailure)
        assertTrue(runCatching { metadata.copy(contentUri = "content://" + "x".repeat(2_050)) }.isFailure)
    }

    @Test
    fun validatesBoundedSearchAndDocumentScopedCitations() {
        assertTrue(runCatching { DocumentSearchQuery("") }.isFailure)
        assertTrue(runCatching { DocumentSearchQuery("query", 201) }.isFailure)
        assertTrue(runCatching { DocumentCitation("doc-1", page = 0) }.isFailure)
        assertTrue(runCatching {
            DocumentSummary(
                documentId = "doc-1",
                summary = "A concise summary.",
                citations = listOf(DocumentCitation("doc-2")),
                generatedAtEpochMillis = 1
            )
        }.isFailure)
        assertFalse(runCatching {
            DocumentSummary(
                documentId = "doc-1",
                summary = "A concise summary.",
                citations = listOf(DocumentCitation("doc-1", page = 1)),
                generatedAtEpochMillis = 1
            )
        }.isFailure)
    }
}
