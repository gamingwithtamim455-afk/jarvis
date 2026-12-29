package com.guddu.assistant.control

/**
 * Fast local parser: turns common spoken/typed phrases (Bangla / Hindi / English)
 * into "::command" strings, so basic control works instantly and offline —
 * no model needed. Returns null when it is not a recognised command.
 */
object CommandParser {

    private val OPEN = listOf("kholo", "khol", "kholdo", "open", "chalu", "launch",
        "খোলো", "খোল", "চালু", "ওপেন", "खोलो", "खोल", "चालू")
    private val SEARCH = listOf("search", "khojo", "khoj", "dhundo", "সার্চ", "খোঁজো", "খোজ", "खोजो", "सर्च")

    fun parse(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        val low = t.lowercase()
        val words = low.split(Regex("\\s+"))

        // --- flashlight / torch ---
        if (hasAny(low, "torch", "flashlight", "flash", "টর্চ", "ফ্ল্যাশ", "टॉर्च")) {
            val off = hasAny(low, "off", "bondho", "band", "বন্ধ", "बंद")
            return "::torch ${if (off) "off" else "on"}"
        }

        // --- navigation ---
        if (hasAny(low, "home screen", "go home", "home", "হোম", "होम")) return "::home"
        if (hasAny(low, "back", "piche", "piche", "পিছনে", "ব্যাক", "पीछे", "वापस")) return "::back"
        if (hasAny(low, "recent", "recents", "রিসেন্ট")) return "::recents"
        if (hasAny(low, "notification", "notifications", "নোটিফিকেশন", "নোটিফিকেশনস")) return "::notifications"
        if (hasAny(low, "scroll up", "upor scroll", "উপরে স্ক্রল")) return "::scrollup"
        if (hasAny(low, "scroll", "niche scroll", "স্ক্রল", "নিচে")) return "::scrolldown"

        // --- camera / video ---
        if (hasAny(low, "selfie", "front camera", "সেলফি")) return "::selfie"
        if (hasAny(low, "video record", "record video", "video camera", "ভিডিও রেকর্ড")) return "::video"
        if (hasAny(low, "camera", "ক্যামেরা", "कैमरा")) return "::camera"
        if (hasAny(low, "video", "ভিডিও", "वीडियो")) return "::video"

        // --- call (number, or by contact name) ---
        if (hasAny(low, "call", "dial", "kol", "কল", "ফোন করো", "कॉल", "phone karo")) {
            val num = Regex("[+]?[0-9][0-9\\- ]{5,}").find(t)?.value?.replace(" ", "")?.replace("-", "")
            if (num != null) return "::call $num"
            val name = stripWords(low, listOf("call", "dial", "kol", "কল", "করো", "ko", "কে", "ke",
                "phone", "ফোন", "কর", "koro", "to", "কে", "please"))
            if (name.isNotBlank()) return "::call_name ${name.trim()}"
        }

        // --- youtube search ---
        if (hasAny(low, "youtube", "ইউটিউব", "यूट्यूब")) {
            val q = stripWords(low, OPEN + SEARCH + listOf("youtube", "ইউটিউব", "यूट्यूब", "e", "te", "তে", "এ", "me", "mein", "par", "pe"))
            return if (hasAny(low, *(SEARCH).toTypedArray()) || q.isNotBlank()) "::yt ${q.trim()}" else "::open youtube"
        }

        // --- generic search ---
        if (SEARCH.any { low.startsWith(it) }) {
            val q = stripWords(low, SEARCH + listOf("google", "e", "te", "me", "kar", "koro", "করো", "কর"))
            if (q.isNotBlank()) return "::web ${q.trim()}"
        }

        // --- open app:  "open X"  OR  "X kholo/খোলো"  ---
        val openIdx = words.indexOfFirst { w -> OPEN.any { w == it } }
        if (openIdx >= 0) {
            val before = words.take(openIdx)
            val after = words.drop(openIdx + 1)
            val target = (if (after.isNotEmpty()) after else before)
                .filterNot { it in listOf("app", "the", "অ্যাপ", "টা", "ta", "ko", "কো") }
                .joinToString(" ").trim()
            if (target.isNotBlank()) return "::open $target"
        }

        return null
    }

    private fun hasAny(s: String, vararg keys: String): Boolean = keys.any { s.contains(it) }

    private fun stripWords(s: String, remove: List<String>): String {
        var r = " $s "
        for (w in remove) r = r.replace(" $w ", " ")
        return r.trim().replace(Regex("\\s+"), " ")
    }
}
