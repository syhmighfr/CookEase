package com.practice.recipesapp

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.google.firebase.auth.FirebaseAuth
import com.practice.recipesapp.databinding.ActivityHomeBinding

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()

        binding.search.setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        binding.salad.setOnClickListener {
            startCategoryActivity("Salad")
        }

        binding.mainDish.setOnClickListener {
            startCategoryActivity("Dish")
        }

        binding.drinks.setOnClickListener {
            startCategoryActivity("Drinks")
        }

        binding.desserts.setOnClickListener {
            startCategoryActivity("Desserts")
        }

        binding.btnScanIngredients.setOnClickListener {
            startActivity(Intent(this, ScanIngredientsActivity::class.java))
        }

        binding.btnMenu.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menuInflater.inflate(R.menu.menu_home, popup.menu)

            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_settings -> {
                        startActivity(Intent(this, SettingsActivity::class.java))
                        true
                    }
                    R.id.menu_profile -> {
                        startActivity(Intent(this, ProfileActivity::class.java))
                        true
                    }
                    R.id.menu_logout -> {
                        FirebaseAuth.getInstance().signOut()
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }

    private fun startCategoryActivity(category: String) {
        val intent = Intent(this, CategoryActivity::class.java)
        intent.putExtra("TITTLE", category)
        intent.putExtra("CATEGORY", category)
        startActivity(intent)
    }

    private fun setupRecyclerView() {
        binding.rvPopular.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        val dao = AppDatabase.getDatabase(this).getDao()
        val category = "Popular"
        lifecycleScope.launch {
            val recipes = dao.getAll().filterTo(arrayListOf()) { it.category.contains(category) }
            binding.rvPopular.adapter = PopularAdapter(recipes, this@HomeActivity)
        }
    }
}
