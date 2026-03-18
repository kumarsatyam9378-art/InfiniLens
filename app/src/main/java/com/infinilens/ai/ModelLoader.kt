package com.infinilens.ai

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * ModelLoader — singleton that loads and caches all TFLite models.
 *
 * Models to place in app/src/main/assets/models/:
 *   - super_resolution.tflite  (ESRGAN 4x)
 *   - scene_detection.tflite   (EfficientNet-B3, 100 classes)
 *   - segmentation.tflite      (DeepLabV3+, portrait/object)
 *   - noise_reduction.tflite   (DnCNN)
 */
object ModelLoader {

    private var superResInterpreter: Interpreter? = null
    private var sceneInterpreter: Interpreter? = null
    private var segmentInterpreter: Interpreter? = null
    private var denoiseInterpreter: Interpreter? = null

    fun initialize(context: Context) {
        val options = Interpreter.Options().apply {
            try {
                addDelegate(GpuDelegate())
            } catch (e: Exception) {
                // GPU not available, fall back to CPU
                setNumThreads(4)
            }
        }

        try { superResInterpreter = Interpreter(loadModelFile(context, "models/super_resolution.tflite"), options) } catch (_: Exception) {}
        try { sceneInterpreter   = Interpreter(loadModelFile(context, "models/scene_detection.tflite"), options)  } catch (_: Exception) {}
        try { segmentInterpreter = Interpreter(loadModelFile(context, "models/segmentation.tflite"), options)     } catch (_: Exception) {}
        try { denoiseInterpreter = Interpreter(loadModelFile(context, "models/noise_reduction.tflite"), options)  } catch (_: Exception) {}
    }

    private fun loadModelFile(context: Context, assetPath: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(assetPath)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        return inputStream.channel.map(
            FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength
        )
    }

    fun getSuperResInterpreter(): Interpreter? = superResInterpreter
    fun getSceneInterpreter(): Interpreter? = sceneInterpreter
    fun getSegmentInterpreter(): Interpreter? = segmentInterpreter
    fun getDenoiseInterpreter(): Interpreter? = denoiseInterpreter

    fun close() {
        superResInterpreter?.close()
        sceneInterpreter?.close()
        segmentInterpreter?.close()
        denoiseInterpreter?.close()
    }
}
