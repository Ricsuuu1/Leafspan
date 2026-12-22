package com.leafspan.app.data

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Runs assets/plant.tflite on the phone. Needs assets/labels.txt (one class per line,
 * in the same order the model was trained).
 *
 * The model has its own rescaling layer, so pixels are fed as raw 0-255 values.
 */
class TfliteLeafClassifier(context: Context) : LeafClassifier {

    private val labels: List<String> = try {
        context.assets.open(LABELS_FILE)
            .bufferedReader().readLines().map { it.trim() }.filter { it.isNotEmpty() }
    } catch (e: Exception) {
        emptyList() // no labels.txt: results show as "Class 0", "Class 1", ...
    }

    private val interpreter: Interpreter

    init {
        val bytes = context.assets.open(MODEL_FILE).use { it.readBytes() }
        val model = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        model.put(bytes)
        model.rewind()
        interpreter = Interpreter(model)
    }

    override fun classify(input: Bitmap): ScanResult {
        val size = MODEL_INPUT_SIZE
        val pixels = IntArray(size * size)
        Bitmap.createScaledBitmap(input, size, size, true).getPixels(pixels, 0, size, 0, 0, size, size)

        val buffer = ByteBuffer.allocateDirect(size * size * 3 * 4).order(ByteOrder.nativeOrder())
        for (p in pixels) {
            buffer.putFloat(((p shr 16) and 0xFF).toFloat()) // R
            buffer.putFloat(((p shr 8) and 0xFF).toFloat())  // G
            buffer.putFloat((p and 0xFF).toFloat())          // B
        }
        buffer.rewind()

        val classCount = interpreter.getOutputTensor(0).shape()[1]
        val output = Array(1) { FloatArray(classCount) }
        interpreter.run(buffer, output)

        val scores = output[0]
        val best = scores.indices.maxByOrNull { scores[it] } ?: 0
        val percent = (scores[best] * 100f).toInt().coerceIn(0, 100)
        val raw = labels.getOrNull(best) ?: "Class $best"
        return toResult(raw, percent)
    }

    /** Turns a label such as "Guava___anthracnose" into what the result screen shows. */
    private fun toResult(raw: String, percent: Int): ScanResult {
        val lower = raw.lowercase()
        if ("not_supported" in lower || "not supported" in lower || "unsupported" in lower || "background" in lower) {
            // Shown as "not recognized" by ResultScreen because confidence is 0
            return ScanResult(plant = "Unknown plant", label = "Not supported", confidencePercent = 0, severity = "None")
        }
        val parts = raw.split("___", limit = 2)
        val plant = if (parts.size == 2) pretty(parts[0]) else "Plant"
        val condition = pretty(if (parts.size == 2) parts[1] else raw)
        val healthy = "healthy" in lower
        return ScanResult(
            plant = plant,
            label = condition,
            confidencePercent = percent,
            severity = if (healthy) "None" else "Needs attention",
            isHealthy = healthy,
        )
    }

    private fun pretty(text: String): String =
        text.replace('_', ' ').trim().split(' ').filter { it.isNotEmpty() }
            .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }

    companion object {
        const val MODEL_FILE = "plant.tflite"
        const val LABELS_FILE = "labels.txt"
    }
}
