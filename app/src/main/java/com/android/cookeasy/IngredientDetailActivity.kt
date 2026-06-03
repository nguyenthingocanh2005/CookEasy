package com.android.cookeasy

import android.net.Uri
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class IngredientDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_ingredient_detail)

        val imgIngredient = findViewById<ImageView>(R.id.imgIngredient)

        val tvName = findViewById<TextView>(R.id.tvName)
        val tvOverview = findViewById<TextView>(R.id.tvOverview)
        val tvFeatures = findViewById<TextView>(R.id.tvFeatures)
        val tvCooking = findViewById<TextView>(R.id.tvCooking)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)

        val name = intent.getStringExtra("name") ?: ""
        val overview = intent.getStringExtra("overview") ?: ""
        val features = intent.getStringExtra("features") ?: ""
        val cooking = intent.getStringExtra("cooking") ?: ""
        val imageUri = intent.getStringExtra("imageUri") ?: ""

        imgIngredient.setImageURI(Uri.parse(imageUri))

        tvName.text = name
        tvOverview.text = overview
        tvFeatures.text = features
        tvCooking.text = cooking

        btnBack.setOnClickListener {
            finish()
        }
    }
}