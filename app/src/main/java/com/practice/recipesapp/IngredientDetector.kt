package com.practice.recipesapp

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.nio.FloatBuffer
import kotlin.math.min

// Model provenance, label order and redistribution terms are in SCANNER.md.
internal object IngredientDetector {
    private const val SIZE = 640
    private const val AREA = SIZE * SIZE
    private val labels = listOf(
        "apple", "banana", "blueberry", "bread", "eggplant", "butter", "cabbage",
        "bell pepper", "carrot", "cheese", "chicken", "chocolate", "corn", "cucumber",
        "egg", "flour", "cream", "ginger", "green beans", "green chilli", "leafy greens",
        "lemon", "meat", "milk", "mushroom", "potato", "shrimp", "strawberry",
        "sweet potato", "tomato"
    )

    data class Hit(val name: String, val score: Float, val box: RectF)

    fun detect(context: Context, photo: Bitmap): List<Hit> {
        // Preserve the aspect ratio with the same grey padding used during training.
        val scale = min(SIZE.toFloat() / photo.width, SIZE.toFloat() / photo.height)
        val dx = (SIZE - photo.width * scale) / 2
        val dy = (SIZE - photo.height * scale) / 2
        val input = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        Canvas(input).apply {
            drawColor(Color.rgb(114, 114, 114))
            drawBitmap(photo, null, RectF(dx, dy, SIZE - dx, SIZE - dy), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val pixels = IntArray(AREA)
        input.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        input.recycle()
        val rgb = FloatArray(3 * AREA)
        pixels.forEachIndexed { i, pixel ->
            rgb[i] = Color.red(pixel) / 255f
            rgb[i + AREA] = Color.green(pixel) / 255f
            rgb[i + AREA * 2] = Color.blue(pixel) / 255f
        }

        val env = OrtEnvironment.getEnvironment()
        val model = context.assets.open("ingredients.onnx").use { it.readBytes() }
        OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(2)
            env.createSession(model, options).use { session ->
                val shape = longArrayOf(1, 3, SIZE.toLong(), SIZE.toLong())
                OnnxTensor.createTensor(env, FloatBuffer.wrap(rgb), shape).use { tensor ->
                    session.run(mapOf(session.inputNames.single() to tensor)).use { result ->
                        @Suppress("UNCHECKED_CAST")
                        val rows = (result[0].value as Array<Array<FloatArray>>).single()
                        check(rows.size == labels.size + 4)
                        val hits = mutableListOf<Hit>()
                        for (i in rows[0].indices) {
                            var best = 4
                            for (c in 5 until rows.size) if (rows[c][i] > rows[best][i]) best = c
                            val score = rows[best][i]
                            if (score < 0.5f) continue
                            val x = (rows[0][i] - dx) / scale
                            val y = (rows[1][i] - dy) / scale
                            val w = rows[2][i] / (2 * scale)
                            val h = rows[3][i] / (2 * scale)
                            val box = RectF(x - w, y - h, x + w, y + h)
                            if (box.intersect(0f, 0f, photo.width.toFloat(), photo.height.toFloat())) {
                                hits.add(Hit(labels[best - 4], score, box))
                            }
                        }
                        // Prefer the specialist produce model when both identify the same area.
                        val produce = LocalModels.produce(context, photo)
                        val other = hits.filter { candidate ->
                            produce.none { overlap(it.box, candidate.box) > 0.45f }
                        }
                        return suppressDuplicates(produce + other)
                    }
                }
            }
        }
    }

    private fun suppressDuplicates(hits: List<Hit>): List<Hit> {
        val kept = mutableListOf<Hit>()
        for (hit in hits.sortedByDescending { it.score }) {
            if (kept.none { it.name == hit.name && overlap(it.box, hit.box) > 0.5f }) kept.add(hit)
            if (kept.size == 40) break
        }
        return kept
    }

    private fun overlap(a: RectF, b: RectF): Float {
        val common = RectF(a)
        if (!common.intersect(b)) return 0f
        val area = common.width() * common.height()
        return area / (a.width() * a.height() + b.width() * b.height() - area)
    }
}
