package com.practice.recipesapp

import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientMatcherTest {
    @Test fun bilingualAndDistinct() {
        val names = listOf(" Telur ", "eggs", "Bawang Putih", "cili padi")
            .map(IngredientMatcher::canonical).toSet()
        assertEquals(3, names.size)
        assertEquals(3, IngredientMatcher.matchCount("1 egg\n2 garlic cloves\n5 biji cili padi", names))
        assertEquals(1, IngredientMatcher.matchCount("1 biji telur", names))
    }

    @Test fun noSubstringOrCompoundMatches() {
        assertEquals(0, IngredientMatcher.matchCount(
            "eggplant\ncoconut milk\nsweet potatoes\n1 cup rice noodles\nikan bilis",
            setOf("egg", "milk", "potato", "rice", "fish")
        ))
        assertEquals(1, IngredientMatcher.matchCount("1 cup chopped pandan", setOf("pandan")))
    }
}
