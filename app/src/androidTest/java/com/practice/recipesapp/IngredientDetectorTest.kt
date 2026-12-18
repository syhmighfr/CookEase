package com.practice.recipesapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class IngredientDetectorTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun blankImageGivesNoIngredients() {
        val photo = Bitmap.createBitmap(480, 320, Bitmap.Config.ARGB_8888)
        assertTrue(IngredientDetector.detect(context, photo).isEmpty())
    }

    @Test fun originalClassifierRuns() {
        val photo = Bitmap.createBitmap(320, 480, Bitmap.Config.ARGB_8888)
        assertTrue(LocalModels.closeUp(context, photo).size <= 1)
    }

    // Optional local fixtures in the debug app's external files directory.
    @Test fun singleItem() = checkPhoto("scan-single.jpg", setOf("banana"))
    @Test fun mixedItems() = checkPhoto("scan-mixed.jpg", setOf("banana", "apple"))
    @Test fun separateItems() = checkPhoto("scan-apart.jpg", setOf("banana", "apple"))

    private fun checkPhoto(filename: String, expected: Set<String>) {
        val file = File(context.getExternalFilesDir(null), filename)
        assumeTrue(file.exists())
        val bitmap = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
            inSampleSize = if (expected.size == 1) 4 else 1
        })
        val hits = IngredientDetector.detect(context, bitmap)
        assertTrue("Expected $expected, got $hits", hits.map { it.name }.toSet() == expected)
    }
}
