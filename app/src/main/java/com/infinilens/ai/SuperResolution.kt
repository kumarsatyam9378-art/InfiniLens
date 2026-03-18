package com.infinilens.ai

import android.graphics.Bitmap
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * SuperResolution — wraps ESRGAN TFLite model to upscale images 4x-8x.
 *
 * Input:  128x128 RGB bitmap (normalized 0..1)
 * Output: 512x512 RGB bitmap (4x upscale)
 *
 * For 8x, run the 4x model twice.
 * For real-time zoom > hardware optical limit, call upscale() on the cropped ROI.
 */
object SuperResolution {

    private const val INPUT_SIZE = 128
    private const val OUTPUT_SIZE = 512  // 4x of INPUT_SIZE
    private const val PIXEL_SIZE = 3     // RGB

    /**
     * Upscales the input bitmap by 4x using the ESRGAN model.
     * Returns the original bitmap if the model is unavailable.
     */
    fun upscale(input: Bitmap): Bitmap {
        val interpreter = ModelLoader.getSuperResInterpreter() ?: return input

        // Preprocess: resize to model input size
        val resized = Bitmap.createScaledBitmap(input, INPUT_SIZE, INPUT_SIZE, true)
        val inputBuffer = bitmapToByteBuffer(resized)

        // Output buffer
        val outputShape = intArrayOf(1, OUTPUT_SIZE, OUTPUT_SIZE, PIXEL_SIZE)
        val outputBuffer = ByteBuffer.allocateDirect(
            4 * OUTPUT_SIZE * OUTPUT_SIZE * PIXEL_SIZE
        ).order(ByteOrder.nativeOrder())

        interpreter.run(inputBuffer, outputBuffer)

        return byteBufferToBitmap(outputBuffer, OUTPUT_SIZE, OUTPUT_SIZE)
    }

    /**
     * For zoom levels > 8x optical, crop the region of interest and upscale.
     */
    fun upscaleRegion(fullBitmap: Bitmap, zoomLevel: Float): Bitmap {
        val factor = zoomLevel / 8f  // e.g. 100x -> factor ~12.5
        val cropSize = (fullBitmap.width / factor).toInt().coerceAtLeast(64)

        val cx = fullBitmap.width / 2
        val cy = fullBitmap.height / 2

        val left = (cx - cropSize / 2).coerceAtLeast(0)
        val top = (cy - cropSize / 2).coerceAtLeast(0)

        val cropped = Bitmap.createBitmap(fullBitmap, left, top, cropSize, cropSize)
        return upscale(cropped)
    }

    private fun bitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(
            4 * INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE
        ).order(ByteOrder.nativeOrder())

        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        bitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        for (pixel in pixels) {
            buffer.putFloat(((pixel shr 16) and 0xFF) / 255.0f) // R
            buffer.putFloat(((pixel shr 8) and 0xFF) / 255.0f)  // G
            buffer.putFloat((pixel and 0xFF) / 255.0f)           // B
        }
        return buffer
    }

    private fun byteBufferToBitmap(buffer: ByteBuffer, width: Int, height: Int): Bitmap {
        buffer.rewind()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)

        for (i in pixels.indices) {
            val r = (buffer.float * 255).toInt().coerceIn(0, 255)
            val g = (buffer.float * 255).toInt().coerceIn(0, 255)
            val b = (buffer.float * 255).toInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }
}
