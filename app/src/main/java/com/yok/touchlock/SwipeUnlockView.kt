package com.yok.touchlock

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/** פס החלקה לפתיחה, בסגנון Game Booster */
class SwipeUnlockView(ctx: Context) : View(ctx) {
    var onUnlock: (() -> Unit)? = null
    var onActivity: (() -> Unit)? = null

    private val d = resources.displayMetrics.density
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
    private val thumb = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3E91FF.toInt() }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 15 * d
        textAlign = Paint.Align.CENTER
    }
    private val icon: Drawable? = ctx.getDrawable(R.drawable.ic_lock)
    private val pad = 4 * d
    private var offset = 0f
    private var dragging = false
    private var grabDx = 0f

    private fun thumbR() = height / 2f - pad
    private fun maxOffset() = (width - 2 * pad - 2 * thumbR()).coerceAtLeast(1f)

    override fun onDraw(c: Canvas) {
        val h = height.toFloat()
        val w = width.toFloat()
        c.drawRoundRect(0f, 0f, w, h, h / 2, h / 2, track)

        label.alpha = (200 * (1f - offset / maxOffset())).toInt().coerceIn(0, 255)
        val ty = h / 2 - (label.ascent() + label.descent()) / 2
        c.drawText("החלק לפתיחה", w / 2, ty, label)

        val cx = pad + thumbR() + offset
        c.drawCircle(cx, h / 2, thumbR(), thumb)
        val s = (thumbR() * 0.95f).toInt()
        icon?.setBounds((cx - s / 2).toInt(), (h / 2 - s / 2).toInt(), (cx + s / 2).toInt(), (h / 2 + s / 2).toInt())
        icon?.draw(c)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val cx = pad + thumbR() + offset
                if (abs(e.x - cx) <= thumbR() * 1.6f) {
                    dragging = true
                    grabDx = e.x - cx
                    parent?.requestDisallowInterceptTouchEvent(true)
                    onActivity?.invoke()
                }
            }
            MotionEvent.ACTION_MOVE -> if (dragging) {
                offset = (e.x - grabDx - pad - thumbR()).coerceIn(0f, maxOffset())
                invalidate()
                onActivity?.invoke()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                dragging = false
                if (e.actionMasked == MotionEvent.ACTION_UP && offset >= maxOffset() * 0.92f) {
                    onUnlock?.invoke()
                } else {
                    ValueAnimator.ofFloat(offset, 0f).apply {
                        duration = 200
                        addUpdateListener {
                            offset = it.animatedValue as Float
                            invalidate()
                        }
                        start()
                    }
                }
            }
        }
        return true
    }
}
