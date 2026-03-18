package com.infinilens.processing

import android.content.Context
import android.graphics.Bitmap

/**
 * ColorGrading — applies 3D LUT (Look-Up Table) color grades to bitmaps.
 *
 * LUT files (.cube format) go in:  app/src/main/assets/luts/
 * Example LUTs to include:
 *   - cinematic.cube
 *   - vivid.cube
 *   - natural.cube
 *   - bw_contrast.cube
 *   - golden_hour.cube
 */
object ColorGrading {

    enum class Preset {
        NONE, CINEMATIC, VIVID, NATURAL, BW_CONTRAST, GOLDEN_HOUR,
        COOL_TONES, WARM_TONES, MATTE, FUJI_SIM, KODAK_SIM
    }

    // Cached parsed LUT data: preset -> 3D float array [r][g][b][channel]
    private val lutCache = mutableMapOf<Preset, Array<Array<Array<FloatArray>>>>()

    /**
     * Apply a color grade preset to the bitmap.
     * Returns the original bitmap if preset is NONE or LUT unavailable.
     */
    fun applyPreset(context: Context, bitmap: Bitmap, preset: Preset): Bitmap {
        if (preset == Preset.NONE) return bitmap

        val lut = getLut(context, preset) ?: return applyBuiltInGrade(bitmap, preset)

        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val size = lut.size
        val scale = (size - 1).toFloat()

        for (i in pixels.indices) {
            val px = pixels[i]
            val r = ((px shr 16) and 0xFF) / 255f
            val g = ((px shr 8) and 0xFF) / 255f
            val b = (px and 0xFF) / 255f

            // Trilinear interpolation in LUT
            val ri = (r * scale).toInt().coerceIn(0, size - 2)
            val gi = (g * scale).toInt().coerceIn(0, size - 2)
            val bi = (b * scale).toInt().coerceIn(0, size - 2)

            val rf = r * scale - ri
            val gf = g * scale - gi
            val bf = b * scale - bi

            // Sample 8 corners
            val c000 = lut[ri][gi][bi]
            val c100 = lut[ri+1][gi][bi]
            val c010 = lut[ri][gi+1][bi]
            val c110 = lut[ri+1][gi+1][bi]
            val c001 = lut[ri][gi][bi+1]
            val c101 = lut[ri+1][gi][bi+1]
            val c011 = lut[ri][gi+1][bi+1]
            val c111 = lut[ri+1][gi+1][bi+1]

            val rOut = trilinear(c000[0], c100[0], c010[0], c110[0], c001[0], c101[0], c011[0], c111[0], rf, gf, bf)
            val gOut = trilinear(c000[1], c100[1], c010[1], c110[1], c001[1], c101[1], c011[1], c111[1], rf, gf, bf)
            val bOut = trilinear(c000[2], c100[2], c010[2], c110[2], c001[2], c101[2], c011[2], c111[2], rf, gf, bf)

            pixels[i] = (0xFF shl 24) or
                ((rOut * 255).toInt().coerceIn(0,255) shl 16) or
                ((gOut * 255).toInt().coerceIn(0,255) shl 8) or
                (bOut * 255).toInt().coerceIn(0,255)
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(pixels, 0, w, 0, 0, w, h)
        return result
    }

    private fun trilinear(
        v000: Float, v100: Float, v010: Float, v110: Float,
        v001: Float, v101: Float, v011: Float, v111: Float,
        x: Float, y: Float, z: Float
    ): Float {
        val v00 = v000 * (1 - x) + v100 * x
        val v01 = v001 * (1 - x) + v101 * x
        val v10 = v010 * (1 - x) + v110 * x
        val v11 = v011 * (1 - x) + v111 * x
        val v0 = v00 * (1 - y) + v10 * y
        val v1 = v01 * (1 - y) + v11 * y
        return v0 * (1 - z) + v1 * z
    }

    /**
     * Parse a .cube LUT file from assets.
     */
    private fun getLut(context: Context, preset: Preset): Array<Array<Array<FloatArray>>>? {
        if (lutCache.containsKey(preset)) return lutCache[preset]

        val filename = when (preset) {
            Preset.CINEMATIC    -> "luts/cinematic.cube"
            Preset.VIVID        -> "luts/vivid.cube"
            Preset.NATURAL      -> "luts/natural.cube"
            Preset.BW_CONTRAST  -> "luts/bw_contrast.cube"
            Preset.GOLDEN_HOUR  -> "luts/golden_hour.cube"
            else -> return null
        }

        return try {
            val lines = context.assets.open(filename).bufferedReader().readLines()
            var size = 33
            val entries = mutableListOf<FloatArray>()

            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.startsWith("LUT_3D_SIZE")) {
                    size = trimmed.split(" ").last().toInt()
                    continue
                }
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("TITLE")) continue
                val parts = trimmed.split(" ").mapNotNull { it.toFloatOrNull() }
                if (parts.size == 3) entries += floatArrayOf(parts[0], parts[1], parts[2])
            }

            val lut = Array(size) { Array(size) { Array(size) { FloatArray(3) } } }
            var idx = 0
            for (bi in 0 until size)
                for (gi in 0 until size)
                    for (ri in 0 until size) {
                        if (idx < entries.size) lut[ri][gi][bi] = entries[idx++]
                    }

            lutCache[preset] = lut
            lut
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Built-in software grades when no .cube file is present.
     */
    private fun applyBuiltInGrade(bitmap: Bitmap, preset: Preset): Bitmap {
        val w = bitmap.width; val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val px = pixels[i]
            var r = ((px shr 16) and 0xFF).toFloat()
            var g = ((px shr 8) and 0xFF).toFloat()
            var b = (px and 0xFF).toFloat()

            when (preset) {
                Preset.WARM_TONES  -> { r = (r * 1.1f).coerceAtMost(255f); b = (b * 0.9f) }
                Preset.COOL_TONES  -> { b = (b * 1.1f).coerceAtMost(255f); r = (r * 0.9f) }
                Preset.VIVID       -> { r = (r * 1.15f).coerceAtMost(255f); g = (g * 1.1f).coerceAtMost(255f); b = (b * 1.15f).coerceAtMost(255f) }
                Preset.MATTE       -> { r = r * 0.85f + 20; g = g * 0.85f + 20; b = b * 0.85f + 20 }
                Preset.BW_CONTRAST -> { val lum = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0f, 255f); r = lum; g = lum; b = lum }
                else -> {}
            }

            pixels[i] = (0xFF shl 24) or (r.toInt().coerceIn(0,255) shl 16) or (g.toInt().coerceIn(0,255) shl 8) or b.toInt().coerceIn(0,255)
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(pixels, 0, w, 0, 0, w, h)
        return result
    }
}
