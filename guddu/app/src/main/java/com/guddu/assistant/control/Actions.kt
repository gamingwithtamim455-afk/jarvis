package com.guddu.assistant.control

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.guddu.assistant.accessibility.GudduAccessibility

/**
 * Executes device actions parsed from "::verb arg" commands.
 * Returns a short confirmation line to show / speak.
 */
object Actions {

    private val SITES = mapOf(
        "youtube" to "https://www.youtube.com/",
        "google" to "https://www.google.com/",
        "facebook" to "https://www.facebook.com/",
        "gmail" to "https://mail.google.com/",
        "maps" to "https://www.google.com/maps",
        "chatgpt" to "https://chatgpt.com/",
        "claude" to "https://claude.ai/",
        "gemini" to "https://gemini.google.com/",
        "wikipedia" to "https://www.wikipedia.org/"
    )

    /** True if the text is an executable command. */
    fun isCommand(text: String): Boolean = text.trimStart().startsWith("::")

    fun run(ctx: Context, raw: String): String {
        val cmd = raw.trim().removePrefix("::").trim()
        val verb = cmd.substringBefore(' ').lowercase()
        val arg = cmd.substringAfter(' ', "").trim()
        return try {
            when (verb) {
                "open" -> openApp(ctx, arg)
                "web" -> openUrlOrSearch(ctx, arg)
                "yt", "youtube" -> youtube(ctx, arg)
                "call" -> call(ctx, arg)
                "call_name" -> callByName(ctx, arg)
                "camera" -> openCamera(ctx, false)
                "selfie" -> openCamera(ctx, true)
                "video" -> openVideo(ctx)
                "torch", "flash", "flashlight" -> torch(ctx, arg.lowercase() != "off")
                "home" -> global(ctx) { it.home() } ?: "🏠 Home"
                "back" -> global(ctx) { it.back() } ?: "◀ Back"
                "recents" -> global(ctx) { it.recents() } ?: "Recents"
                "notifications", "notif" -> global(ctx) { it.notifications() } ?: "Notifications"
                "scrolldown", "scroll" -> global(ctx) { it.scroll(true) } ?: "Scrolled"
                "scrollup" -> global(ctx) { it.scroll(false) } ?: "Scrolled up"
                "settings" -> openSettings(ctx)
                "say" -> arg
                else -> "⚠️ unknown command: $verb"
            }
        } catch (e: Exception) {
            "⚠️ ${e.message ?: "failed"}"
        }
    }

    private fun openApp(ctx: Context, query: String): String {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return "⚠️ which app?"
        SITES[q]?.let { return openUrl(ctx, it, "Opening $query") }

        val pm = ctx.packageManager
        val apps = pm.getInstalledApplications(0)
        var pkg: String? = apps.firstOrNull {
            pm.getApplicationLabel(it).toString().equals(q, ignoreCase = true)
        }?.packageName
        if (pkg == null) {
            pkg = apps.firstOrNull {
                pm.getApplicationLabel(it).toString().lowercase().contains(q)
            }?.packageName
        }
        if (pkg != null) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(intent)
                return "Opening $query"
            }
        }
        return openUrl(ctx, "https://www.google.com/search?q=" + Uri.encode(query), "Searching $query")
    }

    private fun youtube(ctx: Context, query: String): String {
        val url = if (query.isBlank()) "https://www.youtube.com/"
        else "https://www.youtube.com/results?search_query=" + Uri.encode(query)
        return openUrl(ctx, url, if (query.isBlank()) "Opening YouTube" else "YouTube: $query")
    }

    private fun openUrlOrSearch(ctx: Context, arg: String): String {
        val url = if (arg.startsWith("http://") || arg.startsWith("https://")) arg
        else if (arg.contains('.') && !arg.contains(' ')) "https://$arg"
        else "https://www.google.com/search?q=" + Uri.encode(arg)
        return openUrl(ctx, url, "Opening")
    }

    private fun openUrl(ctx: Context, url: String, ok: String): String {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        return ok
    }

    private fun call(ctx: Context, number: String): String {
        val n = number.filter { it.isDigit() || it == '+' || it == '#' || it == '*' }
        if (n.isEmpty()) return "⚠️ no number"
        val canCall = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED
        val action = if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$n")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        return if (canCall) "Calling $n" else "Dialing $n"
    }

    private fun callByName(ctx: Context, name: String): String {
        if (name.isBlank()) return "\u26A0\uFE0F who should I call?"
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return "\u26A0\uFE0F Allow Contacts first (Control Center \u25B8 Contacts)"
        val uri = android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val proj = arrayOf(
            android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER,
            android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        )
        val sel = android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?"
        ctx.contentResolver.query(uri, proj, sel, arrayOf("%$name%"), null)?.use { c ->
            if (c.moveToFirst()) {
                val number = c.getString(0)
                val disp = c.getString(1)
                val r = call(ctx, number)
                return "$r \u2014 $disp"
            }
        }
        return "\u26A0\uFE0F no contact named \"$name\""
    }

    private fun openCamera(ctx: Context, front: Boolean): String {
        val intent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (front) intent.putExtra("android.intent.extras.CAMERA_FACING", 1)
        ctx.startActivity(intent)
        return if (front) "Opening front camera" else "Opening camera"
    }

    private fun openVideo(ctx: Context): String {
        ctx.startActivity(
            Intent(android.provider.MediaStore.ACTION_VIDEO_CAPTURE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return "Opening video camera"
    }

    private fun torch(ctx: Context, on: Boolean): String {
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "⚠️ no flashlight"
        cm.setTorchMode(id, on)
        return if (on) "🔦 Torch on" else "Torch off"
    }

    private fun openSettings(ctx: Context): String {
        ctx.startActivity(
            Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return "Opening Settings"
    }

    private inline fun global(ctx: Context, action: (GudduAccessibility) -> Unit): String? {
        val svc = GudduAccessibility.instance
            ?: return "⚠️ Enable GUDDU accessibility first (Settings ▸ Accessibility)"
        action(svc)
        return null
    }
}
