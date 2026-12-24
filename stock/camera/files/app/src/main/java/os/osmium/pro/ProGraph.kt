/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import kotlin.math.max

/** The light graph: dark on the left, bright on the right. It reads a tiny copy of the preview. */
class ProGraph @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    /** The view that holds the camera picture. */
    var source: ViewGroup? = null

    private val paint = Paint().apply { color = 0xFFF5F5F5.toInt() }
    private val main = Handler(Looper.getMainLooper())
    private val tiny by lazy { Bitmap.createBitmap(WIDE, TALL, Bitmap.Config.ARGB_8888) }
    private val pixels = IntArray(WIDE * TALL)
    private var light: IntArray? = null
    private var copying = false

    private val tick = object : Runnable {
        override fun run() {
            look()
            main.postDelayed(this, 200)
        }
    }

    private fun look() {
        when (val v = source?.children?.firstOrNull { it is TextureView || it is SurfaceView }) {
            is TextureView -> if (v.isAvailable) {
                v.getBitmap(tiny)
                count()
            }

            is SurfaceView -> if (!copying && v.holder.surface?.isValid == true) {
                copying = true
                try {
                    PixelCopy.request(v, tiny, {
                        copying = false
                        if (it == PixelCopy.SUCCESS) count()
                    }, main)
                } catch (_: IllegalArgumentException) {
                    copying = false // the picture went away between the check and the copy
                }
            }
        }
    }

    private fun count() {
        tiny.getPixels(pixels, 0, WIDE, 0, 0, WIDE, TALL)
        show(ProMath.light(pixels, BARS))
    }

    fun show(light: IntArray) {
        this.light = light
        invalidate()
    }

    /** Works only while it can be seen. */
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        main.removeCallbacks(tick)
        if (isVisible) main.post(tick) else light = null
    }

    override fun onDetachedFromWindow() {
        main.removeCallbacks(tick)
        super.onDetachedFromWindow()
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

    private companion object {
        const val WIDE = 48
        const val TALL = 64
        const val BARS = 36
    }
}
