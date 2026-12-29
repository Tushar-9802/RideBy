package com.hnesslink.util

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaRecorder
import android.util.Size
import java.util.Locale
import kotlin.math.roundToInt

/** What this phone lets RideBy's own camera do, read from the phone instead of a device list. */
data class PhoneCamera(
    val hasBack: Boolean,
    val hasFront: Boolean,
    val photoPixels: Long = 0L,
    val videoHeight: Int = 0,
    val videoFps: Int = 0,
) {
    val canFlip: Boolean get() = hasBack && hasFront

    /** For example "12 MP photos, 4K video at 30 fps". Null when the phone reports no camera. */
    fun summary(): String? {
        if (photoPixels == 0L) return null
        val photo = String.format(Locale.US, "%d MP photos", (photoPixels / 1_000_000.0).roundToInt())
        if (videoHeight == 0) return photo
        val video = if (videoHeight == 2160) "4K" else "${videoHeight}p"
        return "$photo, $video video" + if (videoFps > 0) " at $videoFps fps" else ""
    }

    companion object {
        private val VIDEO_SIZES = listOf(Size(3840, 2160), Size(1920, 1080), Size(1280, 720))

        fun read(context: Context): PhoneCamera = try {
            val manager = context.getSystemService(CameraManager::class.java)
            val lenses = manager.cameraIdList.map { manager.getCameraCharacteristics(it) }
            val back = lenses.firstOrNull { it.facing == CameraCharacteristics.LENS_FACING_BACK }
            val front = lenses.firstOrNull { it.facing == CameraCharacteristics.LENS_FACING_FRONT }
            val map = (back ?: front)?.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val videoSizes = map?.getOutputSizes(MediaRecorder::class.java).orEmpty()
            val video = VIDEO_SIZES.firstOrNull { it in videoSizes }
            val frameNs = video?.let { map?.getOutputMinFrameDuration(MediaRecorder::class.java, it) } ?: 0L
            PhoneCamera(
                hasBack = back != null,
                hasFront = front != null,
                photoPixels = map?.getOutputSizes(ImageFormat.JPEG).orEmpty()
                    .maxOfOrNull { it.width.toLong() * it.height } ?: 0L,
                videoHeight = video?.height ?: 0,
                videoFps = if (frameNs > 0L) (1_000_000_000.0 / frameNs).roundToInt() else 0,
            )
        } catch (e: Exception) {
            Logger.error("Phone camera details could not be read: ${e.message}.")
            PhoneCamera(hasBack = true, hasFront = true)
        }

        private val CameraCharacteristics.facing: Int? get() = get(CameraCharacteristics.LENS_FACING)
    }
}
