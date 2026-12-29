package com.hnesslink.ble

import android.content.Context
import android.content.pm.PackageManager

/** The button that switches photo size: its text starts with [textPrefix] and ends with [highSuffix] at full size. */
data class SizeButton(val id: String, val textPrefix: String, val highSuffix: String)

/** View ids that let the handlebar press buttons in one phone brand's camera app. */
data class CameraAppProfile(
    val label: String,
    val packageName: String,
    val shutterId: String,
    val flipId: String,
    val modeId: String,
    val zoomId: String,
    val sizeButton: SizeButton? = null,
)

/** Add a phone brand here, and its package under queries in the manifest. Test each one on a real phone. */
object CameraAppProfiles {
    // Read from a Galaxy S25 on One UI 9.
    private val SAMSUNG = CameraAppProfile(
        label = "Samsung camera",
        packageName = "com.sec.android.app.camera",
        shutterId = "center_button_container",
        flipId = "switch_camera_button",
        modeId = "shooting_mode_list",
        zoomId = "zoom_lens_text_button_main",
        sizeButton = SizeButton("quick_setting_button_main", "BACK_CAMERA_PICTURE_SIZE", "HIGH"),
    )

    val all = listOf(SAMSUNG)

    fun find(isInstalled: (String) -> Boolean): CameraAppProfile? = all.firstOrNull { isInstalled(it.packageName) }

    /** Null on phones without a profile; RideBy's own camera is used there. */
    fun forThisPhone(context: Context): CameraAppProfile? = find { name ->
        try {
            context.packageManager.getApplicationInfo(name, 0).enabled
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}
