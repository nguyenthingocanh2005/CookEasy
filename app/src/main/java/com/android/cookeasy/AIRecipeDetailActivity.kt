package com.android.cookeasy

import android.net.Uri
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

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

        // 👉 Nhận dữ liệu
        val name = intent.getStringExtra("name")
        val origin = intent.getStringExtra("origin")
        val calories = intent.getStringExtra("calories")
        val ingredients = intent.getStringArrayListExtra("ingredients")
        val steps = intent.getStringArrayListExtra("steps")
        val imageUri = intent.getStringExtra("imageUri")

        // 👉 Back
        val btnBack = findViewById<ImageButton>(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }

        // 👉 Set ảnh
        if (!imageUri.isNullOrEmpty()) {
            img.setImageURI(Uri.parse(imageUri))
        }

        // 👉 Set text
        tvName.text = name ?: "Unknown Dish"

        tvOrigin.text =
            if (!origin.isNullOrEmpty())
                "🌍 $origin"
            else
                "🌍 Không rõ nguồn gốc"

        tvCalories.text =
            if (!calories.isNullOrEmpty())
                "🔥 $calories"
            else
                "🔥 Không có thông tin calo"

        // 👉 Ingredients
        tvIngredients.text =
            ingredients?.joinToString("\n\n") {
                "• $it"
            } ?: "Không có nguyên liệu"

        // 👉 Steps
        tvSteps.text =
            steps?.joinToString("\n\n") {
                "👉 $it"
            } ?: "Không có hướng dẫn"
    }
}