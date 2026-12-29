package com.guddu.assistant.control

import android.content.Context
import com.guddu.assistant.data.Settings
import com.guddu.assistant.model.ChatMsg
import com.guddu.assistant.model.Llm

/**
 * One pipeline used by both the chat screen and the always-on voice service.
 * 1) Try the fast local command parser (works offline, no model).
 * 2) Otherwise ask the model; the model may itself answer with a "::command".
 * Blocking — call off the main thread.
 */
object Brain {
    fun handle(ctx: Context, settings: Settings, history: List<ChatMsg>, userText: String): String {
        CommandParser.parse(userText)?.let { return Actions.run(ctx, it) }
        val reply = try {
            Llm.complete(settings, history)
        } catch (e: Exception) {
            "\u26A0\uFE0F ${e.message ?: "network error"}"
        }
        return if (Actions.isCommand(reply)) Actions.run(ctx, reply) else reply
    }
}
