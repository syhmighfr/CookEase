package com.practice.recipesapp

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeMigrationTest {
    @Test
    fun updatesBundledTextButKeepsManualEdits() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val room = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val db = room.openHelper.writableDatabase
            val insert = "INSERT INTO recipe(uid, tittle, ing, des, category, img) VALUES(?,?,?,?,?,?)"
            db.execSQL(insert, arrayOf(
                11, "Limau Ais",
                "40 mins\r\nINGREDIENTS\r\n4 c. orange juice\r\n4 c. lemon-lime seltzer\r\n2 oranges\r\n2 Limes",
                "DIRECTIONS\r\nSTEP 1\r\nIn large pitcher, stir together orange juice, lemon-lime seltzer, sliced oranges, and sliced limes. Refrigerate at least 30 minutes. Serve over ice.",
                "Drinks", "my-photo"
            ))
            db.execSQL(insert, arrayOf(1, "Nasi Lemak", "custom rice", "my method", "Popular", ""))
            AppDatabase.recipeMigration(context).migrate(db)
            db.query("SELECT ing, des, img FROM recipe ORDER BY uid").use {
                assertEquals(2, it.count)
                assertTrue(it.moveToFirst())
                assertEquals("custom rice", it.getString(0))
                assertEquals("my method", it.getString(1))
                assertTrue(it.moveToNext())
                assertTrue(it.getString(0).contains("calamansi"))
                assertTrue(it.getString(1).contains("syrup"))
                assertEquals("my-photo", it.getString(2))
            }
        } finally {
            room.close()
        }
    }
}
