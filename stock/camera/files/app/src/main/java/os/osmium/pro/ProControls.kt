/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import android.content.Context
import android.graphics.Color
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.camera.camera2.interop.CameraControlCamera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.camera2.interop.applyCamera2InteropAsync
import androidx.camera.extensions.ExtensionMode
import androidx.camera.video.AudioStats
import androidx.camera.video.ExperimentalAudioApi
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.lineageos.aperture.CameraActivity
import org.lineageos.aperture.R
import org.lineageos.aperture.ext.flashMode
import org.lineageos.aperture.ext.mapToRange
import org.lineageos.aperture.ext.smoothRotate
import org.lineageos.aperture.models.CameraConfiguration
import org.lineageos.aperture.models.CameraMode
import org.lineageos.aperture.models.CameraState
import org.lineageos.aperture.models.FlashMode
import org.lineageos.aperture.viewmodels.CameraViewModel
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** White balance presets, in the order they are offered. */
val WHITES = linkedMapOf(
    CameraMetadata.CONTROL_AWB_MODE_AUTO to R.string.pro_auto,
    CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT to R.string.pro_white_bulb,
    CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT to R.string.pro_white_tube,
    CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT to R.string.pro_white_sun,
    CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT to R.string.pro_white_cloud,
    CameraMetadata.CONTROL_AWB_MODE_SHADE to R.string.pro_white_shade,
)

/**
 * The Pro button, its panel and the light graph. With Pro off the camera is the plain stock one:
 * nothing is sent to the sensor and nothing runs.
 */
@androidx.annotation.OptIn(ExperimentalCamera2Interop::class, ExperimentalAudioApi::class)
class ProControls(
    private val activity: CameraActivity,
    private val viewModel: CameraViewModel,
    viewFinder: PreviewView,
) {
    private enum class Knob(val cell: Int, val title: Int) {
        ISO(R.id.proIso, R.string.pro_iso),
        TIME(R.id.proTime, R.string.pro_shutter),
        EV(R.id.proEv, R.string.pro_ev),
        WHITE(R.id.proWhite, R.string.pro_white),
        FOCUS(R.id.proFocus, R.string.pro_focus),
    }

    /** What the person asked for. Zero, or below zero for focus, means automatic. */
    private class Wish(
        var iso: Int = 0,
        var time: Long = 0,
        var white: Int = CameraMetadata.CONTROL_AWB_MODE_AUTO,
        var focus: Float = -1f,
        /** Kept beside the time, so the angle stays the same when the frame rate changes. */
        var angle: Float = 0f,
    ) {
        val hand get() = iso > 0
    }

    private val prefs = activity.getSharedPreferences("osmium_pro", Context.MODE_PRIVATE)
    private val toggle = activity.findViewById<TextView>(R.id.proToggle)
    private val panel = activity.findViewById<ViewGroup>(R.id.proPanel)
    private val dialRow = activity.findViewById<View>(R.id.proDialRow)
    private val dial = activity.findViewById<ProDial>(R.id.proDial)
    private val auto = activity.findViewById<TextView>(R.id.proAuto)
    private val graph = activity.findViewById<ProGraph>(R.id.proGraph)
    private val marks = activity.findViewById<ProMarks>(R.id.proMarks)
    private val meter = activity.findViewById<ProMeter>(R.id.proMeter)
    private val peakingChip = activity.findViewById<TextView>(R.id.proPeaking)
    private val zebraChip = activity.findViewById<TextView>(R.id.proZebra)
    private val fpsChip = activity.findViewById<TextView>(R.id.proFps)
    private val angleChip = activity.findViewById<TextView>(R.id.proAngle)
    private val eyes = ProEyes(viewFinder) {
        graph.show(it.light)
        marks.show(it.marks)
    }
    private val cells = Knob.entries.associateWith { activity.findViewById<ViewGroup>(it.cell) }

    private var configuration: CameraConfiguration? = null
    private var caps: ProCaps? = null
    private var wish = Wish()
    private var picked: Knob? = null
    private var available = false
    private var wanted = prefs.getBoolean("on", false)
    private var inAngles = prefs.getBoolean("angles", false)
    private var canChangeFps = false
    private var resumed = false
    private var evRange: ClosedRange<Int> = 0..0
    private var evLevel = .5f

    /** True from the press until the photo is taken, when the real shutter time is longer than the preview's. */
    private var still = false

    // What the camera is doing at the moment. Written on the camera's thread.
    @Volatile private var nowIso = 0
    @Volatile private var nowTime = 0L
    @Volatile private var nowFocus = -1f
    @Volatile private var lastTold = 0L

    /** Whether the Pro controls are open and in charge. */
    val isOn get() = available && wanted

    /** The flash needs the phone's own light metering, so it rests while ISO and shutter are set by hand. */
    val restsFlash get() = isOn && wish.hand && configuration?.cameraMode == CameraMode.PHOTO

    var onFlashRestChanged: () -> Unit = {}
    private var flashRested = false

    init {
        marks.over = viewFinder
        eyes.peaking = prefs.getBoolean("peaking", false)
        eyes.zebra = prefs.getBoolean("zebra", false)
        peakingChip.setOnClickListener {
            eyes.peaking = !eyes.peaking
            keep("peaking", eyes.peaking)
        }
        zebraChip.setOnClickListener {
            eyes.zebra = !eyes.zebra
            keep("zebra", eyes.zebra)
        }
        angleChip.setOnClickListener {
            inAngles = !inAngles
            if (inAngles && wish.hand) {
                setAngle(ProMath.nearestAngle(wish.time, frame()))
                apply()
            }
            keep("angles", inAngles)
            if (picked == Knob.TIME) dial(Knob.TIME)
        }
        fpsChip.setOnClickListener { viewModel.cycleVideoFrameRate() }
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                resumed = true
                watchPicture()
            }

            override fun onPause(owner: LifecycleOwner) {
                resumed = false
                watchPicture()
            }
        })
        toggle.setOnClickListener { turn(!wanted) }
        auto.setOnClickListener { automatic() }
        cells.forEach { (knob, cell) ->
            (cell.getChildAt(0) as TextView).setText(knob.title)
            cell.contentDescription = activity.getString(knob.title)
            cell.setOnClickListener { pick(knob.takeIf { it != picked }) }
        }
        refresh()
    }

    // ---- what the camera screen tells us

    /** A lens or mode is about to start. */
    fun starting(next: CameraConfiguration) {
        val before = configuration
        configuration = next
        caps = next.camera.pro
        // Special effects bring their own processing and ignore hand settings.
        available = next.cameraMode != CameraMode.QR
                && next.extensionMode == ExtensionMode.NONE
                && !viewModel.inSingleCaptureMode.value
                && next.camera.pro.any
        if (!available || before?.camera?.cameraId != next.camera.cameraId) {
            wish = Wish() // other lens, other limits: start again from automatic
        }
        nowIso = 0
        nowTime = 0
        nowFocus = -1f
        if (wish.hand) {
            if (showsAngle && wish.angle > 0) wish.time = angleTime(wish.angle)
            wish.time = min(wish.time, slowest())
        }
        pick(null)
        refresh()
    }

    /** Sends the wishes to the running camera. */
    fun apply(): ListenableFuture<Void>? {
        val control = viewModel.cameraController.cameraControl ?: return null
        val exposure = if (isOn && wish.hand) exposure() else null
        val white = wish.white.takeIf { isOn && it != CameraMetadata.CONTROL_AWB_MODE_AUTO }
        val focus = wish.focus.takeIf { isOn && it >= 0 }

        viewModel.cameraController.isTapToFocusEnabled = focus == null
        restFlash()

        return control.applyCamera2InteropAsync {
            put(CaptureRequest.CONTROL_AE_MODE, exposure?.let { CameraMetadata.CONTROL_AE_MODE_OFF })
            put(CaptureRequest.SENSOR_SENSITIVITY, exposure?.iso)
            put(CaptureRequest.SENSOR_EXPOSURE_TIME, exposure?.time)
            put(CaptureRequest.SENSOR_FRAME_DURATION, exposure?.frame)
            put(CaptureRequest.CONTROL_AWB_MODE, white)
            put(CaptureRequest.CONTROL_AF_MODE, focus?.let { CameraMetadata.CONTROL_AF_MODE_OFF })
            put(CaptureRequest.LENS_FOCUS_DISTANCE, focus)
            if (isOn) setRepeatingCaptureCallback(DIRECT, watch) else repeatingCaptureCallback = null
        }
    }

    /** Takes the photo. A slow shutter first gets its real time; the preview runs faster than that. */
    fun takePhoto() {
        restFlash()
        if (!isOn || !wish.hand || wish.time <= ProMath.PREVIEW_SLOWEST) {
            viewModel.takePhoto()
            return
        }
        if (still || viewModel.cameraState.value != CameraState.IDLE) return
        still = true
        // Keeps the lens and mode as they are while the camera changes over.
        viewModel.cameraState.value = CameraState.COUNTDOWN
        activity.lifecycleScope.launch {
            try {
                try {
                    withTimeoutOrNull(CHANGE_OVER_MS) { apply()?.await() }
                } catch (e: androidx.camera.core.CameraControl.OperationCanceledException) {
                    Log.w(LOG_TAG, "The slow shutter was replaced before the photo", e)
                } finally {
                    viewModel.cameraState.value = CameraState.IDLE
                }
                viewModel.takePhoto()
                viewModel.cameraState.first { it != CameraState.TAKING_PHOTO }
            } finally {
                still = false
                apply()
            }
        }
    }

    fun rotate(degrees: Float) {
        toggle.smoothRotate(degrees)
        auto.smoothRotate(degrees)
        cells.values.forEach { it.smoothRotate(degrees) }
    }

    /** Follows what the stock screen also changes, and the sound of a running recording. */
    suspend fun follow() = coroutineScope {
        launch {
            viewModel.exposureCompensationRangeToLevel.collect { (range, level) ->
                evRange = range
                evLevel = level
                values()
            }
        }
        launch {
            viewModel.isVideoFrameRateButtonEnabled.collect {
                canChangeFps = it
                chips()
            }
        }
        launch {
            viewModel.videoRecordEvent.collect { event ->
                val sound = event.recordingStats.audioStats
                val heard = isOn && event !is VideoRecordEvent.Finalize
                        && sound.audioState == AudioStats.AUDIO_STATE_ACTIVE
                if (meter.isVisible != heard) meter.reset()
                meter.isVisible = heard
                if (heard) meter.show(sound.audioAmplitude)
            }
        }
    }

    // ---- the panel

    private fun turn(on: Boolean) {
        wanted = on
        prefs.edit().putBoolean("on", on).apply()
        if (!on) { // leaving Pro gives everything back to the phone
            wish = Wish()
            viewModel.setExposureCompensationLevel(.5f)
        }
        pick(null)
        refresh()
        apply()
    }

    private fun refresh() {
        toggle.isVisible = available
        toggle.isSelected = wanted
        toggle.setTextColor(if (wanted) Color.BLACK else Color.WHITE)
        panel.isVisible = isOn
        graph.isVisible = isOn
        if (!isOn) meter.isVisible = false
        watchPicture()
        chips()
        values()
    }

    private fun watchPicture() {
        val look = isOn && resumed
        if (look) eyes.start() else eyes.stop()
        if (!look) {
            graph.show(null)
            marks.show(null)
        }
    }

    private fun keep(name: String, on: Boolean) {
        prefs.edit().putBoolean(name, on).apply()
        if (!eyes.peaking && !eyes.zebra) marks.show(null)
        chips()
        values()
    }

    private fun chips() {
        val video = configuration as? CameraConfiguration.Video
        fpsChip.isVisible = video != null
        fpsChip.isEnabled = canChangeFps
        fpsChip.alpha = if (canChangeFps) 1f else .4f
        fpsChip.text = video?.videoFrameRate?.let {
            activity.getString(R.string.pro_fps, it.value)
        } ?: activity.getString(R.string.pro_fps_auto)
        angleChip.isVisible = video != null && can(Knob.TIME)
        for ((chip, on) in listOf(
            peakingChip to eyes.peaking, zebraChip to eyes.zebra, angleChip to inAngles
        )) {
            chip.isSelected = on
            chip.setTextColor(if (on) Color.BLACK else Color.WHITE)
        }
    }

    private fun can(knob: Knob): Boolean {
        val c = caps ?: return false
        return when (knob) {
            Knob.ISO, Knob.TIME -> c.iso != null && c.time != null
            Knob.EV -> c.evStep > 0 && evRange.endInclusive > evRange.start
            Knob.WHITE -> c.whites.size > 1
            Knob.FOCUS -> c.near > 0
        }
    }

    private fun mine(knob: Knob) = when (knob) {
        Knob.ISO, Knob.TIME -> wish.hand
        Knob.EV -> evIndex() != 0 && !wish.hand
        Knob.WHITE -> wish.white != CameraMetadata.CONTROL_AWB_MODE_AUTO
        Knob.FOCUS -> wish.focus >= 0
    }

    private fun evIndex() = Int.mapToRange(evRange, evLevel)

    private fun text(knob: Knob): String = when (knob) {
        Knob.ISO -> (if (wish.hand) wish.iso else nowIso).let { if (it > 0) it.toString() else "-" }
        Knob.TIME -> {
            val time = if (wish.hand) wish.time else nowTime
            when {
                !showsAngle || time <= 0 -> ProMath.time(time)
                wish.hand && wish.angle > 0 -> ProMath.angle(wish.angle.toDouble())
                else -> ProMath.angle(time * 360.0 / frame())
            }
        }

        Knob.EV -> when {
            wish.hand -> "-"
            evIndex() == 0 -> "0"
            else -> String.format(Locale.US, "%+.1f", evIndex() * (caps?.evStep ?: 0f))
        }

        Knob.WHITE -> activity.getString(WHITES[wish.white] ?: R.string.pro_auto)
        Knob.FOCUS -> when {
            wish.focus < 0 -> activity.getString(R.string.pro_auto)
            wish.focus < .05f -> activity.getString(R.string.pro_far)
            wish.focus > 1 -> "${(100 / wish.focus).roundToInt()} cm"
            else -> String.format(Locale.US, "%.1f m", 1 / wish.focus)
        }
    }

    private fun values() {
        if (!isOn) return
        cells.forEach { (knob, cell) ->
            val value = cell.getChildAt(1) as TextView
            cell.isVisible = can(knob)
            cell.alpha = if (knob == Knob.EV && wish.hand) .4f else 1f
            cell.isSelected = knob == picked
            value.text = text(knob)
            value.setTextColor(if (mine(knob) || knob == picked) Color.WHITE else MUTE)
        }
        picked?.let {
            auto.isSelected = !mine(it)
            auto.setTextColor(if (mine(it)) Color.WHITE else Color.BLACK)
        }
    }

    private fun pick(knob: Knob?) {
        picked = knob?.takeIf { can(it) && !(it == Knob.EV && wish.hand) }
        dialRow.isVisible = picked != null
        picked?.let { dial(it) }
        values()
    }

    private fun dial(knob: Knob) {
        val c = caps ?: return
        when (knob) {
            Knob.ISO -> {
                val low = c.iso!!.lower.toDouble()
                val n = ProMath.thirds(low, c.iso.upper.toDouble())
                val at = max(c.iso.lower, if (wish.hand) wish.iso else nowIso)
                dial.set(n, 3, ProMath.nearest(low, at.toDouble(), n)) { step ->
                    byHand { iso = ProMath.third(low, step).roundToInt() }
                }
            }

            Knob.TIME -> if (showsAngle) {
                val at = ProMath.nearestAngle(if (wish.hand) wish.time else nowTime, frame())
                dial.set(ProMath.ANGLES.size, 1, at) { step -> byHand { setAngle(step) } }
            } else {
                val low = max(c.time!!.lower, ProMath.FASTEST)
                val n = ProMath.thirds(low.toDouble(), slowest().toDouble())
                val at = max(low, if (wish.hand) wish.time else nowTime)
                dial.set(n, 3, ProMath.nearest(low.toDouble(), at.toDouble(), n)) { step ->
                    byHand {
                        time = ProMath.third(low.toDouble(), step).roundToLong()
                        angle = 0f
                    }
                }
            }

            Knob.EV -> {
                val low = evRange.start
                val size = evRange.endInclusive - low
                dial.set(size + 1, max(1, (1 / c.evStep).roundToInt()), evIndex() - low) { step ->
                    viewModel.setExposureCompensationLevel(step / size.toFloat())
                }
            }

            Knob.WHITE -> dial.set(c.whites.size, 1, max(0, c.whites.indexOf(wish.white))) { step ->
                wish.white = c.whites[step]
                changed()
            }

            Knob.FOCUS -> {
                val at = max(0f, if (wish.focus >= 0) wish.focus else nowFocus)
                dial.set(ProMath.FOCUS_STEPS, 10, ProMath.focusStep(at, c.near)) { step ->
                    wish.focus = ProMath.focusAt(step, c.near)
                    changed()
                }
            }
        }
    }

    /** ISO and shutter work as a pair: setting one keeps the other where the phone had it. */
    private fun byHand(change: Wish.() -> Unit) {
        val c = caps ?: return
        if (!wish.hand) {
            wish.iso = c.iso!!.clamp(if (nowIso > 0) nowIso else 100)
            wish.time = min(slowest(), c.time!!.clamp(if (nowTime > 0) nowTime else 10_000_000L))
            if (showsAngle) setAngle(ProMath.nearestAngle(wish.time, frame()))
        }
        wish.change()
        changed()
    }

    private fun automatic() {
        when (picked) {
            Knob.ISO, Knob.TIME -> { wish.iso = 0; wish.time = 0; wish.angle = 0f }
            Knob.EV -> viewModel.setExposureCompensationLevel(.5f)
            Knob.WHITE -> wish.white = CameraMetadata.CONTROL_AWB_MODE_AUTO
            Knob.FOCUS -> wish.focus = -1f
            null -> return
        }
        changed()
        // EV answers a moment later, so its ruler goes to the middle here.
        if (picked == Knob.EV) evLevel = .5f
        picked?.let { dial(it) }
        values()
    }

    private fun changed() {
        apply()
        values()
    }

    // ---- the camera

    private val showsAngle get() = inAngles && configuration is CameraConfiguration.Video

    private fun angleTime(angle: Float) =
        ProMath.angleTime(angle, frame()).let { t -> caps?.time?.clamp(t) ?: t }

    /** Changes the wish only; the caller sends it. */
    private fun setAngle(index: Int) {
        wish.angle = ProMath.ANGLES[index]
        wish.time = min(slowest(), angleTime(wish.angle))
    }

    /** One picture of the video, or the usual 1/30 s for photos. */
    private fun frame() = (configuration as? CameraConfiguration.Video)?.let {
        1_000_000_000L / (it.videoFrameRate?.value ?: 30)
    } ?: ProMath.PHOTO_FRAME

    private fun slowest() = min(
        caps?.time?.upper ?: ProMath.PHOTO_SLOWEST,
        if (configuration is CameraConfiguration.Video) frame() else ProMath.PHOTO_SLOWEST,
    )

    private fun exposure() = ProMath.exposure(
        iso = wish.iso,
        time = wish.time,
        slowest = if (still) ProMath.PHOTO_SLOWEST else ProMath.PREVIEW_SLOWEST,
        frame = frame(),
        isoMax = caps?.iso?.upper ?: wish.iso,
    )

    private fun <T : Any> CameraControlCamera2Interop.put(key: CaptureRequest.Key<T>, value: T?) {
        if (value != null) setCaptureRequestOption(key, value) else clearCaptureRequestOption(key)
    }

    private fun restFlash() {
        val rest = restsFlash
        val controller = viewModel.cameraController
        if (rest && controller.flashMode != FlashMode.TORCH) {
            controller.flashMode = FlashMode.OFF
        } else if (!rest && flashRested) {
            controller.flashMode = viewModel.flashMode.value
        }
        flashRested = rest
        onFlashRestChanged()
    }

    private val watch = object : CameraCaptureSession.CaptureCallback() {
        override fun onCaptureCompleted(
            session: CameraCaptureSession, request: CaptureRequest, result: TotalCaptureResult
        ) {
            val now = SystemClock.uptimeMillis()
            if (now - lastTold < 120) return
            lastTold = now
            nowIso = result.get(CaptureResult.SENSOR_SENSITIVITY) ?: 0
            nowTime = result.get(CaptureResult.SENSOR_EXPOSURE_TIME) ?: 0
            nowFocus = result.get(CaptureResult.LENS_FOCUS_DISTANCE) ?: -1f
            panel.post { values() }
        }
    }

    private companion object {
        const val LOG_TAG = "OsmiumPro"
        const val CHANGE_OVER_MS = 5000L
        val MUTE = 0xFFB0B0B0.toInt()
        val DIRECT = Executor { it.run() }
    }
}
