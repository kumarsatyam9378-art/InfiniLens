package com.infinilens.processing

import android.graphics.Bitmap
import com.infinilens.ai.ModelLoader
import kotlin.math.abs

/**
 * NightModeProcessor — Handheld long-exposure night photography.
 *
 * Pipeline:
 *  1. Collect 30–100 frames from the camera stream
 *  2. Align frames using feature-point homography (simplified: centroid shift)
 *  3. Temporal average stack (reduces noise √N factor)
 *  4. Apply DnCNN denoising
 *  5. Shadow lift + highlight recovery
 *  6. Final sharpening
 *
 * Usage:
 *   val processor = NightModeProcessor()
 *   processor.addFrame(bitmap)           // called per camera frame
 *   val result = processor.process()     // call when enough frames collected
 */
class NightModeProcessor(private val targetFrames: Int = 40) {

    private val frames = mutableListOf<Bitmap>()

    val frameCount get() = frames.size
    val isReady get() = frames.size >= targetFrames

    fun addFrame(bitmap: Bitmap) {
        if (frames.size < targetFrames) {
            frames += bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    fun reset() = frames.clear()

    /**
     * Processes collected frames into a single low-noise night image.
     */
    fun process(): Bitmap {
        require(frames.isNotEmpty()) { "No frames to process" }
        if (frames.size == 1) return frames[0]

        val w = frames[0].width
        val h = frames[0].height

        // Step 1: Align frames (simplified translation-only alignment)
        val aligned = alignFrames(frames)

        // Step 2: Average stack — reduces noise by √N
        val stacked = averageStack(aligned, w, h)

        // Step 3: AI denoising
        val denoised = NoiseReduction.denoise(stacked, NoiseReduction.Level.MEDIUM)

        // Step 4: Shadow lift + highlight recovery
        return postProcess(denoised)
    }

    // ── Frame Alignment (simplified centroid-based translation) ────────────
    private fun alignFrames(frames: List<Bitmap>): List<Bitmap> {
        if (frames.size <= 1) return frames

        val reference = frames[0]
        val refCx = computeBrightCentroid(reference)

        return frames.map { frame ->
            val cx = computeBrightCentroid(frame)
            val dx = (refCx.first - cx.first).toInt()
            val dy = (refCx.second - cx.second).toInt()
            if (abs(dx) < 2 && abs(dy) < 2) frame
            else translateBitmap(frame, dx, dy)
        }
    }

    private fun computeBrightCentroid(bitmap: Bitmap): Pair<Float, Float> {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        var sumX = 0.0; var sumY = 0.0; var weight = 0.0
        pixels.forEachIndexed { idx, px ->
            val lum = ((px shr 16 and 0xFF) * 0.299 +
                       (px shr 8 and 0xFF) * 0.587 +
                       (px and 0xFF) * 0.114)
            if (lum > 128) {
                sumX += (idx % bitmap.width) * lum
                sumY += (idx / bitmap.width) * lum
                weight += lum
            }
        }
        return if (weight > 0) Pair((sumX / weight).toFloat(), (sumY / weight).toFloat())
               else Pair(bitmap.width / 2f, bitmap.height / 2f)
    }

    private fun translateBitmap(bitmap: Bitmap, dx: Int, dy: Int): Bitmap {
        val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val srcPixels = IntArray(bitmap.width * bitmap.height)
        val dstPixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(srcPixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val sx = (x - dx).coerceIn(0, bitmap.width - 1)
                val sy = (y - dy).coerceIn(0, bitmap.height - 1)
                dstPixels[y * bitmap.width + x] = srcPixels[sy * bitmap.width + sx]
            }
        }
        result.setPixels(dstPixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return result
    }

    // ── Average Frame Stack ────────────────────────────────────────────────
    private fun averageStack(frames: List<Bitmap>, w: Int, h: Int): Bitmap {
        val rSum = LongArray(w * h)
        val gSum = LongArray(w * h)
        val bSum = LongArray(w * h)

        for (frame in frames) {
            val pixels = IntArray(w * h)
            frame.getPixels(pixels, 0, w, 0, 0, w, h)
            pixels.forEachIndexed { i, px ->
                rSum[i] += (px shr 16) and 0xFF
                gSum[i] += (px shr 8) and 0xFF
                bSum[i] += px and 0xFF
            }
        }

        val n = frames.size
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val out = IntArray(w * h) { i ->
            val r = (rSum[i] / n).toInt().coerceIn(0, 255)
            val g = (gSum[i] / n).toInt().coerceIn(0, 255)
            val b = (bSum[i] / n).toInt().coerceIn(0, 255)
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        result.setPixels(out, 0, w, 0, 0, w, h)
        return result
    }

    // ── Shadow Lift + Highlight Recovery ──────────────────────────────────
    private fun postProcess(bitmap: Bitmap): Bitmap {
        val w = bitmap.width; val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val px = pixels[i]
            var r = ((px shr 16) and 0xFF).toFloat()
            var g = ((px shr 8) and 0xFF).toFloat()
            var b = (px and 0xFF).toFloat()

            // Shadow lift: boost dark areas
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            if (lum < 80f) {
                val lift = (80f - lum) / 80f * 30f
                r = (r + lift).coerceAtMost(255f)
                g = (g + lift).coerceAtMost(255f)
                b = (b + lift).coerceAtMost(255f)
            }

            // Highlight rolloff: soft-clip highlights
            r = softClip(r)
            g = softClip(g)
            b = softClip(b)

            pixels[i] = (0xFF shl 24) or (r.toInt() shl 16) or (g.toInt() shl 8) or b.toInt()
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(pixels, 0, w, 0, 0, w, h)
        return result
    }

    private fun softClip(v: Float): Float = when {
        v < 220f -> v
        else -> 220f + (v - 220f) * 0.3f
    }.coerceIn(0f, 255f)
}
