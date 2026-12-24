/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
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

    /** Shutter angles film makers know. 180 degrees is half of each picture's time. */
    val ANGLES = floatArrayOf(11.25f, 22.5f, 45f, 90f, 144f, 172.8f, 180f, 216f, 270f, 360f)

    fun angleTime(angle: Float, frame: Long) = (frame * (angle / 360.0)).roundToLong()

    fun nearestAngle(time: Long, frame: Long): Int {
        val angle = time * 360.0 / frame
        return ANGLES.indices.minBy { abs(ln(max(angle, .01) / ANGLES[it])) }
    }

    fun angle(degrees: Double): String {
        val s = String.format(Locale.US, if (degrees < 10) "%.1f" else "%.0f", degrees)
        return (if (abs(degrees - 172.8) < .05) "172.8" else s) + "\u00B0"
    }

    /** From an amplitude of 0..1 to 0..1 on a scale of 60 decibels, which is how loud it sounds. */
    fun loudness(amplitude: Double) =
        if (amplitude <= 0.001) 0f else (1 + log10(min(1.0, amplitude)) / 3).toFloat()

    /** Turns pixels into their brightness, 0..255, in place. */
    fun luma(pixels: IntArray) = pixels.also {
        for (i in it.indices) {
            val c = it[i]
            it[i] = ((c shr 16 and 255) * 54 + (c shr 8 and 255) * 183 + (c and 255) * 19) shr 8
        }
    }

    /** How many pixels of each brightness, in as many bars as asked. */
    fun light(luma: IntArray, bars: Int) = IntArray(bars).also { r ->
        for (y in luma) r[min(bars - 1, y * bars / 256)]++
    }

    const val RED = 0xFFFF3B30.toInt()
    private const val STRIPE = 0xC0000000.toInt()
    private const val TOO_BRIGHT = 242 // 95 %
    private const val SHARP = 56

    /** Red on the edges that are in focus, stripes where the picture is about to lose its detail to white. */
    fun marks(
        luma: IntArray, w: Int, h: Int, peaking: Boolean, zebra: Boolean,
        out: IntArray = IntArray(luma.size),
    ): IntArray {
        out.fill(0)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            val c = luma[i]
            if (zebra && c >= TOO_BRIGHT && (x + y) % 10 < 4) out[i] = STRIPE
            if (peaking && x > 0 && y > 0 && x < w - 1 && y < h - 1) {
                // A sharp edge changes direction within one pixel; a soft one, however strong, does not.
                val bend = abs(2 * c - luma[i - 1] - luma[i + 1]) +
                        abs(2 * c - luma[i - w] - luma[i + w])
                if (bend > SHARP) out[i] = RED
            }
        }
        return out
    }
}
