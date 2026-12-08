package com.aivo.app.notifications

import android.app.PendingIntent
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class AivoNotificationEntry(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postedAtEpochMillis: Long,
    val contentIntent: PendingIntent?,
    val isRead: Boolean = false
)

object AivoNotificationRepository {
    private val mainHandler = Handler(Looper.getMainLooper())

    var listenerConnected by mutableStateOf(false)
        private set

    var entries by mutableStateOf<List<AivoNotificationEntry>>(emptyList())
        private set

    fun updateListenerConnection(connected: Boolean) = onMain {
        listenerConnected = connected
        if (!connected) entries = emptyList()
    }

    fun upsert(entry: AivoNotificationEntry) = onMain {
        entries = (entries.filterNot { it.key == entry.key } + entry).takeLast(30)
    }

    fun remove(key: String) = onMain {
        entries = entries.filterNot { it.key == key }
    }

    fun markRead(key: String) = onMain {
        entries = entries.map { entry -> if (entry.key == key) entry.copy(isRead = true) else entry }
    }

    fun clearAll() = onMain {
        entries = emptyList()
    }

    private fun onMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) action()
        else mainHandler.post { action() }
    }
}
