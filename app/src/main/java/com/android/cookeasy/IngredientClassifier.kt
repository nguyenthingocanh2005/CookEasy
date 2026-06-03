package com.android.cookeasy

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class IngredientClassifier(context: Context) {

    private var interpreter: Interpreter
    private val labels: List<String>

    init {

        val model = context.assets.open("ingredient_model.tflite").readBytes()

        val buffer = ByteBuffer.allocateDirect(model.size)
        buffer.order(ByteOrder.nativeOrder())
        buffer.put(model)
        buffer.rewind()

        interpreter = Interpreter(buffer)

        labels = context.assets.open("ingredient_labels.txt")
            .bufferedReader()
            .readLines()
    }

    private fun preprocess(bitmap: Bitmap): ByteBuffer {

        // FIX HARDWARE BITMAP
        val safeBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)

        val resized = Bitmap.createScaledBitmap(
            safeBitmap,
            224,
            224,
            true
        )

        val input = ByteBuffer.allocateDirect(4 * 224 * 224 * 3)
        input.order(ByteOrder.nativeOrder())

        for (y in 0 until 224) {
            for (x in 0 until 224) {

                val pixel = resized.getPixel(x, y)

                val r = ((pixel shr 16) and 0xFF).toFloat()
                val g = ((pixel shr 8) and 0xFF).toFloat()
                val b = (pixel and 0xFF).toFloat()

                // MODEL CỦA BẠN ĐANG TRAIN VỚI GIÁ TRỊ 0-255
                input.putFloat(r)
                input.putFloat(g)
                input.putFloat(b)
            }
        }

        input.rewind()
        return input
    }

    fun classifyTop3(bitmap: Bitmap): List<Pair<String, Float>> {

        val input = preprocess(bitmap)

        val output = Array(1) { FloatArray(labels.size) }

        interpreter.run(input, output)

        val probs = output[0]

        return labels.mapIndexed { index, label ->
            Pair(label, probs[index])
        }
            .sortedByDescending { it.second }
            .take(3)
    }
}