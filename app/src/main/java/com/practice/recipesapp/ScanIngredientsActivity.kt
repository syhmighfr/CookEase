package com.practice.recipesapp

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.practice.recipesapp.databinding.ActivityScanIngredientsBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ScanIngredientsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityScanIngredientsBinding
    private val selected = linkedSetOf<String>()
    private var search: Job? = null
    private var activeUri: Uri? = null

    private fun cameraUri(): Uri {
        val folder = File(cacheDir, "scans").apply { mkdirs() }
        return FileProvider.getUriForFile(this, "$packageName.provider", File(folder, "capture.jpg"))
    }

    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) scan(cameraUri())
    }

    private val gallery = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { scan(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanIngredientsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.backBtn.setOnClickListener { finish() }
        binding.camera.setOnClickListener {
            try {
                camera.launch(cameraUri())
            } catch (_: RuntimeException) {
                binding.status.setText(R.string.scan_missing_camera)
            }
        }
        binding.gallery.setOnClickListener { gallery.launch("image/*") }
        binding.add.setOnClickListener { addManual() }
        binding.manual.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) addManual()
            false
        }
        binding.find.setOnClickListener { findRecipes() }
        savedInstanceState?.getStringArrayList("selected")?.forEach(::addIngredient)
        savedInstanceState?.getString("pending")?.let {
            binding.closeUp.isChecked = savedInstanceState.getBoolean("closeUp")
            scan(Uri.parse(it))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList("selected", ArrayList(selected))
        outState.putString("pending", activeUri?.toString())
        outState.putBoolean("closeUp", binding.closeUp.isChecked)
    }

    private fun scan(uri: Uri) {
        val closeUp = binding.closeUp.isChecked
        activeUri = uri
        setBusy(true)
        binding.preview.setImageDrawable(null)
        binding.photoHint.isVisible = false
        binding.status.setText(R.string.scan_busy)
        lifecycleScope.launch {
            try {
                val (preview, suggestions) = withContext(Dispatchers.IO) {
                    val glide = Glide.with(applicationContext)
                    val request = glide.asBitmap().load(uri).disallowHardwareConfig()
                        .diskCacheStrategy(DiskCacheStrategy.NONE).skipMemoryCache(true)
                        .fitCenter().submit(1280, 1280)
                    val photo = try {
                        request.get().copy(Bitmap.Config.ARGB_8888, true)
                    } finally {
                        glide.clear(request)
                    }
                    val names = if (closeUp) LocalModels.closeUp(applicationContext, photo) else {
                        val hits = IngredientDetector.detect(applicationContext, photo)
                        val canvas = Canvas(photo)
                        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(255, 220, 85)
                            style = Paint.Style.STROKE
                            strokeWidth = photo.width / 150f
                        }
                        hits.forEach { canvas.drawRect(it.box, outline) }
                        hits.map { it.name }.distinct()
                    }
                    photo to names
                }
                binding.preview.setImageBitmap(preview)
                suggestions.forEach(::addIngredient)
                binding.status.text = if (suggestions.isEmpty()) getString(R.string.scan_none)
                    else getString(R.string.scan_review, suggestions.joinToString(", "))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showScanError()
            } catch (_: LinkageError) {
                showScanError()
            } finally {
                activeUri = null
                setBusy(false)
            }
        }
    }

    private fun showScanError() {
        binding.photoHint.isVisible = true
        binding.status.setText(R.string.scan_failed)
    }

    private fun setBusy(busy: Boolean) {
        binding.busy.isVisible = busy
        binding.camera.isEnabled = !busy
        binding.gallery.isEnabled = !busy
        binding.closeUp.isEnabled = !busy
        binding.find.isEnabled = !busy
    }

    private fun addManual() {
        binding.manual.text.toString().split(',').forEach(::addIngredient)
        binding.manual.text.clear()
    }

    private fun addIngredient(raw: String) {
        val name = IngredientMatcher.canonical(raw)
        if (name.isBlank() || !selected.add(name)) return
        clearResults()
        val chip = Chip(this).apply {
            text = name
            isCloseIconVisible = true
            setOnCloseIconClickListener {
                selected.remove(name)
                binding.chips.removeView(this)
                clearResults()
            }
        }
        binding.chips.addView(chip)
    }

    private fun clearResults() {
        search?.cancel()
        binding.results.removeAllViews()
    }

    private fun findRecipes() {
        addManual()
        clearResults()
        val items = selected.toSet()
        if (items.isEmpty()) {
            binding.manual.error = getString(R.string.scan_empty)
            return
        }
        search = lifecycleScope.launch {
            val recipes = AppDatabase.getDatabase(applicationContext).getDao().getAll()
            val matches = withContext(Dispatchers.Default) {
                recipes.map { it to IngredientMatcher.matchCount(it.ing, items) }
                    .filter { it.second > 0 }.sortedByDescending { it.second }
            }
            if (matches.isEmpty()) {
                Toast.makeText(this@ScanIngredientsActivity, R.string.scan_no_matches, Toast.LENGTH_LONG).show()
            }
            for ((recipe, count) in matches) {
                binding.results.addView(MaterialButton(this@ScanIngredientsActivity, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = getString(R.string.scan_match, recipe.tittle.trim(), count, items.size)
                    setOnClickListener {
                        startActivity(Intent(context, RecipeActivity::class.java)
                            .putExtra("img", recipe.img).putExtra("tittle", recipe.tittle)
                            .putExtra("ing", recipe.ing).putExtra("des", recipe.des))
                    }
                })
            }
            binding.root.post { binding.root.smoothScrollTo(0, binding.find.top) }
        }
    }
}
