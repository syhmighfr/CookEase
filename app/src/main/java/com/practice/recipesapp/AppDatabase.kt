package com.practice.recipesapp

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray
import java.security.MessageDigest

@Database(entities = [Recipe::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun getDao(): Dao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            val app = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(app, AppDatabase::class.java, "db_name")
                    .createFromAsset("recipe.db")
                    .addMigrations(recipeMigration(app))
                    .build()
                    .also { instance = it }
            }
        }

        internal fun recipeMigration(context: Context) = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val fixes = context.assets.open("recipes-v3.json").bufferedReader().use {
                    JSONArray(it.readText())
                }
                for (i in 0 until fixes.length()) {
                    val fix = fixes.getJSONObject(i)
                    val key = arrayOf<Any>(fix.getInt("id"), fix.getString("title"))
                    // Only replace the original bundled text. Keep local edits and custom rows.
                    val hash = db.query(
                        "SELECT ing, des FROM recipe WHERE uid = ? AND tittle = ?", key
                    ).use { cursor ->
                        if (!cursor.moveToFirst()) null
                        else fingerprint(cursor.getString(0), cursor.getString(1))
                    }
                    if (hash != fix.getString("originalHash")) continue

                    val ingredients = fix.getJSONArray("ingredients")
                    val steps = fix.getJSONArray("steps")
                    val ing = buildString {
                        append(fix.getString("duration"))
                        for (j in 0 until ingredients.length()) append("\n").append(ingredients.getString(j))
                    }
                    val des = (0 until steps.length()).joinToString("\n") { j ->
                        "Step ${j + 1}\n${steps.getString(j)}"
                    }
                    db.execSQL(
                        """UPDATE recipe SET ing = ?, des = ?,
                            category = CASE WHEN category = ? THEN ? ELSE category END
                            WHERE uid = ? AND tittle = ?""",
                        arrayOf(ing, des, fix.optString("oldCategory"), fix.optString("category"), *key)
                    )
                }
            }
        }

        private fun fingerprint(ingredients: String, steps: String): String {
            val bytes = "$ingredients\u0000$steps".toByteArray()
            return MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
        }
    }
}
