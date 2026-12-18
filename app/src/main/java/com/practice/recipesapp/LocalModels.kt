package com.practice.recipesapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

internal object LocalModels {
    // Zero-based indices in produce.tflite's embedded COCO labelmap.txt.
    private val produceLabels = mapOf(
        51 to "banana", 52 to "apple", 54 to "orange", 55 to "broccoli", 56 to "carrot"
    )

    private fun open(context: Context, asset: String): Interpreter {
        val model = context.assets.openFd(asset).use { fd ->
            fd.createInputStream().channel.use {
                it.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }
        }
        return Interpreter(model, Interpreter.Options().setNumThreads(2))
    }

    private fun pixels(photo: Bitmap, size: Int): ByteBuffer {
        val resized = Bitmap.createScaledBitmap(photo, size, size, true)
        val colors = IntArray(size * size)
        resized.getPixels(colors, 0, size, 0, 0, size, size)
        if (resized !== photo) resized.recycle()
        val buffer = ByteBuffer.allocateDirect(colors.size * 3).order(ByteOrder.nativeOrder())
        colors.forEach {
            buffer.put(Color.red(it).toByte())
            buffer.put(Color.green(it).toByte())
            buffer.put(Color.blue(it).toByte())
        }
        buffer.rewind()
        return buffer
    }

    fun closeUp(context: Context, photo: Bitmap): List<String> {
        val labels = context.assets.open("labels.txt").bufferedReader().useLines { lines ->
            lines.map { it.substringAfter(' ').trim() }.toList()
        }
        open(context, "model.tflite").use { model ->
            val scores = ByteArray(labels.size)
            model.run(pixels(photo, 224), arrayOf(scores))
            val params = model.getOutputTensor(0).quantizationParams()
            val best = scores.indices.maxBy { scores[it].toInt() and 255 }
            val confidence = ((scores[best].toInt() and 255) - params.zeroPoint) * params.scale
            return if (confidence >= 0.8f) listOf(labels[best]) else emptyList()
        }
    }

    fun produce(context: Context, photo: Bitmap): List<IngredientDetector.Hit> {
        open(context, "produce.tflite").use { model ->
            val count = model.getOutputTensor(0).shape()[1]
            val boxes = Array(count) { FloatArray(4) }
            val classes = FloatArray(count)
            val scores = FloatArray(count)
            val total = FloatArray(1)
            val outputs = mutableMapOf<Int, Any>(
                0 to arrayOf(boxes), 1 to arrayOf(classes), 2 to arrayOf(scores), 3 to total
            )
            val hits = mutableListOf<IngredientDetector.Hit>()
            // Preserve object proportions and try a mirrored view for partial occlusions.
            val side = maxOf(photo.width, photo.height).toFloat()
            val dx = (side - photo.width) / 2
            val dy = (side - photo.height) / 2
            val input = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
            for (flip in listOf(false, true)) {
                Canvas(input).apply {
                    drawColor(Color.GRAY)
                    scale(320 / side, 320 / side)
                    if (flip) scale(-1f, 1f, side / 2, side / 2)
                    drawBitmap(photo, dx, dy, Paint(Paint.FILTER_BITMAP_FLAG))
                }
                model.runForMultipleInputsOutputs(arrayOf(pixels(input, 320)), outputs)
                for (i in 0 until total[0].toInt().coerceAtMost(count)) {
                    val name = produceLabels[classes[i].toInt()] ?: continue
                    if (scores[i] < 0.35f) continue
                    val (top, left, bottom, right) = boxes[i]
                    val box = RectF((if (flip) 1 - right else left) * side - dx, top * side - dy,
                        (if (flip) 1 - left else right) * side - dx, bottom * side - dy)
                    if (box.intersect(0f, 0f, photo.width.toFloat(), photo.height.toFloat())) {
                        hits.add(IngredientDetector.Hit(name, scores[i], box))
                    }
                }
            }
            return hits
        }
    }
}
