package com.practice.recipesapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.practice.recipesapp.databinding.ActivitySearchBinding
import kotlinx.coroutines.launch

class SearchActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.search.requestFocus()
        binding.goBackHome.setOnClickListener { finish() }

        val adapter = SearchAdapter(arrayListOf(), this)
        binding.rvSearch.layoutManager = LinearLayoutManager(this)
        binding.rvSearch.adapter = adapter
        val dao = AppDatabase.getDatabase(this).getDao()
        lifecycleScope.launch {
            val recipes = dao.getAll()
            fun refresh() {
                val query = binding.search.text.toString().trim()
                adapter.filerList(recipes.filterTo(arrayListOf()) {
                    if (query.isEmpty()) it.category.contains("Popular")
                    else it.tittle.contains(query, ignoreCase = true)
                })
            }
            refresh()
            binding.search.doAfterTextChanged { refresh() }
        }
    }
}
