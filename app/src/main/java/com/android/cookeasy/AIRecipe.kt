package com.android.cookeasy

data class AIRecipe(
    val name: String,
    val origin: String,
    val calories: String,
    val ingredients: List<String>,
    val steps: List<String>,
    val confidence: Float = 0f
)