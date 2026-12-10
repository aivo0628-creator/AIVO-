package com.aivo.app.knowledge

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.knowledge.KnowledgeApproval
import com.aivo.shared.knowledge.KnowledgeNote
import com.aivo.shared.knowledge.KnowledgeSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class AndroidEncryptedKnowledgeLibraryStoreTest {
    @Test
    fun encryptsNotesAndKeepsApprovalAndAccountBoundaries() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("aivo_encrypted_secrets", Context.MODE_PRIVATE)
        val account = "knowledge-test-" + System.currentTimeMillis()
        val store = AndroidEncryptedKnowledgeLibraryStore(context, AndroidKeystoreStorage(context))
        val now = System.currentTimeMillis()
        val note = KnowledgeNote(
            id = "note-1",
            accountId = account,
            title = "Private project plan",
            content = "Confidential AIVO roadmap details",
            category = "Projects",
            tags = setOf("private", "roadmap"),
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        store.upsert(account, note)
        assertEquals(note, store.find(account, "note-1"))
        assertTrue(store.search(account, KnowledgeSearchQuery("roadmap")).size == 1)
        assertTrue(store.exportApproved(account).isEmpty())
        assertTrue(store.list("different-account").isEmpty())
        assertNull(store.find("different-account", "note-1"))

        val approved = store.approve(account, "note-1", now + 1)!!
        assertEquals(KnowledgeApproval.APPROVED, approved.approval)
        assertEquals(1, store.exportApproved(account).size)

        val alias = "knowledge-index-" + MessageDigest.getInstance("SHA-256")
            .digest(account.toByteArray())
            .take(16)
            .joinToString("") { "%02x".format(it) }
        val encrypted = prefs.getString(alias, "") ?: ""
        assertTrue(encrypted.isNotEmpty())
        assertFalse(encrypted.contains("Private project plan"))
        assertFalse(encrypted.contains("Confidential AIVO roadmap"))

        val edited = approved.copy(
            content = "Changed confidential plan",
            updatedAtEpochMillis = now + 2
        )
        store.upsert(account, edited)
        assertEquals(KnowledgeApproval.PENDING, store.find(account, "note-1")!!.approval)
        assertTrue(store.exportApproved(account).isEmpty())

        store.delete(account, "note-1")
        assertNull(store.find(account, "note-1"))
    }

    @Test
    fun rejectsCrossAccountWritesAndBounds() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AndroidEncryptedKnowledgeLibraryStore(context)
        val note = KnowledgeNote(
            id = "note-cross",
            accountId = "account-A",
            title = "title",
            content = "body",
            category = "General",
            createdAtEpochMillis = 1,
            updatedAtEpochMillis = 1
        )
        assertTrue(runCatching { store.upsert("account-B", note) }.isFailure)
        assertTrue(runCatching { store.list("account-A", 101) }.isFailure)
    }
}
