package com.android.cookeasy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StorageFragment : Fragment(R.layout.fragment_storage) {

    private lateinit var rvRecentRecipes: RecyclerView
    private lateinit var rvSavedRecipes: RecyclerView
    private lateinit var tvSavedCount: TextView
    private lateinit var adapter: MiniRecipeAdapter
    private lateinit var savedAdapter: MiniRecipeAdapter
    private val recentRecipes = mutableListOf<Recipe>()
    private val savedRecipes = mutableListOf<Recipe>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rvRecentRecipes = view.findViewById(R.id.rvRecentRecipes)
        rvSavedRecipes = view.findViewById(R.id.rvSavedRecipes)
        tvSavedCount = view.findViewById(R.id.tvSavedCount)

        //dùng adapter hiển thị danh sách món ăn gần đây
        adapter = MiniRecipeAdapter(requireContext(), recentRecipes) { recipe ->
            val intent = Intent(requireContext(), RecipeDetailActivity::class.java)
            intent.putExtra("recipeId", recipe.id)
            startActivity(intent)
        }

        //dùng adapter hiển thị danh sách món đã lưu
        savedAdapter = MiniRecipeAdapter(requireContext(), savedRecipes) { recipe ->
            val intent = Intent(requireContext(), RecipeDetailActivity::class.java)
            intent.putExtra("recipeId", recipe.id)
            startActivity(intent)
        }

        val btnMyRecipes = view.findViewById<MaterialButton>(R.id.btnMyRecipes)
        btnMyRecipes.setOnClickListener {
            val intent = Intent(requireContext(), ProfileActivity::class.java)
            startActivity(intent)
        }

        rvRecentRecipes.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvRecentRecipes.adapter = adapter

        rvSavedRecipes.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvSavedRecipes.adapter = savedAdapter

        // Lắng nghe thay đổi thời gian thực
        loadRecentRecipes()
        loadSavedRecipes()
    }

    private fun loadRecentRecipes() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()

        // Sử dụng snapshot listener để lắng nghe thay đổi thời gian thực (truy vấn 10 món ăn gần đây)
        db.collection("users")
            .document(user.uid)
            .collection("recentRecipes")
            .orderBy("viewedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(10)
            //cập nhật nếu có thay đổi
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Toast.makeText(requireContext(), "Lỗi khi tải món ăn gần đây: $e", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                recentRecipes.clear()
                snapshots?.forEach { document ->
                    val recipeId = document.id

                    // Kiểm tra món ăn có tồn tại trong Firestore không
                    db.collection("recipes").document(recipeId).get()
                        .addOnSuccessListener { doc ->
                            if (doc.exists()) {
                                val name = doc.getString("name") ?: ""
                                val mainImage = doc.getString("mainImage") ?: ""

                                if (name.isNotEmpty() && mainImage.isNotEmpty()) {
                                    recentRecipes.add(
                                        Recipe(
                                            id = recipeId,
                                            name = name,
                                            mainImage = mainImage
                                        )
                                    )
                                    adapter.notifyDataSetChanged()
                                }
                            }
                        }
                        .addOnFailureListener { exception ->
                            Toast.makeText(requireContext(), "Lỗi khi kiểm tra món ăn: $exception", Toast.LENGTH_SHORT).show()
                        }
                }
            }
    }

    private fun loadSavedRecipes() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()

        // Sử dụng snapshot listener để lắng nghe thay đổi thời gian thực
        db.collection("users")
            .document(user.uid)
            .collection("savedRecipes")
            .orderBy("savedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Toast.makeText(requireContext(), "Lỗi khi tải món đã lưu: $e", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                savedRecipes.clear()
                snapshots?.forEach { document ->
                    val recipeId = document.id

                    // Kiểm tra món ăn có tồn tại trong Firestore không
                    db.collection("recipes").document(recipeId).get()
                        .addOnSuccessListener { doc ->
                            if (doc.exists()) {
                                val name = doc.getString("name") ?: ""
                                val mainImage = doc.getString("mainImage") ?: ""

                                if (name.isNotEmpty() && mainImage.isNotEmpty()) {
                                    savedRecipes.add(
                                        Recipe(
                                            id = recipeId,
                                            name = name,
                                            mainImage = mainImage
                                        )
                                    )
                                    savedAdapter.notifyDataSetChanged()
                                    tvSavedCount.text = "Đã lưu ${savedRecipes.size} món"
                                }
                            }
                        }
                        .addOnFailureListener { exception ->
                            Toast.makeText(requireContext(), "Lỗi khi kiểm tra món ăn: $exception", Toast.LENGTH_SHORT).show()
                        }
                }
            }
    }
}
