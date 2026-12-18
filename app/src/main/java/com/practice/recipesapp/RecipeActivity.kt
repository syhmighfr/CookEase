package com.practice.recipesapp

import android.content.res.ColorStateList
import android.graphics.Paint
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.tabs.TabLayout
import com.practice.recipesapp.databinding.ActivityRecipeBinding
import kotlin.math.roundToInt

class RecipeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRecipeBinding
    private val checked = mutableSetOf<Int>()
    private var ingredientCount = 0
    private val green by lazy { ContextCompat.getColor(this, R.color.auth_green) }
    private val Int.dp get() = (this * resources.displayMetrics.density).roundToInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecipeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        savedInstanceState?.getIntArray("checked")?.let { checked.addAll(it.toList()) }
        binding.titleText.text = intent.getStringExtra("tittle")
        binding.backBtn.setOnClickListener { finish() }
        showPhoto(savedInstanceState?.getBoolean("fit") == true)
        binding.fullScreen.setOnClickListener {
            showPhoto(binding.itemImg.scaleType == ImageView.ScaleType.CENTER_CROP)
        }

        bindIngredients(intent.getStringExtra("ing").orEmpty())
        bindSteps(intent.getStringExtra("des").orEmpty())
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = showTab(tab.position)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        val selected = savedInstanceState?.getInt("tab") ?: 0
        binding.tabs.getTabAt(selected)?.select()
        showTab(selected)
    }

    private fun showPhoto(fit: Boolean) {
        binding.itemImg.scaleType = if (fit) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
        binding.fullScreen.contentDescription = getString(if (fit) R.string.recipe_crop else R.string.recipe_fit)
        Glide.with(this).load(intent.getStringExtra("img")).into(binding.itemImg)
    }

    private fun showTab(position: Int) {
        binding.ingredients.isVisible = position == 0
        binding.steps.isVisible = position == 1
        binding.summary.isVisible = position == 0
    }

    private fun bindIngredients(raw: String) {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val duration = lines.firstOrNull()?.takeIf {
            it.contains(Regex("""(?i)^(duration|time|cooking time)\s*:|\d\s*(min|hour|hr)"""))
        }
        binding.time.isVisible = duration != null
        if (duration != null) {
            binding.time.text = getString(R.string.recipe_duration, duration.substringAfter(':').trim())
        }
        val items = lines.drop(if (duration == null) 0 else 1)
            .filterNot { it.trimEnd(':').equals("ingredients", ignoreCase = true) }
        ingredientCount = items.size
        items.forEachIndexed { index, item ->
            val box = MaterialCheckBox(this).apply {
                text = item
                textSize = 16f
                minHeight = 52.dp
                setPaddingRelative(10.dp, 8.dp, 0, 8.dp)
                buttonTintList = ColorStateList.valueOf(green)
                isChecked = index in checked
            }
            updateItem(box)
            box.addOnCheckedStateChangedListener { _, _ ->
                if (box.isChecked) checked.add(index) else checked.remove(index)
                updateItem(box)
                updateProgress()
            }
            binding.ingredients.addView(box)
        }
        updateProgress()
    }

    private fun updateItem(box: MaterialCheckBox) {
        box.paintFlags = if (box.isChecked) box.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            else box.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        box.setTextColor(if (box.isChecked) green else 0xFF142F27.toInt())
    }

    private fun updateProgress() {
        binding.summary.text = if (ingredientCount == 0) getString(R.string.recipe_empty)
            else getString(R.string.recipe_progress, checked.size, ingredientCount)
    }

    private fun bindSteps(raw: String) {
        // Recipes use both standalone "Step 1" headings and inline "1)" prefixes.
        val marker = Regex("""(?im)^[ \t]*(?:step[ \t]+\d+\b[.:)]?|\d+[)]|\d+\.(?!\d))[ \t]*""")
        val instructions = raw.replace("\r\n", "\n").trim()
            .replaceFirst(Regex("""(?i)^instructions\s*:\s*"""), "")
        val parts = if (marker.containsMatchIn(instructions)) marker.split(instructions)
            else instructions.lines()
        val steps = parts.map { it.trim() }.filter { it.isNotEmpty() }
        if (steps.isEmpty()) {
            binding.steps.addView(stepText(getString(R.string.recipe_no_steps)))
        }
        steps.forEachIndexed { index, instruction ->
            binding.steps.addView(stepText(getString(R.string.recipe_step, index + 1)).apply {
                setTextColor(green)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 20.dp, 0, 6.dp)
            })
            binding.steps.addView(stepText(instruction))
        }
    }

    private fun stepText(value: String) = TextView(this).apply {
        text = value
        textSize = 16f
        setTextColor(0xFF142F27.toInt())
        setLineSpacing(4.dp.toFloat(), 1f)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray("checked", checked.toIntArray())
        outState.putInt("tab", binding.tabs.selectedTabPosition)
        outState.putBoolean("fit", binding.itemImg.scaleType == ImageView.ScaleType.FIT_CENTER)
    }
}
