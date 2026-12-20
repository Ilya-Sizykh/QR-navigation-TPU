package com.example.qrnavigationapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Ссылка на PDF, загруженный в хранилище GigaChat (Files API). */
data class GigaFileRef(val id: String, val version: String)

/** Хранит историю диалогов с ИИ-помощником: отдельный чат на каждую лабораторную работу. */
class ChatStore(context: Context) {

    private val dir = File(context.applicationContext.filesDir, "chats").apply { mkdirs() }
    private val gigaFilesFile = File(dir, "giga_files.json")

    private fun file(labId: String): File = File(dir, "$labId.json")

    /**
     * Идентификатор PDF методички, уже загруженного в GigaChat
     * (null — ещё не загружался или версия файла изменилась).
     */
    fun gigaFile(labId: String): GigaFileRef? = runCatching {
        if (!gigaFilesFile.exists()) return null
        val obj = JSONObject(gigaFilesFile.readText()).optJSONObject(labId) ?: return null
        GigaFileRef(
            id = obj.getString("id"),
            version = obj.optString("version", "")
        )
    }.getOrNull()

    fun setGigaFile(labId: String, ref: GigaFileRef) {
        runCatching {
            val root = if (gigaFilesFile.exists()) {
                JSONObject(gigaFilesFile.readText())
            } else JSONObject()
            root.put(
                labId,
                JSONObject()
                    .put("id", ref.id)
                    .put("version", ref.version)
            )
            gigaFilesFile.writeText(root.toString())
        }
    }

    fun load(labId: String): List<ChatMessage> = runCatching {
        val f = file(labId)
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ChatMessage(
                role = o.getString("role"),
                text = o.getString("text"),
                ts = o.optLong("ts", 0L)
            )
        }
    }.getOrDefault(emptyList())

    fun append(labId: String, message: ChatMessage) {
        runCatching {
            val f = file(labId)
            val arr = if (f.exists()) JSONArray(f.readText()) else JSONArray()
            arr.put(
                JSONObject()
                    .put("role", message.role)
                    .put("text", message.text)
                    .put("ts", message.ts)
            )
            f.writeText(arr.toString())
        }
    }

    fun clear(labId: String) {
        runCatching { file(labId).delete() }
    }
}
