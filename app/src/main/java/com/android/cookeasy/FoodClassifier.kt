package com.android.cookeasy.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp

class FoodClassifier(context: Context) {

    private var interpreter: Interpreter
    private val labels: List<String>

    init {
        val model = context.assets.open("food_model.tflite").readBytes()

        val buffer = ByteBuffer.allocateDirect(model.size)
        buffer.order(ByteOrder.nativeOrder())
        buffer.put(model)
        buffer.rewind()

        val options = Interpreter.Options()
        options.setUseXNNPACK(true)

        interpreter = Interpreter(buffer, options)

        // 🔥 LOG SHAPE MODEL
        val inputShape = interpreter.getInputTensor(0).shape()
        val outputShape = interpreter.getOutputTensor(0).shape()

        Log.d("MODEL", "inputShape=${inputShape.contentToString()}")
        Log.d("MODEL", "outputShape=${outputShape.contentToString()}")

        labels = context.assets.open("food_labels.txt")
            .bufferedReader()
            .readLines()
    }

    // =====================================================
    // PREPROCESS
    // =====================================================
    private fun preprocess(bitmap: Bitmap): ByteBuffer {

        val resized = Bitmap.createScaledBitmap(bitmap, 224, 224, true)

        val input = ByteBuffer.allocateDirect(4 * 224 * 224 * 3)
        input.order(ByteOrder.nativeOrder())

        for (y in 0 until 224) {
            for (x in 0 until 224) {

                val pixel = resized.getPixel(x, y)

                val r = (pixel shr 16 and 0xFF).toFloat()
                val g = (pixel shr 8 and 0xFF).toFloat()
                val b = (pixel and 0xFF).toFloat()

                // 🔥 LOG 1 PIXEL
                if (x == 0 && y == 0) {
                    Log.d("PIXEL", "r=$r g=$g b=$b")
                }

                input.putFloat(r)
                input.putFloat(g)
                input.putFloat(b)
            }
        }

        // =====================================================
        // 🔥 LOG RANGE INPUT
        // =====================================================
        input.rewind()

        var min = Float.MAX_VALUE
        var max = Float.MIN_VALUE

        for (i in 0 until 1000) {
            val v = input.float
            if (v < min) min = v
            if (v > max) max = v
        }

        Log.d("INPUT_RANGE", "min=$min max=$max")

        input.rewind()
        return input
    }

    // =====================================================
    // SOFTMAX
    // =====================================================
    private fun softmax(logits: FloatArray): FloatArray {
        val max = logits.maxOrNull() ?: 0f
        val exps = logits.map { exp((it - max).toDouble()).toFloat() }
        val sum = exps.sum()
        return exps.map { it / sum }.toFloatArray()
    }

    // =====================================================
    // TOP 1
    // =====================================================
//    fun classify(bitmap: Bitmap): Pair<String, Float> {
//
//        val input = preprocess(bitmap)
//
//        val output = Array(1) { FloatArray(labels.size) }
//
//        interpreter.run(input, output)
//
//        val probs = softmax(output[0])
//
//        // 🔥 DEBUG OUTPUT
//        for (i in 0 until minOf(10, probs.size)) {
//            Log.d("AI_DEBUG", "prob[$i] = ${probs[i]}")
//        }
//
//        val maxIndex = probs.indices.maxByOrNull { probs[it] } ?: 0
//
//        Log.d("RESULT", "Top1 = ${labels[maxIndex]} (${probs[maxIndex]})")
//
//        return Pair(labels[maxIndex], probs[maxIndex])
//    }

    // =====================================================
    // TOP 3
    // =====================================================
    fun classifyTop3(bitmap: Bitmap): List<Pair<String, Float>> {

        val input = preprocess(bitmap)

        val output = Array(1) { FloatArray(labels.size) }

        interpreter.run(input, output)

//        val probs = softmax(output[0])
        val probs = output[0]

        val results = labels.mapIndexed { index, label ->
            Pair(label, probs[index])
        }

        val top3 = results
            .sortedByDescending { it.second }
            .take(3)

        Log.d("RESULT", "Top3 = $top3")

        return top3
    }

    fun close() {
        interpreter.close()
    }
}