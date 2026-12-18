package com.practice.recipesapp

import androidx.room.Dao
import androidx.room.Query

@Dao
interface Dao {

    @Query("SELECT * FROM recipe")
    suspend fun getAll(): List<Recipe>

    @Query("SELECT * FROM recipe WHERE ing LIKE '%' || :ingredient || '%'")
    suspend fun findRecipesByIngredient(ingredient: String): List<Recipe>
}
