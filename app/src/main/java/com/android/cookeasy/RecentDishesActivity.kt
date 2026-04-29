package com.android.cookeasy

import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class RecentDishesActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RecipePreviewAdapter
    private val recipeList = mutableListOf<Recipe>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recent_dishes)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener {
            finish()
        }

        recyclerView = findViewById(R.id.recyclerRecentDishes)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = RecipePreviewAdapter(recipeList)
        recyclerView.adapter = adapter

        loadRecentRecipes()
    }

    private fun loadRecentRecipes() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .document(user.uid)
            .collection("recentRecipes")
            .orderBy("viewedAt", Query.Direction.DESCENDING)
            .limit(20)
            .get()
            .addOnSuccessListener { recentDocs ->
                recipeList.clear()

                val recipeIds = recentDocs.map { it.id }

                if (recipeIds.isEmpty()) {
                    adapter.notifyDataSetChanged()
                    return@addOnSuccessListener
                }

                db.collection("recipes")
                    .whereIn(FieldPath.documentId(), recipeIds)
                    .get()
                    .addOnSuccessListener { recipeDocs ->
                        for (doc in recipeDocs) {
                            val recipe = Recipe(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                description = doc.getString("description") ?: "",
                                portion = doc.getString("portion") ?: "",
                                cookingTime = doc.getString("cookingTime") ?: "",
                                ingredients = doc.get("ingredients") as? List<String> ?: listOf(),
                                steps = doc.get("steps") as? List<String> ?: listOf(),
                                mainImage = doc.getString("mainImage") ?: "",
                                stepImages = doc.get("stepImages") as? List<String> ?: listOf(),
                                userId = doc.getString("userId") ?: ""
                            )
                            recipeList.add(recipe)
                        }

                        adapter.notifyDataSetChanged()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Không thể lấy chi tiết món ăn", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Lỗi khi tải món gần đây", Toast.LENGTH_SHORT).show()
            }
    }
}