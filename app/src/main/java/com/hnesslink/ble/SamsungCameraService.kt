package com.hnesslink.ble

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.hnesslink.MainActivity
import com.hnesslink.util.Logger

/** Lets the bike keys press the buttons of Samsung's camera app. It reads and touches no other app. */
class SamsungCameraService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    private fun cameraRoot(): AccessibilityNodeInfo? = rootInActiveWindow?.takeIf { it.packageName == CAMERA_PACKAGE }

    private fun find(id: String): List<AccessibilityNodeInfo> =
        cameraRoot()?.findAccessibilityNodeInfosByViewId("$CAMERA_PACKAGE:id/$id").orEmpty()

    private fun click(node: AccessibilityNodeInfo?): Boolean =
        node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true

    private fun shutter(): AccessibilityNodeInfo? = find("center_button_container").firstOrNull { it.isVisibleToUser }

    /** While recording, Samsung replaces the shutter with separate pause and stop buttons. */
    private fun stopButton(): AccessibilityNodeInfo? = cameraRoot()?.let { root ->
        clickable(root).firstOrNull { node ->
            node.viewIdResourceName.orEmpty().contains("stop", true) ||
                node.contentDescription?.startsWith("Stop", true) == true
        }
    }

    private fun clickable(node: AccessibilityNodeInfo): Sequence<AccessibilityNodeInfo> = sequence {
        if (node.isClickable && node.isVisibleToUser) yield(node)
        for (i in 0 until node.childCount) node.getChild(i)?.let { yieldAll(clickable(it)) }
    }

    private fun switchMode(): Boolean {
        // No shutter means a recording is running; leave it alone.
        if (shutter() == null) return true
        val inVideo = find("shooting_mode_list").firstOrNull()?.contentDescription?.startsWith("Video", true) == true
        return open(this, video = !inVideo)
    }

    companion object {
        private const val CAMERA_PACKAGE = "com.sec.android.app.camera"

        @Volatile
        private var instance: SamsungCameraService? = null

        val isOn: Boolean get() = instance != null

        fun isInFront(): Boolean = instance?.cameraRoot() != null

        fun open(context: Context, video: Boolean = false): Boolean = try {
            context.startActivity(
                Intent(if (video) MediaStore.INTENT_ACTION_VIDEO_CAMERA else MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                    .setPackage(CAMERA_PACKAGE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        } catch (e: Exception) {
            Logger.error("Samsung camera could not open: ${e.message}.")
            false
        }

        /** Enter = shutter, Up = flip, Down = photo/video. */
        fun press(code: Int) {
            val service = instance ?: return
            val done = when (code) {
                BikeKeyCode.ENTER -> service.click(service.shutter() ?: service.stopButton())
                BikeKeyCode.UP -> service.click(service.find("switch_camera_button").firstOrNull())
                BikeKeyCode.DOWN -> service.switchMode()
                else -> false
            }
            if (!done) {
                val seen = service.cameraRoot()?.let { root ->
                    service.clickable(root).map { it.viewIdResourceName?.substringAfterLast('/') }.toList()
                }
                Logger.error("Samsung camera button for key $code was not found in $seen.")
            }
        }

        /** Android lets an app with a running Accessibility service come back to the front. */
        fun returnToRideBy() {
            val service = instance ?: return
            service.startActivity(
                Intent(service, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
    }
}
