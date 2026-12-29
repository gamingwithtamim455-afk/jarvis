package com.guddu.assistant.model

import com.guddu.assistant.data.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

data class ChatMsg(val role: String, val content: String)

/**
 * Talks to any of: Gemini, Groq, OpenRouter, or a local OpenAI-compatible server
 * (Ollama / llama.cpp on 127.0.0.1). No third-party HTTP library — plain HttpURLConnection.
 * Must be called off the main thread.
 */
object Llm {

    fun complete(settings: Settings, history: List<ChatMsg>): String {
        val sys = settings.systemPrompt.replace("{name}", settings.assistantName)
        return if (settings.provider == "Gemini") gemini(settings, sys, history)
        else openAiCompatible(settings, sys, history)
    }

    private fun endpoint(s: Settings): String = when (s.provider) {
        "Groq" -> "https://api.groq.com/openai/v1/chat/completions"
        "OpenRouter" -> "https://openrouter.ai/api/v1/chat/completions"
        else -> s.baseUrl.trimEnd('/') + "/v1/chat/completions"   // Local
    }

    private fun openAiCompatible(s: Settings, sys: String, history: List<ChatMsg>): String {
        val conn = (URL(endpoint(s)).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (s.apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer ${s.apiKey}")
        }
        val msgs = JSONArray()
        if (sys.isNotBlank()) msgs.put(JSONObject().put("role", "system").put("content", sys))
        for (m in history) msgs.put(JSONObject().put("role", m.role).put("content", m.content))
        val body = JSONObject()
            .put("model", s.model)
            .put("messages", msgs)
            .put("stream", false)
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val text = readBody(conn, code)
        if (code !in 200..299) return friendlyError(code, s.provider, text)
        return try {
            JSONObject(text).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
        } catch (e: Exception) {
            "\u26A0\uFE0F parse error: ${shorten(text)}"
        }
    }

    private fun gemini(s: Settings, sys: String, history: List<ChatMsg>): String {
        val model = s.model.ifBlank { "gemini-2.5-flash" }
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${s.apiKey}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val contents = JSONArray()
        for (m in history) {
            val role = if (m.role == "assistant") "model" else "user"
            contents.put(
                JSONObject().put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", m.content)))
            )
        }
        val body = JSONObject().put("contents", contents)
        if (sys.isNotBlank()) {
            body.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sys)))
            )
        }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val text = readBody(conn, code)
        if (code !in 200..299) return friendlyError(code, "Gemini", text)
        return try {
            JSONObject(text).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                .getString("text").trim()
        } catch (e: Exception) {
            "\u26A0\uFE0F parse error: ${shorten(text)}"
        }
    }

    private fun readBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""
    }

    private fun friendlyError(code: Int, provider: String, raw: String): String = when (code) {
        401, 403 -> "\u26A0\uFE0F $provider key invalid or not enabled. Open Settings \u25B8 check the API key, or switch provider to Groq (free)."
        429 -> "\u26A0\uFE0F Too many requests \u2014 wait a moment and try again."
        404 -> "\u26A0\uFE0F Model not found. Check the model name in Settings."
        else -> "\u26A0\uFE0F [$code] ${shorten(raw)}"
    }

    private fun shorten(t: String): String =
        if (t.length > 300) t.substring(0, 300) + "\u2026" else t
}
