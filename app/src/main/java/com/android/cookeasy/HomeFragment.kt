package com.android.cookeasy

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.bumptech.glide.load.engine.DiskCacheStrategy

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var db: FirebaseFirestore
    //Danh sách nguyên liệu phổ biến
    private val popularIngredients = listOf("Cá", "Bò", "Trứng", "Gà", "Thịt heo", "Tôm")

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        db = FirebaseFirestore.getInstance()

        val glIngredients = view.findViewById<GridLayout>(R.id.glIngredients)
        displayIngredientSquares(glIngredients, popularIngredients)

        val llRecentIngredients = view.findViewById<LinearLayout>(R.id.llRecentIngredients)
        listenForRecentRecipes(llRecentIngredients)

        val btnSubscribe = view.findViewById<Button>(R.id.btnSubscribe)
        btnSubscribe.setOnClickListener {
            startActivity(Intent(requireContext(), PremiumActivity::class.java))
        }

        listenForNewNotifications()
    }

    private fun displayIngredientSquares(gridLayout: GridLayout, items: List<String>) {
        val inflater = LayoutInflater.from(requireContext())
        gridLayout.removeAllViews()
        gridLayout.columnCount = 2

        val cornerRadius = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 16f, resources.displayMetrics
        ).toInt()

        for (item in items) {
            val itemView = inflater.inflate(R.layout.item_ingredient_square, gridLayout, false)
            val tvName = itemView.findViewById<TextView>(R.id.tvIngredientName)
            val imgIngredient = itemView.findViewById<ImageView>(R.id.imgIngredient)

            tvName.text = item

            //Ánh xạ tên nguyên liệu sang ảnh minh họa
            val imageRes = when (item.lowercase()) {
                "cá" -> R.drawable.fish
                "bò" -> R.drawable.beef
                "trứng" -> R.drawable.egg
                "gà" -> R.drawable.chicken
                "tôm" -> R.drawable.shrimp
                "thịt heo" -> R.drawable.pork
                else -> R.drawable.ic_placeholder
            }

            Glide.with(requireContext())
                .load(imageRes)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .transform(RoundedCorners(cornerRadius))
                .into(imgIngredient)


            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(16, 16, 16, 16)
            }
            itemView.layoutParams = params

            itemView.setOnClickListener {
                val intent = Intent(requireContext(), SearchResultsActivity::class.java)
                intent.putExtra("keyword", item)
                startActivity(intent)
            }

            gridLayout.addView(itemView)
        }
    }

    //các món ăn mới tạo gần đây
    private fun listenForRecentRecipes(container: LinearLayout) {
        db.collection("recipes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .addSnapshotListener { result, error ->
                if (error != null) {
                    Log.w("HomeFragment", "Listen failed.", error)
                    return@addSnapshotListener
                }

                val inflater = LayoutInflater.from(requireContext())
                container.removeAllViews()

                for (document in result!!) {
                    val name = document.getString("name") ?: "Không tên"
                    val mainImage = document.getString("mainImage") ?: ""
                    val userId = document.getString("userId") ?: ""
                    val recipeId = document.id

                    val itemView = inflater.inflate(R.layout.item_ingredient_chip, container, false)
                    val tvName = itemView.findViewById<TextView>(R.id.tvIngredientName)
                    val tvAuthor = itemView.findViewById<TextView>(R.id.tvPostedBy)
                    val imageView = itemView.findViewById<ImageView>(R.id.imgIngredientImage)

                    tvName.text = name
                    Glide.with(requireContext()).load(mainImage).into(imageView)

                    if (userId.isNotEmpty()) {
                        db.collection("users").document(userId)
                            .get()
                            .addOnSuccessListener { userDoc ->
                                val authorName = userDoc.getString("name") ?: "Ẩn danh"
                                //lấy id để truy vấn tên người đăng
                                tvAuthor.text = authorName
                            }
                            .addOnFailureListener {
                                tvAuthor.text = "Ẩn danh"
                            }
                    } else {
                        tvAuthor.text = "Ẩn danh"
                    }

                    itemView.setOnClickListener {
                        val intent = Intent(requireContext(), RecipeDetailActivity::class.java)
                        intent.putExtra("recipeId", recipeId)
                        startActivity(intent)
                    }

                    container.addView(itemView)
                }
            }
    }

    //Kiểm tra thông báo
    private fun listenForNewNotifications() {
        val btnDot = view?.findViewById<View>(R.id.notificationDot)
        val userId = UserManager.currentUser?.uid ?: return

        db.collection("notifications")
            .whereEqualTo("userId", userId)
            .whereEqualTo("seen", false)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("HomeFragment", "Notification listener failed", error)
                    return@addSnapshotListener
                }

                if (snapshots != null && !snapshots.isEmpty) {
                    btnDot?.visibility = View.VISIBLE
                } else {
                    btnDot?.visibility = View.GONE
                }
            }
    }
}
