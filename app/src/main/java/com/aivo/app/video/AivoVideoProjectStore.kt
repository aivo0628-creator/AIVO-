package com.aivo.app.video

import android.content.Context
import com.aivo.app.security.AndroidKeystoreStorage
import com.aivo.shared.storage.SecretAlias
import com.aivo.shared.video.VideoProject
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AivoVideoProjectStore(context: Context) {
    private val storage = AndroidKeystoreStorage(context.applicationContext)
    private val alias = SecretAlias.from("aivo.video.projects.v1")
    private val gson = Gson()
    private val type = object : TypeToken<List<VideoProject>>() {}.type

    @Synchronized
    fun load(): List<VideoProject> {
        val bytes = storage.read(alias) ?: return emptyList()
        return try {
            gson.fromJson<List<VideoProject>>(String(bytes, Charsets.UTF_8), type) ?: emptyList()
        } catch (error: Exception) {
            throw IllegalStateException("Encrypted video projects could not be read.", error)
        } finally {
            bytes.fill(0)
        }
    }

    @Synchronized
    fun save(projects: List<VideoProject>) {
        require(projects.size <= MAX_PROJECTS) { "AIVO supports up to $MAX_PROJECTS video projects." }
        require(projects.map { it.projectId }.distinct().size == projects.size) { "Video project IDs must be unique." }
        val bytes = gson.toJson(projects).toByteArray(Charsets.UTF_8)
        try {
            storage.write(alias, bytes)
        } finally {
            bytes.fill(0)
        }
    }

    companion object {
        const val MAX_PROJECTS = 100
    }
}
