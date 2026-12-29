package com.guddu.assistant.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.min
import kotlin.math.sin

/** The GUDDU eye-orb: a glowing, pulsing circle drawn each frame. */
@SuppressLint("ViewConstructor")
class OrbView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var phase = 0f
    private var active = true
    private var thinking = false

    fun setActive(a: Boolean) { active = a; invalidate() }
    fun setThinking(t: Boolean) { thinking = t; invalidate() }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2f; val cy = h / 2f
        val base = min(w, h) / 2f * 0.60f
        val pulse = base * (1f + 0.10f * sin(phase.toDouble()).toFloat())
        val accent = if (active) Color.rgb(0x3B, 0xA3, 0xF0) else Color.rgb(0x5A, 0x6B, 0x7D)
        val clear = Color.argb(0, Color.red(accent), Color.green(accent), Color.blue(accent))

        // outer glow
        paint.shader = RadialGradient(
            cx, cy, pulse * 1.6f,
            intArrayOf(accent, clear),
            floatArrayOf(0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, pulse * 1.6f, paint)
        paint.shader = null

        // dark core
        paint.color = Color.rgb(0x0A, 0x12, 0x1C)
        canvas.drawCircle(cx, cy, pulse, paint)

        // iris ring
        ring.strokeWidth = base * 0.16f
        ring.color = accent
        canvas.drawCircle(cx, cy, pulse * 0.62f, ring)

        // pupil
        paint.color = accent
        canvas.drawCircle(cx, cy, pulse * 0.22f, paint)

        phase += if (thinking) 0.34f else 0.08f
        postInvalidateOnAnimation()
    }
}
