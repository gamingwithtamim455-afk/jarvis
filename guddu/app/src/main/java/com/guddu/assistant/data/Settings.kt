package com.guddu.assistant.data

/** All user-configurable settings. The assistant name and voice are user-editable (white-label). */
data class Settings(
    val assistantName: String = "GUDDU",
    val provider: String = "Gemini",            // Gemini | Groq | OpenRouter | Local
    val apiKey: String = "",
    val model: String = "gemini-2.5-flash",
    val baseUrl: String = "http://127.0.0.1:11434",   // for Local (Ollama / llama.cpp OpenAI endpoint)
    val speakReplies: Boolean = true,
    val character: String = "guddu",            // selected persona id
    val ttsVoice: String = "",                  // empty = device default
    val ttsPitch: Float = 1.0f,
    val ttsRate: Float = 1.0f,
    val systemPrompt: String = DEFAULT_PROMPT
) {
    companion object {
        val PROVIDERS = listOf("Gemini", "Groq", "OpenRouter", "Local")

        const val DEFAULT_PROMPT =
            "You are {name}, a fast, honest, helpful phone assistant. Keep replies short.\n" +
            "When the user wants you to DO something on the phone, reply with ONLY one command line " +
            "starting with :: and nothing else. Commands:\n" +
            "::open <app or site>  ::web <query or url>  ::yt <query>  ::call <number>  " +
            "::call_name <contact name>  ::camera  ::selfie  ::video  " +
            "::torch on|off  ::home  ::back  ::recents  ::notifications  ::settings\n" +
            "For everything else, just answer normally and briefly. Never pretend you did something you cannot."
    }
}
