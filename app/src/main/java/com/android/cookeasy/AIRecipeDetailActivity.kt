package com.android.cookeasy

import android.net.Uri
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.android.cookeasy.R

class AIRecipeDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_recipe_detail)

        val img = findViewById<ImageView>(R.id.imgDish)
        val tvName = findViewById<TextView>(R.id.tvName)
        val tvOrigin = findViewById<TextView>(R.id.tvOrigin)
        val tvCalories = findViewById<TextView>(R.id.tvCalories)
        val tvIngredients = findViewById<TextView>(R.id.tvIngredients)
        val tvSteps = findViewById<TextView>(R.id.tvSteps)

        // 👉 Nhận dữ liệu từ Intent
        val name = intent.getStringExtra("name")
        val origin = intent.getStringExtra("origin")
        val calories = intent.getStringExtra("calories")
        val ingredients = intent.getStringArrayListExtra("ingredients")
        val steps = intent.getStringArrayListExtra("steps")
        val imageUri = intent.getStringExtra("imageUri")

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener {
            finish()
        }

        // 👉 Set UI
        img.setImageURI(Uri.parse(imageUri))
        tvName.text = name
        tvOrigin.text = "Nguồn gốc: $origin"
        tvCalories.text = "Calo: $calories"

        tvIngredients.text = ingredients?.joinToString("\n") { "- $it" }
        tvSteps.text = steps?.joinToString("\n\n") { "👉 $it" }
    }
}