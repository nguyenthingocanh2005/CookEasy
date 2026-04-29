package com.android.cookeasy

import android.os.Bundle
//import android.telecom.Call
import android.view.View
//import android.view.WindowInsetsAnimation
import android.widget.*
import androidx.fragment.app.Fragment
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
//import retrofit2.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.RequestBody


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
        //định dạng yêu cầu cho API
        val userPrompt = """
        Hãy tạo công thức nấu ăn chi tiết dựa trên:
        - Nguyên liệu: $ingredients
        - Khẩu phần: $portion
        - Ẩm thực: $cuisine
        - Mức độ: $level
        - Chế độ ăn: $diet
    """.trimIndent()

        //danh sách các tin nhắn để gửi đến API: system định nghĩa vai trò AI, user là nội dung yêu cầu
        val messages = listOf(
            ChatMessage("system", "Bạn là đầu bếp AI tạo công thức nấu ăn chi tiết."),
            ChatMessage("user", userPrompt)
        )

        //tạo ChatRequest
        val request = ChatRequest("openai/gpt-3.5-turbo", messages)
        //chuyển đổi đối tượng ChatRequest thành chuỗi JSON
        val gson = Gson()
        val json = gson.toJson(request)
        val mediaType = "application/json".toMediaType()
        //chuyển đổi chuỗi JSON thành đối tượng RequestBody
        val requestBody = json.toRequestBody(mediaType)

        //tạo đối tượng Retrofit để gọi API
        val retrofit = Retrofit.Builder()
            //địa chỉ API
            .baseUrl("https://openrouter.ai/api/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(OpenAIApi::class.java)
        //openrouter
        //Lấy API từ BuildConfig để tránh chia sẻ khóa API
        val apiKey = "Bearer ${BuildConfig.OPENAI_API_KEY}"

        //gọi hàm generateRecipe để gửi yêu cầu đến API (định nghĩa trong interface OpnAIApi)
        val call = api.generateRecipe(apiKey, requestBody)

        //gọi phương thức enqueue để thực hiện yêu cầu và xử lý kết quả
        call.enqueue(object : Callback<ChatResponse> {

            override fun onResponse(
                call: Call<ChatResponse>,
                response: Response<ChatResponse>
            ) {
                if (response.isSuccessful) {
                    val reply = response.body()?.choices?.firstOrNull()?.message?.content
                    onResult(reply ?: "Không có phản hồi từ AI.")
                } else {
                    onResult("❌ Lỗi API : ${response.code()} - ${response.message()}")
                }
            }

            override fun onFailure(call: Call<ChatResponse>, t: Throwable) {
                onResult("❌ Lỗi kết nối: ${t.localizedMessage}")
            }
        })
    }
}
