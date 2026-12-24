/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import androidx.camera.view.PreviewView
import androidx.core.view.children
import kotlin.math.max

/** The light graph: dark on the left, bright on the right. */
class ProGraph @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint().apply { color = 0xFFF5F5F5.toInt() }
    private var light: IntArray? = null

    fun show(light: IntArray?) {
        this.light = light
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val l = light ?: return
        val left = paddingLeft.toFloat()
        val w = width - left - paddingRight
        val h = (height - paddingTop - paddingBottom).toFloat()
        val floor = paddingTop + h
        // The two end bars hold everything too dark or too bright; they must not flatten the rest.
        var most = 1
        for (i in 1 until l.size - 1) most = max(most, l[i])
        val step = w / l.size
        for (i in l.indices) {
            val t = (l[i] / most.toFloat()).coerceAtMost(1f) * h
            canvas.drawRect(left + i * step, floor - t, left + (i + .75f) * step, floor, paint)
        }
    }
}

/** Focus peaking and zebra, laid exactly over the camera picture. */
class ProMarks @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    var over: PreviewView? = null
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val place = RectF()
    private var marks: Bitmap? = null

    fun show(marks: Bitmap?) {
        if (marks == null && this.marks == null) return
        this.marks = marks
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val b = marks ?: return
        val v = over?.children?.firstOrNull { it is TextureView || it is SurfaceView } ?: return
        // A TextureView's picture was taken as the whole view; see ProEyes.
        val whole = v is TextureView
        val w = if (whole) width.toFloat() else v.scaleX * v.width
        val h = if (whole) height.toFloat() else v.scaleY * v.height
        place.set((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
        canvas.drawBitmap(b, null, place, paint)
    }
}

/** How loud the recording is: a row of dots. The last ones turn red when the sound is about to break up. */
class ProMeter @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var level = 0f

    /** [amplitude] goes from 0 to 1. It falls slowly, so short peaks can be seen. */
    fun show(amplitude: Double) {
        level = max(ProMath.loudness(amplitude), level - .04f)
        invalidate()
    }

    fun reset() {
        level = 0f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val step = (width - paddingLeft - paddingRight) / DOTS.toFloat()
        val on = (level * DOTS + .5f).toInt()
        for (i in 0 until DOTS) {
            paint.color = when {
                i >= on -> 0x40FFFFFF
                i >= DOTS - 2 -> ProMath.RED
                else -> 0xFFF5F5F5.toInt()
            }
            canvas.drawCircle(paddingLeft + (i + .5f) * step, height / 2f, step * .34f, paint)
        }
    }

    private companion object {
        const val DOTS = 14
    }
}
