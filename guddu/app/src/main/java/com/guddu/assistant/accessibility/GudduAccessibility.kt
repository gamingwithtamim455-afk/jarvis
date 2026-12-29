package com.guddu.assistant.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/**
 * The "hands" of GUDDU. Once the user enables this service in Android Settings,
 * GUDDU can press Home/Back/Recents, open the notification shade, and scroll —
 * on ANY app. Global instance so the command executor can reach it.
 */
class GudduAccessibility : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* not used yet */ }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun back() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home() = performGlobalAction(GLOBAL_ACTION_HOME)
    fun recents() = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun notifications() = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    /** Swipe to scroll the current screen. dir > 0 scrolls down, dir < 0 scrolls up. */
    fun scroll(down: Boolean) {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        val y1: Float; val y2: Float
        if (down) { y1 = m.heightPixels * 0.72f; y2 = m.heightPixels * 0.28f }
        else { y1 = m.heightPixels * 0.28f; y2 = m.heightPixels * 0.72f }
        val path = Path().apply { moveTo(x, y1); lineTo(x, y2) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 260)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    /** Tap at a screen coordinate. */
    fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 60)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    companion object {
        @Volatile
        var instance: GudduAccessibility? = null
        fun isReady(): Boolean = instance != null
    }
}
