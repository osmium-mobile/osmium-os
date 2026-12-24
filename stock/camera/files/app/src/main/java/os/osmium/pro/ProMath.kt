/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import java.util.Locale
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

/** The numbers behind the Pro controls. Nothing here needs a phone, so it can be tested anywhere. */
object ProMath {
    /** The preview never gets slower than this, or framing a picture would be impossible. */
    const val PREVIEW_SLOWEST = 66_666_666L
    const val PHOTO_SLOWEST = 1_000_000_000L
    const val PHOTO_FRAME = 33_333_333L
    const val FASTEST = 100_000L
    const val FOCUS_STEPS = 41

    private val THIRD = 2.0.pow(1 / 3.0)

    /** How many steps of a third of a stop fit between two values, both ends counted. */
    fun thirds(low: Double, high: Double) = floor(ln(high / low) / ln(THIRD) + .001).toInt() + 1

    fun third(low: Double, step: Int) = low * THIRD.pow(step)

    fun nearest(low: Double, value: Double, steps: Int) =
        (ln(value / low) / ln(THIRD)).roundToInt().coerceIn(0, max(0, steps - 1))

    /** Focus moves finer near infinity, where most pictures are taken. */
    fun focusAt(step: Int, near: Float): Float {
        val k = step / (FOCUS_STEPS - 1f)
        return near * k * k
    }

    fun focusStep(focus: Float, near: Float) =
        (sqrt(focus.coerceIn(0f, near) / near) * (FOCUS_STEPS - 1)).roundToInt()

    /** Shutter times people know: 1/50, 1/125, 0.5s. */
    fun time(ns: Long): String {
        if (ns <= 0) return "-"
        val s = ns / 1e9
        if (s >= .3) return String.format(Locale.US, "%.1fs", s).replace(".0s", "s")
        val x = (1 / s).roundToLong()
        val unit = when {
            x >= 1000 -> 100
            x >= 200 -> 10
            x >= 50 -> 5
            else -> 1
        }
        return "1/" + (x / unit.toDouble()).roundToLong() * unit
    }

    data class Exposure(val iso: Int, val time: Long, val frame: Long)

    /**
     * What to ask the sensor for. A time longer than [slowest] is shortened and the picture is
     * brightened instead, so it still looks right.
     */
    fun exposure(iso: Int, time: Long, slowest: Long, frame: Long, isoMax: Int): Exposure {
        if (time <= slowest) return Exposure(iso, time, max(frame, time))
        val brighter = min(isoMax.toDouble(), iso * (time.toDouble() / slowest)).toInt()
        return Exposure(brighter, slowest, max(frame, slowest))
    }

    /** How many pixels of each brightness, in as many bars as asked. */
    fun light(pixels: IntArray, bars: Int) = IntArray(bars).also { r ->
        for (c in pixels) {
            val y = ((c shr 16 and 255) * 54 + (c shr 8 and 255) * 183 + (c and 255) * 19) shr 8
            r[min(bars - 1, y * bars / 256)]++
        }
    }
}
