/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */

package os.osmium.pro

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.util.Range
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop

/** What one lens lets the person set by hand. Null or empty means this phone cannot do it. */
class ProCaps(
    val iso: Range<Int>?,
    val time: Range<Long>?,
    val evStep: Float,
    val whites: List<Int>,
    val near: Float,
) {
    val any get() = iso != null || whites.size > 1 || near > 0 || evStep > 0

    companion object {
        @androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
        fun from(info: Camera2CameraInfo): ProCaps {
            val can = info.getCameraCharacteristic(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
            ) ?: IntArray(0)
            val iso = info.getCameraCharacteristic(
                CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
            )
            val time = info.getCameraCharacteristic(
                CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE
            )
            val manual = iso != null && time != null && can.contains(
                CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
            )
            val focusModes = info.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES
            ) ?: IntArray(0)
            val near = info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
            ) ?: 0f
            val whites = info.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES
            ) ?: IntArray(0)
            return ProCaps(
                iso = iso.takeIf { manual },
                time = time.takeIf { manual },
                evStep = info.getCameraCharacteristic(
                    CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP
                )?.toFloat() ?: 0f,
                whites = WHITES.keys.filter { whites.contains(it) },
                near = near.takeIf {
                    manual && focusModes.contains(CameraMetadata.CONTROL_AF_MODE_OFF)
                } ?: 0f,
            )
        }
    }
}
