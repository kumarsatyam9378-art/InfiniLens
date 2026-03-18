package com.infinilens.processing

import android.graphics.Bitmap
import com.infinilens.ai.ModelLoader
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * NoiseReduction — wraps DnCNN TFLite model for high-ISO noise removal.
 * Falls back to a software bilateral-filter approximation if model unavailable.
 */
object NoiseReduction {

    enum class Level { LIGHT, MEDIUM, HEAVY }

    fun denoise(bitmap: Bitmap, level: Level = Level.MEDIUM): Bitmap {
        val interpreter = ModelLoader.getDenoiseInterpreter()
        return if (interpreter != null) {
            denoiseWithModel(bitmap)
        } else {
            softwareDenoise(bitmap, level)
        }
    }

    private fun denoiseWithModel(bitmap: Bitmap): Bitmap {
        val interpreter = ModelLoader.getDenoiseInterpreter()!!
        val inputSize = 256

        val resized = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
        val inputBuffer = bitmapToBuffer(resized)
        val outputBuffer = ByteBuffer.allocateDirect(
            4 * inputSize * inputSize * 3
        ).order(ByteOrder.nativeOrder())

        interpreter.run(inputBuffer, outputBuffer)

        val output = bufferToBitmap(outputBuffer, inputSize, inputSize)
        return Bitmap.createScaledBitmap(output, bitmap.width, bitmap.height, true)
    }

    /**
     * Software fallback: box blur approximation of bilateral filtering.
     * Real bilateral filter requires native code or RenderScript for performance.
     */
    private fun softwareDenoise(bitmap: Bitmap, level: Level): Bitmap {
        val radius = when (level) {
            Level.LIGHT -> 1
            Level.MEDIUM -> 2
            Level.HEAVY -> 3
        }

        val w = bitmap.width
        val h = bitmap.height
        val src = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)

        val dst = IntArray(w * h)
        val kernelSize = 2 * radius + 1

        for (y in 0 until h) {
            for (x in 0 until w) {
                var rSum = 0; var gSum = 0; var bSum = 0; var count = 0
                for (ky in -radius..radius) {
                    for (kx in -radius..radius) {
                        val nx = (x + kx).coerceIn(0, w - 1)
                        val ny = (y + ky).coerceIn(0, h - 1)
                        val px = src[ny * w + nx]
                        rSum += (px shr 16) and 0xFF
                        gSum += (px shr 8) and 0xFF
                        bSum += px and 0xFF
                        count++
                    }
                }
                val r = rSum / count
                val g = gSum / count
                val b = bSum / count
                dst[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(dst, 0, w, 0, 0, w, h)
        return result
    }

    private fun bitmapToBuffer(bitmap: Bitmap): ByteBuffer {
        val size = bitmap.width * bitmap.height
        val buf = ByteBuffer.allocateDirect(4 * size * 3).order(ByteOrder.nativeOrder())
        val pixels = IntArray(size)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (px in pixels) {
            buf.putFloat(((px shr 16) and 0xFF) / 255f)
            buf.putFloat(((px shr 8) and 0xFF) / 255f)
            buf.putFloat((px and 0xFF) / 255f)
        }
        return buf
    }

    private fun bufferToBitmap(buf: ByteBuffer, w: Int, h: Int): Bitmap {
        buf.rewind()
        val pixels = IntArray(w * h)
        for (i in pixels.indices) {
            val r = (buf.float * 255).toInt().coerceIn(0, 255)
            val g = (buf.float * 255).toInt().coerceIn(0, 255)
            val b = (buf.float * 255).toInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }
}
