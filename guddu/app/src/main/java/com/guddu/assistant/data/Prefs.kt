package com.guddu.assistant.data

import android.content.Context

/** Simple SharedPreferences-backed settings store (zero extra dependencies). */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("guddu", Context.MODE_PRIVATE)

    fun load(): Settings {
        val d = Settings()
        return Settings(
            assistantName = sp.getString("assistantName", d.assistantName) ?: d.assistantName,
            provider = sp.getString("provider", d.provider) ?: d.provider,
            apiKey = sp.getString("apiKey", d.apiKey) ?: d.apiKey,
            model = sp.getString("model", d.model) ?: d.model,
            baseUrl = sp.getString("baseUrl", d.baseUrl) ?: d.baseUrl,
            speakReplies = sp.getBoolean("speakReplies", d.speakReplies),
            systemPrompt = sp.getString("systemPrompt", d.systemPrompt) ?: d.systemPrompt
        )
    }

    fun save(s: Settings) {
        sp.edit()
            .putString("assistantName", s.assistantName)
            .putString("provider", s.provider)
            .putString("apiKey", s.apiKey)
            .putString("model", s.model)
            .putString("baseUrl", s.baseUrl)
            .putBoolean("speakReplies", s.speakReplies)
            .putString("systemPrompt", s.systemPrompt)
            .apply()
    }
}
