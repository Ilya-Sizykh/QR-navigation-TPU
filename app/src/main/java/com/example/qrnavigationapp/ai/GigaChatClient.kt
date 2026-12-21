package com.example.qrnavigationapp.ai

import android.util.Log
import com.example.qrnavigationapp.data.ChatMessage
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

class GigaChatHttpException(val code: Int, message: String) : IOException(message)

class GigaChatClient(private val authKey: String = Secrets.GIGACHAT_AUTH_KEY) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var token: String? = null

    @Volatile
    private var tokenExpiresAtMs: Long = 0L

    fun complete(
        systemPrompt: String,
        history: List<ChatMessage>,
        attachmentId: String? = null
    ): String {
        if (authKey.isBlank()) {
            throw IOException("Не задан ключ GigaChat: впишите его в файл ai/Secrets.kt")
        }
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(HISTORY_LIMIT).forEach { m ->
            messages.put(JSONObject().put("role", m.role).put("content", m.text))
        }
        if (attachmentId != null && messages.length() > 0) {
            val target = (0 until messages.length())
                .map { messages.getJSONObject(it) }
                .lastOrNull { it.optString("role") == "user" }
                ?: messages.getJSONObject(messages.length() - 1)
            target.put("attachments", JSONArray().put(attachmentId))
        }
        var lastError: Exception? = null
        for (model in MODELS) {
            val payloadJson = JSONObject()
                .put("model", model)
                .put("messages", messages)
                .put("stream", false)
            if (attachmentId != null) {
                payloadJson.put("function_call", "auto")
            }
            val payload = payloadJson.toString().toRequestBody(JSON_MEDIA)
            Log.i("GigaChat", "→ model=$model, вложение=${attachmentId ?: "нет"}, " +
                "function_call=${attachmentId != null}, сообщений=${messages.length()}")

            var retriedUnauthorized = false
            while (true) {
                try {
                    return chatOnce(ensureToken(), payload)
                } catch (e: Unauthorized) {
                    invalidateToken()
                    if (retriedUnauthorized) {
                        lastError = e
                        break
                    }
                    retriedUnauthorized = true
                } catch (e: GigaChatHttpException) {
                    if (e.code == 404) {
                        lastError = e
                        break
                    }
                    throw e
                }
            }
        }
        throw lastError ?: IOException("Неизвестная ошибка GigaChat")
    }

    @Synchronized
    private fun ensureToken(): String {
        val current = token
        if (current != null && System.currentTimeMillis() < tokenExpiresAtMs - 60_000L) {
            return current
        }
        val body = "scope=GIGACHAT_API_PERS".toRequestBody(FORM_MEDIA)
        val request = Request.Builder()
            .url(OAUTH_URL)
            .header("Authorization", "Basic $authKey")
            .header("RqUID", UUID.randomUUID().toString())
            .post(body)
            .build()

        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException(
                    "Не удалось получить токен GigaChat (код ${resp.code}): ${text.take(200)}"
                )
            }
            val json = JSONObject(text)
            val access = json.getString("access_token")
            val exp = json.optLong("expires_at", 0L)
            tokenExpiresAtMs = when {
                exp <= 0L -> System.currentTimeMillis() + 30 * 60_000L
                exp > 10_000_000_000L -> exp
                else -> exp * 1000L
            }
            token = access
            return access
        }
    }

    private fun chatOnce(accessToken: String, payload: RequestBody): String {
        val request = Request.Builder()
            .url(CHAT_URL)
            .header("Authorization", "Bearer $accessToken")
            .post(payload)
            .build()

        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (resp.code == 401) throw Unauthorized()
            if (!resp.isSuccessful) {
                throw GigaChatHttpException(
                    resp.code,
                    "Ошибка GigaChat (код ${resp.code}): ${text.take(200)}"
                )
            }
            Log.d("GigaChat", "← ${text.take(600)}")
            return JSONObject(text)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
        }
    }

    fun uploadPdf(bytes: ByteArray, fileName: String): String {
        if (authKey.isBlank()) {
            throw IOException("Не задан ключ GigaChat: впишите его в файл ai/Secrets.kt")
        }
        ensureToken()
        var result = doUpload(bytes, fileName)
        if (result.first == 401) {
            invalidateToken()
            ensureToken()
            result = doUpload(bytes, fileName)
        }
        val code = result.first
        val body = result.second
        if (code !in 200..299) {
            throw GigaChatHttpException(
                code,
                "Не удалось загрузить PDF в GigaChat (код $code): ${body.take(200)}"
            )
        }
        return JSONObject(body).getString("id")
    }

    private fun doUpload(bytes: ByteArray, fileName: String): Pair<Int, String> {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("purpose", "general")
            .addFormDataPart(
                "file", fileName,
                bytes.toRequestBody(PDF_MEDIA)
            )
            .build()
        val request = Request.Builder()
            .url(FILES_URL)
            .header("Authorization", "Bearer ${currentToken()}")
            .post(body)
            .build()
        http.newCall(request).execute().use { resp ->
            return resp.code to (resp.body?.string().orEmpty())
        }
    }

    private fun currentToken(): String = token ?: ensureToken()

    @Synchronized
    private fun invalidateToken() {
        token = null
        tokenExpiresAtMs = 0L
    }

    private class Unauthorized : Exception(
        "Токен GigaChat истёк — попробуйте отправить сообщение ещё раз"
    )

    companion object {
        private const val OAUTH_URL = "https://ngw.devices.sberbank.ru:9443/api/v2/oauth"
        private const val CHAT_URL = "https://api.giga.chat/v1/chat/completions"
        private const val FILES_URL = "https://api.giga.chat/v1/files"

        private val MODELS = listOf(
            "GigaChat-3-Ultra",
            "GigaChat-2",
            "GigaChat"
        )
        private const val HISTORY_LIMIT = 12
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val FORM_MEDIA = "application/x-www-form-urlencoded".toMediaType()
        private val PDF_MEDIA = "application/pdf".toMediaType()
    }
}
