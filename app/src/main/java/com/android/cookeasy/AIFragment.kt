package com.android.cookeasy

import android.os.Bundle
//import android.telecom.Call
import android.view.View
//import android.view.WindowInsetsAnimation
import android.widget.*
import androidx.fragment.app.Fragment
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


class AIFragment : Fragment(R.layout.fragment_ai) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        //ánh xạ view: lấy các thành phần trong fragment_ai để tương tác
        val scrollView = view.findViewById<ScrollView>(R.id.scrollView)
        val btnGenerate = view.findViewById<Button>(R.id.btnGenerate)
        val tvRecipeResult = view.findViewById<TextView>(R.id.tvRecipeResult)
        val edtIngredients = view.findViewById<EditText>(R.id.edtIngredients)
        val edtDiet = view.findViewById<EditText>(R.id.edtDiet)
        val spinnerPortion = view.findViewById<Spinner>(R.id.spinnerPortion)
        val spinnerCuisine = view.findViewById<Spinner>(R.id.spinnerCuisine)
        val spinnerLevel = view.findViewById<Spinner>(R.id.spinnerLevel)

        // Tạo danh sách setup spinner để chọn chế độ ăn, khẩu phần, Ẩm thực, mức độ
        val portionOptions = listOf("1 người", "2 người", "4 người", "6 người")
        val cuisineOptions = listOf("Việt Nam", "Trung Quốc", "Hàn Quốc", "Nhật Bản", "Âu", "Mỹ")
        val levelOptions = listOf("Dễ", "Trung bình", "Khó")

        spinnerPortion.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, portionOptions)
        spinnerCuisine.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, cuisineOptions)
        spinnerLevel.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, levelOptions)

        //bắt sự kiện khi nhấn nút tạo công thức
        btnGenerate.setOnClickListener {
            val ingredients = edtIngredients.text.toString()
            val diet = edtDiet.text.toString()
            val portion = spinnerPortion.selectedItem.toString()
            val cuisine = spinnerCuisine.selectedItem.toString()
            val level = spinnerLevel.selectedItem.toString()

            //lấy dữ liệu từ các trường nhập liệu
            //nếu không có dữ liệu thì thông báo
            if (ingredients.isBlank()) {
                Toast.makeText(requireContext(), "Vui lòng nhập nguyên liệu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            //hiển thị kết quả
            tvRecipeResult.text = "⏳ Đang tạo công thức..."
            tvRecipeResult.visibility = View.VISIBLE

            //gọi API để tạo công thức
            callAIRecipeGenerator(ingredients, portion, cuisine, level, diet) { recipe ->
                tvRecipeResult.text = recipe
                scrollView.post {
                    scrollView.fullScroll(View.FOCUS_DOWN)
                }
            }
        }
    }

    //hàm chính gửi yêu cầu đến API để tạo công thức
    private fun callAIRecipeGenerator(
        ingredients: String,
        portion: String,
        cuisine: String,
        level: String,
        diet: String,
        onResult: (String) -> Unit
    ) {

        val prompt = """
        Hãy tạo công thức nấu ăn chi tiết dựa trên:

        - Nguyên liệu: $ingredients
        - Khẩu phần: $portion
        - Ẩm thực: $cuisine
        - Mức độ: $level
        - Chế độ ăn: $diet

        Trình bày đẹp và dễ đọc.
    """.trimIndent()

        val generativeModel = GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = BuildConfig.GEMINI_API_KEY
        )

        CoroutineScope(Dispatchers.IO).launch {

            try {

                val response = generativeModel.generateContent(prompt)

                val text = response.text ?: "Không có phản hồi"

                requireActivity().runOnUiThread {
                    onResult(text)
                }

            } catch (e: Exception) {

                requireActivity().runOnUiThread {
                    onResult("❌ Gemini Error: ${e.localizedMessage}")
                }
            }
        }
    }
}
