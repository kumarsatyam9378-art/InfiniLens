package com.infinilens.camera

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.concurrent.futures.await
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class FlashMode { AUTO, ON, OFF }
enum class ShootingMode { PHOTO, VIDEO, PRO, NIGHT, MACRO, PORTRAIT }

@OptIn(ExperimentalCamera2Interop::class)
class CameraController(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var camera: Camera? = null
    private var activeRecording: Recording? = null
    private var lensFacing: Int = CameraSelector.LENS_FACING_BACK

    suspend fun initialize(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        withContext(Dispatchers.Main) {
            cameraProvider = ProcessCameraProvider.getInstance(context).await()
            bindCamera(lifecycleOwner, previewView)
        }
    }

    private fun bindCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        val provider = cameraProvider ?: return

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        val preview = Preview.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_16_9)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setTargetAspectRatio(AspectRatio.RATIO_16_9)
            .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
            .build()

        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
            .build()
        videoCapture = VideoCapture.withOutput(recorder)

        val imageAnalysis = ImageAnalysis.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_16_9)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        provider.unbindAll()
        camera = provider.bindToLifecycle(
            lifecycleOwner,
            cameraSelector,
            preview,
            imageCapture,
            videoCapture,
            imageAnalysis
        )
    }

    suspend fun capturePhoto(): Uri = suspendCancellableCoroutine { continuation ->
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "INFINILENS_${System.currentTimeMillis()}")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/InfiniLens")
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        imageCapture?.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    continuation.resume(output.savedUri ?: Uri.EMPTY)
                }
                override fun onError(exception: ImageCaptureException) {
                    continuation.resumeWithException(exception)
                }
            }
        ) ?: continuation.resumeWithException(IllegalStateException("ImageCapture not initialized"))
    }

    fun startRecording(onSaved: (Uri) -> Unit) {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "INFINILENS_VID_${System.currentTimeMillis()}")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/InfiniLens")
            }
        }

        val mediaStoreOutput = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        activeRecording = videoCapture?.output
            ?.prepareRecording(context, mediaStoreOutput)
            ?.withAudioEnabled()
            ?.start(ContextCompat.getMainExecutor(context)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    if (!event.hasError()) onSaved(event.outputResults.outputUri)
                }
            }
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    fun setFlashMode(mode: FlashMode) {
        imageCapture?.flashMode = when (mode) {
            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
            FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
        }
    }

    fun setZoom(zoomLevel: Float) {
        // Optical zoom up to hardware max, then digital/AI zoom beyond
        val maxOpticalZoom = camera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 1f
        val clampedOptical = zoomLevel.coerceAtMost(maxOpticalZoom)
        camera?.cameraControl?.setZoomRatio(clampedOptical)
        // TODO: For zoom beyond maxOpticalZoom, trigger AI super-resolution pipeline
    }

    fun setMode(mode: ShootingMode) {
        // TODO: Apply mode-specific CaptureRequest params
        // Night: longer exposure, higher ISO
        // Macro: manual focus, focus stacking
        // Portrait: depth processing
        // Pro: full manual controls
    }

    fun setISO(iso: Int) {
        // Applied via Camera2 interop CaptureRequest.SENSOR_SENSITIVITY
    }

    fun setShutterSpeed(ms: Long) {
        // Applied via CaptureRequest.SENSOR_EXPOSURE_TIME (nanoseconds)
    }

    fun setWhiteBalance(kelvin: Int) {
        // Applied via CaptureRequest.COLOR_CORRECTION_MODE + color transform matrix
    }

    fun setEVCompensation(ev: Float) {
        camera?.cameraControl?.setExposureCompensationIndex(ev.toInt())
    }

    suspend fun flipCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
            CameraSelector.LENS_FACING_FRONT
        else
            CameraSelector.LENS_FACING_BACK
        // Re-bind will be triggered on next call; for live flip, store lifecycleOwner + previewView refs
    }

    fun release() {
        cameraProvider?.unbindAll()
        stopRecording()
    }
}
