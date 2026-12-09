package com.aivo.app.documents

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.documents.DocumentFormat
import com.aivo.shared.documents.DocumentMetadata
import com.aivo.shared.documents.DocumentSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class AndroidEncryptedDocumentLibraryStoreTest {
    @Test
    fun encryptsMetadataAndEnforcesAccountScope() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("aivo_encrypted_secrets", Context.MODE_PRIVATE)
        val accountId = "document-test-" + System.currentTimeMillis()
        val store = AndroidEncryptedDocumentLibraryStore(context, AndroidKeystoreStorage(context))
        val document = DocumentMetadata(
            id = "doc-1",
            accountId = accountId,
            displayName = "Private medical report.pdf",
            mimeType = "application/pdf",
            format = DocumentFormat.PDF,
            sizeBytes = 4096,
            importedAtEpochMillis = 100,
            contentUri = "content://com.android.providers.downloads.documents/document/42"
        )

        store.upsert(accountId, document)
        assertEquals(document, store.find(accountId, "doc-1"))
        assertEquals(1, store.search(accountId, DocumentSearchQuery("medical")).size)
        assertTrue(store.list("another-account").isEmpty())
        assertNull(store.find("another-account", "doc-1"))

        val alias = "document-index-" + MessageDigest.getInstance("SHA-256")
            .digest(accountId.toByteArray())
            .take(16)
            .joinToString("") { "%02x".format(it) }
        val ciphertext = preferences.getString(alias, "") ?: ""
        assertTrue(ciphertext.isNotEmpty())
        assertTrue(!ciphertext.contains("Private medical report"))
        assertTrue(!ciphertext.contains("content://"))
        assertTrue(!ciphertext.contains("medical"))

        store.delete(accountId, "doc-1")
        assertNull(store.find(accountId, "doc-1"))
    }

    @Test
    fun rejectsCrossAccountWritesAndOversizedLibraryQueries() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AndroidEncryptedDocumentLibraryStore(context)
        val document = DocumentMetadata(
            id = "doc-cross-account",
            accountId = "account-A",
            displayName = "file.txt",
            mimeType = "text/plain",
            format = DocumentFormat.TXT,
            sizeBytes = 10,
            importedAtEpochMillis = 1
        )
        assertTrue(runCatching { store.upsert("account-B", document) }.isFailure)
        assertTrue(runCatching { store.list("account-A", 201) }.isFailure)
    }
}
