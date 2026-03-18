package com.infinilens.ai

import android.graphics.Bitmap
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * SceneDetection — EfficientNet-B3 TFLite model, 100+ scene categories.
 * Runs on every Nth preview frame to detect scene type and update UI badge.
 */
object SceneDetection {

    private const val INPUT_SIZE = 300
    private const val NUM_CLASSES = 100

    // 100 scene labels — extend this list to match your trained model
    private val LABELS = listOf(
        "Portrait", "Landscape", "Night", "Food", "Pet", "Architecture",
        "Sunset", "Beach", "Mountains", "Forest", "Snow", "Rain",
        "Action/Sports", "Macro", "Document/Text", "Sky", "Flower",
        "Vehicle", "Street", "Underwater", "Astrophotography",
        // ... fill up to 100
    ).also {
        // Pad to NUM_CLASSES
    }

    fun detectScene(bitmap: Bitmap): String {
        val interpreter = ModelLoader.getSceneInterpreter() ?: return ""

        val resized = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
        val inputBuffer = bitmapToByteBuffer(resized)

        val outputArray = Array(1) { FloatArray(NUM_CLASSES) }
        interpreter.run(inputBuffer, outputArray)

        val scores = outputArray[0]
        val topIndex = scores.indices.maxByOrNull { scores[it] } ?: return ""
        val confidence = scores[topIndex]

        return if (confidence > 0.65f && topIndex < LABELS.size) LABELS[topIndex] else ""
    }

    private fun bitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(
            4 * INPUT_SIZE * INPUT_SIZE * 3
        ).order(ByteOrder.nativeOrder())

        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        bitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        for (pixel in pixels) {
            buffer.putFloat(((pixel shr 16) and 0xFF) / 255.0f)
            buffer.putFloat(((pixel shr 8) and 0xFF) / 255.0f)
            buffer.putFloat((pixel and 0xFF) / 255.0f)
        }
        return buffer
    }
}
