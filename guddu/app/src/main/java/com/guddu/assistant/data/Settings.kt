package com.guddu.assistant.data

/** All user-configurable settings. The assistant name is user-editable (white-label). */
data class Settings(
    val assistantName: String = "GUDDU",
    val provider: String = "Gemini",            // Gemini | Groq | OpenRouter | Local
    val apiKey: String = "",
    val model: String = "gemini-2.5-flash",
    val baseUrl: String = "http://127.0.0.1:11434",   // for Local (Ollama / llama.cpp OpenAI endpoint)
    val speakReplies: Boolean = true,
    val systemPrompt: String = "You are {name}, a fast, honest and helpful assistant. Keep replies short and clear. Never pretend about things you cannot do."
) {
    companion object {
        val PROVIDERS = listOf("Gemini", "Groq", "OpenRouter", "Local")
    }
}
