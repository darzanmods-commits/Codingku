package com.codingku.editor.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** A single chat message exchanged with the assistant. */
data class ChatMessage(val role: String, val content: String)

/**
 * Minimal OpenAI-compatible chat client used by the AI Coding Assistant.
 * Streams tokens (SSE) when the server supports it and falls back to a single JSON response.
 */
class AiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun chat(
        apiKey: String,
        baseUrl: String,
        model: String,
        messages: List<ChatMessage>,
        systemPrompt: String = DEFAULT_SYSTEM,
        onToken: (String) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fullMessages = buildList {
                add(ChatMessage("system", systemPrompt))
                addAll(messages)
            }
            val bodyJson = JSONObject().apply {
                put("model", model)
                put("stream", true)
                put("temperature", 0.3)
                put(
                    "messages",
                    JSONArray(
                        fullMessages.map { m ->
                            JSONObject().put("role", m.role).put("content", m.content)
                        }
                    )
                )
            }

            val normalizedBaseUrl = baseUrl.trim().trimEnd('/')
            require(normalizedBaseUrl.startsWith("https://") || normalizedBaseUrl.startsWith("http://")) {
                "Base URL must start with https:// or http://"
            }
            val url = "$normalizedBaseUrl/chat/completions"
            val mediaType = "application/json".toMediaType()
            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(mediaType))
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                val err = response.body?.string() ?: response.message
                return@withContext Result.failure(Exception("HTTP ${response.code}: $err"))
            }

            val body = response.body ?: return@withContext Result.failure(Exception("Empty response"))
            val full = StringBuilder()
            body.source().use { source ->
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (line.startsWith("data:")) {
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        appendDelta(full, data, onToken)
                    } else if (line.trim().startsWith("{")) {
                        // non-streaming fallback
                        appendMessageContent(full, line.trim(), onToken)
                    }
                }
            }
            Result.success(full.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun appendDelta(full: StringBuilder, data: String, onToken: (String) -> Unit) {
        try {
            val json = JSONObject(data)
            val arr = json.optJSONArray("choices") ?: return
            if (arr.length() == 0) return
            val delta = arr.getJSONObject(0).optJSONObject("delta")?.optString("content") ?: ""
            if (delta.isNotEmpty()) {
                full.append(delta)
                onToken(delta)
            }
        } catch (_: Exception) { /* ignore malformed chunk */ }
    }

    private fun appendMessageContent(full: StringBuilder, data: String, onToken: (String) -> Unit) {
        try {
            val json = JSONObject(data)
            val arr = json.optJSONArray("choices") ?: JSONArray()
            if (arr.length() == 0) return
            val content = arr.getJSONObject(0).optJSONObject("message")?.optString("content") ?: ""
            if (content.isNotEmpty()) {
                full.append(content)
                onToken(content)
            }
        } catch (_: Exception) { /* ignore */ }
    }

    companion object {
        const val DEFAULT_SYSTEM = "You are Codingku AI, a helpful coding assistant embedded inside the Codingku " +
            "Android code editor. Help the user write, explain, debug, refactor and improve code. " +
            "When asked to edit the active file, return the complete replacement file in exactly one fenced code block, preserving unrelated code. " +
            "Explain that the Apply button replaces the open file. For examples or partial snippets, label them clearly and do not present them as a complete-file replacement. " +
            "When you include code, always wrap it in a fenced code block with the correct language tag. Be concise and practical."
    }
}
