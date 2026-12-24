/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A ruler that slides under a fixed mark. It works in whole steps; the owner decides what each step means. */
class ProDial @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val d = resources.displayMetrics.density
    private val gap = 11 * d
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private var steps = 1
    private var major = 1
    private var at = 0f
    private var lastX = 0f
    private var moved: (Int) -> Unit = {}

    fun set(steps: Int, major: Int, at: Int, moved: (Int) -> Unit) {
        this.steps = max(1, steps)
        this.major = max(1, major)
        this.at = at.coerceIn(0, this.steps - 1).toFloat()
        this.moved = moved
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val mid = width / 2f
        if (mid <= 0) return
        val h = height.toFloat()
        val first = max(0, (at - mid / gap).toInt() - 1)
        val last = min(steps - 1, (at + mid / gap).toInt() + 1)
        paint.strokeCap = Paint.Cap.BUTT
        paint.strokeWidth = 1.5f * d
        for (i in first..last) {
            val x = mid + (i - at) * gap
            val fade = ((1 - abs(x - mid) / mid) * 1.6f).coerceIn(0f, 1f)
            val big = i % major == 0
            paint.alpha = (255 * fade * if (big) .95f else .45f).roundToInt()
            val tall = if (big) .5f else .28f
            canvas.drawLine(x, h * (1 - tall) / 2, x, h * (1 + tall) / 2, paint)
        }
        paint.alpha = 255
        paint.strokeWidth = 3 * d
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(mid, h * .12f, mid, h * .88f, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                parent.requestDisallowInterceptTouchEvent(true)
            }

            MotionEvent.ACTION_MOVE -> {
                val was = at.roundToInt()
                at = (at - (event.x - lastX) / gap).coerceIn(0f, steps - 1f)
                lastX = event.x
                if (at.roundToInt() != was) {
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    moved(at.roundToInt())
                }
                invalidate()
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                at = at.roundToInt().toFloat()
                invalidate()
            }
        }
        return true
    }
}
