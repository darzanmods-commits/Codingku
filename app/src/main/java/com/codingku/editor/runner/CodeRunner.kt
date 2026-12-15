package com.codingku.editor.runner

import android.os.Build
import com.codingku.editor.data.model.OpenFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Result of running a file. */
sealed interface RunResult
data class WebResult(val html: String) : RunResult
data class TextResult(val text: String, val success: Boolean) : RunResult

/**
 * Runs code in two ways:
 *  - Web languages (HTML/CSS/JS) are rendered locally inside a WebView (offline, no server needed).
 *  - Other languages are sent to a configurable Piston-compatible remote executor.
 */
class CodeRunner {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun prepareWeb(file: OpenFile): WebResult = when (file.language.id) {
        "html" -> WebResult(file.content)
        "css" -> WebResult(
            "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><style>${file.content}</style></head>" +
                "<body style=\"font-family:sans-serif;padding:16px\">" +
                "<h3>CSS preview</h3><p>This paragraph shows your stylesheet applied.</p>" +
                "<button>Button</button></body></html>"
        )
        "javascript" -> WebResult(buildJsHtml(file.content))
        else -> WebResult("<!DOCTYPE html><html><body><pre>${escapeHtml(file.content)}</pre></body></html>")
    }

    suspend fun runRemote(file: OpenFile, endpoint: String): TextResult = withContext(Dispatchers.IO) {
        if (endpoint.isBlank()) {
            return@withContext TextResult(
                "Remote execution is not configured.\n\n" +
                    "Open Settings ▸ Run Endpoint and point it at a Piston-compatible API " +
                    "(e.g. your own Piston server). Then ${file.language.name} can be executed remotely.\n\n" +
                    "Web languages (HTML / CSS / JavaScript) run locally in the app without any server.",
                false
            )
        }
        try {
            val bodyJson = JSONObject().apply {
                put("language", file.language.pistonLanguage ?: file.language.id)
                put("version", "*")
                put("stdin", "")
                put(
                    "files",
                    JSONArray().put(JSONObject().put("name", file.name).put("content", file.content))
                )
            }
            val base = endpoint.trimEnd('/')
            val request = Request.Builder()
                .url("$base/execute")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()
            val response = client.newCall(request).execute()
            val raw = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                return@withContext TextResult("HTTP ${response.code}:\n$raw", false)
            }
            val json = JSONObject(raw)
            val run = json.optJSONObject("run")
            val output = run?.optString("output")?.takeIf { it.isNotBlank() }
                ?: run?.optString("stderr")?.takeIf { it.isNotBlank() }
                ?: "(no output)"
            val code = run?.optInt("code", 0) ?: 0
            TextResult(output, code == 0)
        } catch (e: Exception) {
            TextResult("Failed to run remotely:\n${e.message}", false)
        }
    }

    private fun buildJsHtml(js: String): String {
        val safe = js.replace("</script>", "<\\/script>")
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="utf-8">
            <style>
              body{font-family:monospace;background:#0e1117;color:#c9d1d9;padding:12px;margin:0}
              pre{white-space:pre-wrap;word-break:break-word}
            </style></head>
            <body><pre id="out"></pre>
            <script>
            (function(){
              var out = document.getElementById('out');
              function p(m){ out.textContent += m + "\n"; }
              console.log = function(){ p(Array.prototype.join.call(arguments,' ')); };
              console.error = console.warn = console.log;
              window.onerror = function(msg){ p('Error: ' + msg); };
              try {
                $safe
              } catch(e){ p('Error: ' + (e && e.message ? e.message : e)); }
            })();
            </script></body></html>
        """.trimIndent()
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
