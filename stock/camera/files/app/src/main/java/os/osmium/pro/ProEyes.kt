/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import androidx.camera.view.PreviewView
import androidx.core.graphics.scale
import androidx.core.view.children
import kotlin.math.roundToInt

/**
 * Looks at the preview a few times a second for the light graph, focus peaking and zebra.
 * One copy of the picture serves all three. Nothing runs while [stop]ped.
 */
class ProEyes(private val viewFinder: PreviewView, private val saw: (Sight) -> Unit) {
    class Sight(val light: IntArray, val marks: Bitmap?)

    var peaking = false
    var zebra = false

    private val main = Handler(Looper.getMainLooper())
    private var thread: HandlerThread? = null
    private var busy = false
    private var round = 0
    private var copy: Bitmap? = null

    // Used again for every look, only on the worker. Two pictures: one is on screen while the other is drawn.
    @Volatile private var room: Room? = null

    private val tick = object : Runnable {
        override fun run() {
            if (!busy) look()
            main.postDelayed(this, if (peaking || zebra) 100 else 200)
        }
    }

    fun start() {
        if (thread != null) return
        thread = HandlerThread("pro-eyes").also { it.start() }
        main.post(tick)
    }

    fun stop() {
        main.removeCallbacks(tick)
        thread?.quitSafely()
        thread = null
        round++
        busy = false
        copy = null
        room = null
    }

    private fun look() {
        val worker = Handler((thread ?: return).looper)
        val v = viewFinder.children.firstOrNull { it is TextureView || it is SurfaceView } ?: return
        if (v.width <= 0 || v.height <= 0) return
        val marks = peaking || zebra
        // Sharpness can only be judged on a picture with some detail; the graph needs very little.
        val wide = if (marks) 480 else 48
        val shape = if (v is TextureView) viewFinder else v
        val tall = (wide * shape.height / shape.width.toFloat()).roundToInt().coerceIn(1, wide * 3)
        val mine = round
        val want = Want(peaking, zebra)

        if (v is TextureView) {
            // Its picture is turned by the view, so the finished one is taken instead.
            val whole = viewFinder.bitmap ?: return
            busy = true
            worker.post { look(whole.scale(wide, tall), want, mine) }
            return
        }
        v as SurfaceView
        if (v.holder.surface?.isValid != true) return
        val to = copy?.takeIf { it.width == wide && it.height == tall }
            ?: Bitmap.createBitmap(wide, tall, Bitmap.Config.ARGB_8888).also { copy = it }
        busy = true
        try {
            PixelCopy.request(v, to, {
                if (it == PixelCopy.SUCCESS) look(to, want, mine) else done(null, mine)
            }, worker)
        } catch (_: IllegalArgumentException) {
            busy = false // the picture went away between the check and the copy
        }
    }

    private class Room(val w: Int, val h: Int) {
        val pixels = IntArray(w * h)
        val out by lazy { IntArray(w * h) }
        private val pictures by lazy {
            List(2) { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
        }
        private var turn = 0
        fun next() = pictures[turn].also { turn = 1 - turn }
    }

    private class Want(val peaking: Boolean, val zebra: Boolean)

    /** Runs on the worker. */
    private fun look(b: Bitmap, want: Want, mine: Int) {
        val w = b.width
        val h = b.height
        val r = room?.takeIf { it.w == w && it.h == h } ?: Room(w, h).also { room = it }
        b.getPixels(r.pixels, 0, w, 0, 0, w, h)
        val luma = ProMath.luma(r.pixels)
        val marks = if (want.peaking || want.zebra) r.next().also {
            ProMath.marks(luma, w, h, want.peaking, want.zebra, r.out)
            it.setPixels(r.out, 0, w, 0, 0, w, h)
        } else null
        done(Sight(ProMath.light(luma, 36), marks), mine)
    }

    private fun done(s: Sight?, mine: Int) {
        main.post {
            if (mine == round) {
                busy = false
                s?.let(saw)
            }
        }
    }
}
