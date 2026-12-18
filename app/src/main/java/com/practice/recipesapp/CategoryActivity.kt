package com.practice.recipesapp

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.practice.recipesapp.databinding.ActivityCategoryBinding

class CategoryActivity : AppCompatActivity() {

    private val binding by lazy {
        ActivityCategoryBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        title = intent.getStringExtra("TITTLE")
        setupRecyclerView()
        binding.goBackHome.setOnClickListener {
            finish()
        }

    }

    private fun setupRecyclerView() {
        binding.rvCategory.layoutManager = LinearLayoutManager(this)
        val dao = AppDatabase.getDatabase(this).getDao()
        val category = intent.getStringExtra("CATEGORY") ?: return
        lifecycleScope.launch {
            val recipes = dao.getAll().filterTo(arrayListOf()) { it.category.contains(category) }
            binding.rvCategory.adapter = CategoryAdapter(recipes, this@CategoryActivity)
        }
    }
}
