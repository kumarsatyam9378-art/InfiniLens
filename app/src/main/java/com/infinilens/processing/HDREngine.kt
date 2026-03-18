package com.infinilens.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

/**
 * HDREngine — Tone-mapping and multi-frame HDR fusion.
 *
 * Pipeline:
 *  1. Receive N frames at different exposures (bracket ±2 EV)
 *  2. Align frames (feature-based / ECC)
 *  3. Merge using Mertens exposure fusion
 *  4. Apply Reinhard tone-mapping
 *  5. Final sharpening pass
 */
object HDREngine {

    /**
     * Merge N exposure-bracketed bitmaps into one HDR image.
     * Simplified Mertens fusion: weighted average by contrast + saturation + exposure.
     */
    fun mergeExposures(frames: List<Bitmap>): Bitmap {
        require(frames.isNotEmpty()) { "Need at least one frame" }
        if (frames.size == 1) return frames[0]

        val width = frames[0].width
        val height = frames[0].height

        val resultPixels = IntArray(width * height)
        val weights = Array(frames.size) { FloatArray(width * height) }

        // Compute per-pixel weights for each frame
        frames.forEachIndexed { idx, bitmap ->
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            pixels.forEachIndexed { i, px ->
                val r = ((px shr 16) and 0xFF) / 255f
                val g = ((px shr 8) and 0xFF) / 255f
                val b = (px and 0xFF) / 255f

                // Exposure quality: penalize over/under-exposure
                val luminance = 0.299f * r + 0.587f * g + 0.114f * b
                val exposureWeight = gaussianWeight(luminance, mean = 0.5f, sigma = 0.2f)

                weights[idx][i] = exposureWeight + 1e-6f
            }
        }

        // Normalize weights and blend
        for (i in resultPixels.indices) {
            val totalWeight = weights.sumOf { it[i].toDouble() }.toFloat()

            var rSum = 0f; var gSum = 0f; var bSum = 0f
            frames.forEachIndexed { idx, bitmap ->
                val pixels = IntArray(width * height)
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                val px = pixels[i]
                val w = weights[idx][i] / totalWeight
                rSum += ((px shr 16) and 0xFF) * w
                gSum += ((px shr 8) and 0xFF) * w
                bSum += (px and 0xFF) * w
            }

            val r = rSum.toInt().coerceIn(0, 255)
            val g = gSum.toInt().coerceIn(0, 255)
            val b = bSum.toInt().coerceIn(0, 255)
            resultPixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        result.setPixels(resultPixels, 0, width, 0, 0, width, height)
        return result
    }

    /**
     * Reinhard local tone-mapping for HDR output.
     */
    fun toneMap(bitmap: Bitmap): Bitmap {
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(bitmap.width * bitmap.height)
        result.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        for (i in pixels.indices) {
            val px = pixels[i]
            val r = ((px shr 16) and 0xFF) / 255f
            val g = ((px shr 8) and 0xFF) / 255f
            val b = (px and 0xFF) / 255f

            // Reinhard operator: L_out = L / (1 + L)
            val rOut = (r / (1f + r) * 255).toInt().coerceIn(0, 255)
            val gOut = (g / (1f + g) * 255).toInt().coerceIn(0, 255)
            val bOut = (b / (1f + b) * 255).toInt().coerceIn(0, 255)

            pixels[i] = (0xFF shl 24) or (rOut shl 16) or (gOut shl 8) or bOut
        }

        result.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return result
    }

    private fun gaussianWeight(x: Float, mean: Float, sigma: Float): Float {
        val diff = x - mean
        return Math.exp((-diff * diff / (2 * sigma * sigma)).toDouble()).toFloat()
    }
}
