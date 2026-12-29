package com.hnesslink.ble

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.hnesslink.HnessLinkApp
import com.hnesslink.MainActivity
import com.hnesslink.PhotoSize
import com.hnesslink.util.Logger

/** Zoom steps the camera app shows, for example 0.6, 1, 2 and 3. Null when there is nothing further that way. */
internal fun nextZoom(steps: List<Float>, current: Float, zoomIn: Boolean): Float? =
    if (zoomIn) steps.filter { it > current }.minOrNull() else steps.filter { it < current }.maxOrNull()

/** Reads the 2 out of "Zoom 2, Button". */
internal fun zoomLevel(description: CharSequence?): Float? =
    Regex("""\d+(?:[.,]\d+)?""").find(description ?: "")?.value?.replace(',', '.')?.toFloatOrNull()

/** Lets the bike keys press the buttons of the phone's camera app, using its [CameraAppProfile]. It touches no other app. */
class CameraAppService : AccessibilityService() {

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

    private val profile: CameraAppProfile? get() = HnessLinkApp.from(this).cameraApp

    private fun cameraRoot(): AccessibilityNodeInfo? =
        profile?.let { app -> rootInActiveWindow?.takeIf { it.packageName == app.packageName } }

    private fun find(id: (CameraAppProfile) -> String?): List<AccessibilityNodeInfo> {
        val app = profile ?: return emptyList()
        val name = id(app) ?: return emptyList()
        return cameraRoot()?.findAccessibilityNodeInfosByViewId("${app.packageName}:id/$name").orEmpty()
    }

    private fun click(node: AccessibilityNodeInfo?): Boolean =
        node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true

    private fun shutter(): AccessibilityNodeInfo? = find { it.shutterId }.firstOrNull { it.isVisibleToUser }

    /** While recording, Samsung hides the shutter and shows separate pause and stop buttons. */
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

    private fun switchMode(size: PhotoSize): Boolean {
        // No shutter means a recording is running; leave it alone.
        if (shutter() == null) return true
        val inVideo = find { it.modeId }.firstOrNull()?.contentDescription?.startsWith("Video", true) == true
        return open(this, size, video = !inVideo)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var sizeCheck: Runnable? = null

    /** The size button flips between 12 and 50 MP and ignores presses while starting, so check the result. */
    private fun applySize(size: PhotoSize, triesLeft: Int = SIZE_TRIES) {
        val sizeButton = profile?.sizeButton ?: return
        sizeCheck?.let(handler::removeCallbacks)
        val check = Runnable {
            val button = find { sizeButton.id }.firstOrNull { it.text?.startsWith(sizeButton.textPrefix) == true }
            val isRight = button != null && button.text.endsWith(sizeButton.highSuffix) == (size == PhotoSize.MP50)
            when {
                isRight -> Unit
                triesLeft == 0 -> Logger.error("Phone camera photo size was not set (button found: ${button != null}).")
                else -> {
                    click(button)
                    applySize(size, triesLeft - 1)
                }
            }
        }
        sizeCheck = check
        handler.postDelayed(check, SIZE_WAIT_MS)
    }

    private fun stepZoom(zoomIn: Boolean, mayExpand: Boolean) {
        val buttons = find { it.zoomId }.mapNotNull { node ->
            zoomLevel(node.contentDescription)?.let { it to node }
        }.toMap()
        val current = buttons.entries.firstOrNull { it.value.isSelected }
        if (current == null) {
            Logger.error("Phone camera zoom was not found in ${buttons.keys}.")
            return
        }
        val next = nextZoom(buttons.keys.toList(), current.key, zoomIn)
        if (next != null) {
            click(buttons[next])
        } else if (mayExpand) {
            // At 50 MP only the current step shows until it is pressed.
            click(current.value)
            handler.postDelayed({ stepZoom(zoomIn, mayExpand = false) }, ZOOM_EXPAND_MS)
        }
    }

    companion object {
        private const val SIZE_TRIES = 5
        private const val SIZE_WAIT_MS = 900L
        private const val ZOOM_EXPAND_MS = 400L

        @Volatile
        private var instance: CameraAppService? = null

        val isOn: Boolean get() = instance != null

        fun isInFront(): Boolean = instance?.cameraRoot() != null

        fun isRecording(): Boolean = instance?.stopButton() != null

        fun open(context: Context, size: PhotoSize, video: Boolean = false): Boolean = try {
            val profile = checkNotNull(HnessLinkApp.from(context).cameraApp) { "no profile for this phone" }
            context.startActivity(
                Intent(if (video) MediaStore.INTENT_ACTION_VIDEO_CAMERA else MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                    .setPackage(profile.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            if (!video) instance?.applySize(size)
            true
        } catch (e: Exception) {
            Logger.error("Phone camera could not open: ${e.message}.")
            false
        }

        /** Moves to the next lens or zoom step the camera app offers. */
        fun zoom(zoomIn: Boolean) {
            instance?.stepZoom(zoomIn, mayExpand = true)
        }

        /** Enter = shutter, Up = flip, Down = photo/video. */
        fun press(code: Int, size: PhotoSize) {
            val service = instance ?: return
            val done = when (code) {
                BikeKeyCode.ENTER -> service.click(service.shutter() ?: service.stopButton())
                BikeKeyCode.UP -> service.click(service.find { it.flipId }.firstOrNull())
                BikeKeyCode.DOWN -> service.switchMode(size)
                else -> false
            }
            if (!done) {
                val seen = service.cameraRoot()?.let { root ->
                    service.clickable(root).map { it.viewIdResourceName?.substringAfterLast('/') }.toList()
                }
                Logger.error("Phone camera button for key $code was not found in $seen.")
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
