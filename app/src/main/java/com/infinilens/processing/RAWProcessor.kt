package com.infinilens.processing

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.DngCreator
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureResult
import android.media.Image
import android.os.Build
import android.provider.MediaStore
import java.io.OutputStream

/**
 * RAWProcessor — saves Camera2 RAW_SENSOR images as DNG files.
 *
 * How to use:
 *  1. In CameraController, add an ImageCapture with format RAW_SENSOR
 *  2. In the capture callback, receive an Image (RAW_SENSOR) + CaptureResult
 *  3. Call RAWProcessor.saveDng(context, image, characteristics, result)
 *
 * DNG files are saved to Pictures/InfiniLens/RAW/ and are compatible
 * with Adobe Lightroom, Photoshop, Darktable, etc.
 */
object RAWProcessor {

    /**
     * Saves a RAW_SENSOR Image to DNG format in MediaStore.
     *
     * @param context       Application context
     * @param rawImage      Image in ImageFormat.RAW_SENSOR format
     * @param characteristics  CameraCharacteristics of the capturing lens
     * @param captureResult    CaptureResult from the same capture request
     * @return true if saved successfully
     */
    fun saveDng(
        context: Context,
        rawImage: Image,
        characteristics: CameraCharacteristics,
        captureResult: CaptureResult
    ): Boolean {
        return try {
            val filename = "INFINILENS_RAW_${System.currentTimeMillis()}.dng"

            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/x-adobe-dng")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/InfiniLens/RAW")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ) ?: return false

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                writeDng(rawImage, characteristics, captureResult, outputStream)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, contentValues, null, null)
            }

            rawImage.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun writeDng(
        rawImage: Image,
        characteristics: CameraCharacteristics,
        captureResult: CaptureResult,
        outputStream: OutputStream
    ) {
        val dngCreator = DngCreator(characteristics, captureResult)

        // Embed thumbnail if available (optional, improves compatibility)
        dngCreator.writeImage(outputStream, rawImage)
        dngCreator.close()
    }

    /**
     * Returns camera sensor metadata useful for displaying in UI / EXIF.
     */
    data class SensorInfo(
        val isoRange: IntRange?,
        val exposureTimeRange: LongRange?,
        val hasRawSupport: Boolean
    )

    fun getSensorInfo(characteristics: CameraCharacteristics): SensorInfo {
        val isoRange = characteristics.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val expRange = characteristics.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val caps = characteristics.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: intArrayOf()

        return SensorInfo(
            isoRange = isoRange?.let { it.lower..it.upper },
            exposureTimeRange = expRange?.let { it.lower..it.upper },
            hasRawSupport = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW in caps
        )
    }
}
