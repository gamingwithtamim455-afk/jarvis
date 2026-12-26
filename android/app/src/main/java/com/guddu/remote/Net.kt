package com.guddu.remote

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Sends one order to the PC server:  POST http://IP:PORT/cmd  {k:PIN, text:...} */
object Net {
    fun send(ctx: Context, text: String, cb: ((Boolean) -> Unit)? = null) {
        val p = ctx.getSharedPreferences("guddu", Context.MODE_PRIVATE)
        val ip = p.getString("ip", "")!!.trim()
        val port = p.getString("port", "8787")!!.trim().ifEmpty { "8787" }
        val pin = p.getString("pin", "")!!.trim()
        if (ip.isEmpty() || pin.isEmpty()) { cb?.invoke(false); return }
        Thread {
            var ok = false
            var conn: HttpURLConnection? = null
            try {
                val body = JSONObject().put("k", pin).put("text", text).toString().toByteArray(Charsets.UTF_8)
                conn = (URL("http://$ip:$port/cmd").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 4000
                    readTimeout = 4000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    outputStream.use { it.write(body) }
                }
                ok = conn.responseCode in 200..299
            } catch (_: Exception) {
                ok = false
            } finally {
                conn?.disconnect()
            }
            cb?.invoke(ok)
        }.start()
    }
}
