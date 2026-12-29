package com.hnesslink.ui

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hnesslink.R
import com.hnesslink.ui.theme.HnessColors
import com.hnesslink.util.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MESSAGE_MS = 2_000L
private val ZOOM_STEPS = listOf(1f, 1.5f, 2f, 3f, 5f, 8f)

/** These endings still leave a playable file. */
private val SAVED_WITH_ERROR = setOf(
    VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE,
    VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE,
    VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED,
)

private fun mediaValues(prefix: String, mime: String, folder: String) = ContentValues().apply {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
    put(MediaStore.MediaColumns.DISPLAY_NAME, "${prefix}_$stamp")
    put(MediaStore.MediaColumns.MIME_TYPE, mime)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/RideBy")
    }
}

/** Holds the camera use cases so bike keys and touch buttons share the same actions. */
private class CameraController(private val context: Context, private val onRecording: (Boolean) -> Unit) {
    var message by mutableStateOf<Int?>(null)
    var zoom by mutableStateOf(1f)
        private set
    var recordedSeconds by mutableStateOf(0L)
    var recording by mutableStateOf(false)
        private set

    private val executor = ContextCompat.getMainExecutor(context)
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var photo: ImageCapture? = null
    private var video: VideoCapture<Recorder>? = null
    private var active: Recording? = null
    private var saving = false
    private var closed = false

    suspend fun bind(owner: LifecycleOwner, view: PreviewView, videoMode: Boolean, front: Boolean) {
        camera = null
        photo = null
        video = null
        zoom = 1f
        try {
            val cameras = ProcessCameraProvider.awaitInstance(context)
            provider = cameras
            cameras.unbindAll()
            val preview = Preview.Builder().build().apply { surfaceProvider = view.surfaceProvider }
            val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            if (videoMode) {
                val info = cameras.getCameraInfo(selector)
                val quality = QualitySelector.fromOrderedList(
                    listOf(Quality.UHD, Quality.FHD),
                    FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD),
                )
                val steady = Recorder.getVideoCapabilities(info).isStabilizationSupported
                val capture = VideoCapture.Builder(Recorder.Builder().setQualitySelector(quality).build())
                    .setVideoStabilizationEnabled(steady)
                    .build()
                camera = cameras.bindToLifecycle(owner, selector, preview, capture)
                video = capture
                Logger.info("Video stabilised=$steady.")
            } else {
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()
                camera = cameras.bindToLifecycle(owner, selector, preview, capture)
                photo = capture
                Logger.info("Photo ${capture.resolutionInfo?.resolution}.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.error("Camera could not start: ${e.message}.")
            message = R.string.cam_unavailable
        }
    }

    /** Moves one step in or out, including the ultrawide lens when the phone has one. */
    fun zoomStep(zoomIn: Boolean) {
        val bound = camera ?: return
        val limits = bound.cameraInfo.zoomState.value ?: return
        val steps = (ZOOM_STEPS + limits.minZoomRatio + minOf(limits.maxZoomRatio, ZOOM_STEPS.last()))
            .filter { it in limits.minZoomRatio..limits.maxZoomRatio }
            .distinct()
            .sorted()
        val next = if (zoomIn) steps.firstOrNull { it > zoom + 0.01f } else steps.lastOrNull { it < zoom - 0.01f }
        if (next == null) return
        zoom = next
        bound.cameraControl.setZoomRatio(next)
    }

    fun shutter() {
        when {
            recording -> stopRecording()
            saving -> Unit
            video != null -> startRecording(video!!)
            photo != null -> takePhoto(photo!!)
        }
    }

    private fun takePhoto(capture: ImageCapture) {
        saving = true
        val output = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            mediaValues("IMG", "image/jpeg", "Pictures"),
        ).build()
        capture.takePicture(
            output,
            executor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                    saving = false
                    message = R.string.cam_saved_photo
                }

                override fun onError(e: ImageCaptureException) {
                    saving = false
                    Logger.error("Photo failed: ${e.message}.")
                    message = R.string.cam_failed
                }
            },
        )
    }

    private fun startRecording(capture: VideoCapture<Recorder>) {
        val output = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        ).setContentValues(mediaValues("VID", "video/mp4", "Movies")).build()
        try {
            val pending = capture.output.prepareRecording(context, output)
            if (isGranted(context, Manifest.permission.RECORD_AUDIO)) pending.withAudioEnabled()
            active = pending.start(executor, ::onRecordEvent)
        } catch (e: Exception) {
            Logger.error("Recording could not start: ${e.message}.")
            message = R.string.cam_failed
            return
        }
        saving = true
        recordedSeconds = 0
        changeRecording(true)
    }

    private fun onRecordEvent(event: VideoRecordEvent) {
        recordedSeconds = event.recordingStats.recordedDurationNanos / 1_000_000_000
        if (event !is VideoRecordEvent.Finalize) return
        saving = false
        active = null
        val saved = !event.hasError() || event.error in SAVED_WITH_ERROR
        if (!saved) Logger.error("Recording failed (code ${event.error}).")
        message = if (saved) R.string.cam_saved_video else R.string.cam_failed
        changeRecording(false)
    }

    private fun stopRecording() {
        active?.stop()
        changeRecording(false)
    }

    private fun changeRecording(value: Boolean) {
        recording = value
        if (!closed || !value) onRecording(value)
    }

    fun close() {
        stopRecording()
        closed = true
        provider?.unbindAll()
    }
}

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED

private fun cameraPermissions(): Array<String> = buildList {
    add(Manifest.permission.CAMERA)
    add(Manifest.permission.RECORD_AUDIO)
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
}.toTypedArray()

private fun canUseCamera(context: Context): Boolean = isGranted(context, Manifest.permission.CAMERA) &&
    (Build.VERSION.SDK_INT > Build.VERSION_CODES.P || isGranted(context, Manifest.permission.WRITE_EXTERNAL_STORAGE))

/** Camera for the bike keys: Enter = shutter, Up = flip, Down = photo/video, double Up/Down = zoom, Back = exit. */
@Composable
fun CameraScreen(vm: HnessViewModel) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var videoMode by rememberSaveable { mutableStateOf(false) }
    val lenses = vm.phoneCamera
    var front by rememberSaveable { mutableStateOf(!lenses.hasBack) }
    var allowed by remember { mutableStateOf(canUseCamera(context)) }
    val controller = remember { CameraController(context, vm::setCameraRecording) }
    val previewView = remember {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        allowed = canUseCamera(context)
    }

    LaunchedEffect(Unit) { if (!allowed) launcher.launch(cameraPermissions()) }
    LaunchedEffect(allowed, videoMode, front) {
        if (allowed) controller.bind(owner, previewView, videoMode, front)
    }
    DisposableEffect(Unit) { onDispose { controller.close() } }
    LaunchedEffect(controller.message) {
        if (controller.message != null) {
            delay(MESSAGE_MS)
            controller.message = null
        }
    }
    // Rotating would recreate the activity and end the recording.
    DisposableEffect(controller.recording) {
        val activity = context as? Activity
        if (controller.recording) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    // Flip and mode would end a recording, so Up/Down zoom while it runs.
    val up = { if (controller.recording) controller.zoomStep(true) else if (lenses.canFlip) front = !front }
    val down = { if (controller.recording) controller.zoomStep(false) else videoMode = !videoMode }
    val shutter = { if (allowed) controller.shutter() else launcher.launch(cameraPermissions()) }
    val onKey by rememberUpdatedState { event: ScreenKeyEvent ->
        when (event) {
            ScreenKeyEvent.UP -> up()
            ScreenKeyEvent.DOWN -> down()
            ScreenKeyEvent.ENTER -> shutter()
            ScreenKeyEvent.BACK -> vm.back()
        }
    }
    LaunchedEffect(Unit) { vm.screenKeyEvents.collect { onKey(it) } }
    LaunchedEffect(Unit) { vm.cameraZoom.collect { controller.zoomStep(it) } }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (allowed) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = stringResource(R.string.cam_permission),
                fontSize = 20.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
            )
        }

        Column(
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (controller.recording) {
                val time = String.format(Locale.US, "● %02d:%02d", controller.recordedSeconds / 60, controller.recordedSeconds % 60)
                CameraPill(time, HnessColors.RedDark, Color.White)
            } else {
                CameraPill(stringResource(if (videoMode) R.string.cam_video else R.string.cam_photo))
            }
            if (controller.zoom != 1f) CameraPill(String.format(Locale.US, "%.1f×", controller.zoom))
            controller.message?.let { CameraPill(stringResource(it)) }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CameraButton(
                    text = if (controller.recording) {
                        "▲ " + stringResource(R.string.cam_zoom_in)
                    } else if (!lenses.canFlip) {
                        "▲▲ " + stringResource(R.string.cam_zoom_in)
                    } else {
                        "▲ " + stringResource(R.string.cam_flip) + "\n▲▲ " + stringResource(R.string.cam_zoom_in)
                    },
                    onClick = up,
                    modifier = Modifier.weight(1f),
                )
                CameraButton(
                    text = stringResource(
                        when {
                            !allowed -> R.string.cam_allow
                            controller.recording -> R.string.cam_stop
                            videoMode -> R.string.cam_record
                            else -> R.string.cam_photo
                        },
                    ),
                    onClick = shutter,
                    modifier = Modifier.weight(1f),
                    color = if (controller.recording) HnessColors.RedDark else HnessColors.Action,
                    textColor = if (controller.recording) Color.White else HnessColors.OnAction,
                )
                CameraButton(
                    text = if (controller.recording) {
                        "▼ " + stringResource(R.string.cam_zoom_out)
                    } else {
                        "▼ " + stringResource(if (videoMode) R.string.cam_photo else R.string.cam_video) +
                            "\n▼▼ " + stringResource(R.string.cam_zoom_out)
                    },
                    onClick = down,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            HnBackTile(onClick = vm::back)
        }
    }
}

@Composable
private fun CameraPill(
    text: String,
    color: Color = HnessColors.Background.copy(alpha = 0.85f),
    textColor: Color = HnessColors.TextPrimary,
) {
    Text(
        text = text,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = textColor,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
private fun CameraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = HnessColors.SurfaceVariant,
    textColor: Color = HnessColors.TextPrimary,
) {
    HnActionButton(onClick = onClick, modifier = modifier, containerColor = color, height = 92) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center,
        )
    }
}
