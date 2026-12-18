package com.practice.recipesapp

internal object IngredientMatcher {
    private val groups = listOf(
        "garlic|bawang putih", "onion|onions|bawang besar", "shallot|shallots|bawang merah",
        "egg|eggs|telur", "ginger|halia", "chilli|chili|chillies|chilies|cili",
        "green chilli|green chili|green chillies|cili hijau",
        "bird's eye chilli|cili padi|chilli padi|bird's eye chili",
        "rice|nasi|beras", "rice vermicelli|bihun", "rice noodles|mi beras",
        "noodles|noodle|mee|mi", "chicken|ayam", "shrimp|prawns|udang|prawn",
        "meat|daging", "anchovies|ikan bilis", "coconut milk|santan", "milk|susu",
        "water spinach|kangkung", "potato|potatoes|ubi kentang|kentang",
        "sweet potato|sweet potatoes|ubi keledek", "carrot|carrots|lobak merah",
        "cucumber|cucumbers|timun", "cabbage|kubis|kobis", "tomato|tomatoes",
        "mushroom|mushrooms|cendawan", "eggplant|brinjal|terung", "bell pepper|capsicum",
        "apple|apples|epal", "banana|bananas|pisang", "blueberry|blueberries",
        "strawberry|strawberries|strawberi", "lemon|lemons", "cheese|keju",
        "orange|oranges|oren", "broccoli|brokoli",
        "green beans|kacang buncis", "bread|roti", "butter|mentega", "flour|tepung",
        "corn|jagung", "chocolate|coklat", "cream|krim", "fish|ikan", "lemongrass|serai"
    )
    private val aliases = groups.flatMap { group ->
        group.split('|').map { it to group.substringBefore('|') }
    }.toMap()
    private val words = Regex("""[^\p{L}\p{N}']+""")
    private fun clean(s: String) = words.replace(s.lowercase().replace('’', '\''), " ").trim()
    fun canonical(s: String): String = clean(s).let { aliases[it] ?: it }

    // Match longer terms first so "bawang putih" and "coconut milk" stay intact.
    private val phrases = Regex(
        """\b(?:""" + aliases.keys.sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) } + """)\b"""
    )

    fun matchCount(ingredients: String, selected: Set<String>): Int {
        val lines = ingredients.lineSequence().map { clean(it) }.toList()
        val found = lines.flatMap { line ->
            phrases.findAll(line).map { canonical(it.value) }
        }.toMutableSet()
        if ("green chilli" in found || "bird's eye chilli" in found) found.add("chilli")
        return selected.count { name ->
            name in found || (name !in aliases && lines.any { " $it ".contains(" $name ") })
        }
    }
}
