package com.android.cookeasy

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject

class IngredientResultsActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var imgAI: ImageView
    private lateinit var tvLoading: TextView

    private val ingredientMap = mutableMapOf<String, IngredientInfo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_results)

        recyclerView = findViewById(R.id.rvSearchResults)
        recyclerView.layoutManager = GridLayoutManager(this, 1)

        imgAI = findViewById(R.id.imgAI)
        tvLoading = findViewById(R.id.tvLoading)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener { finish() }

        val uri = Uri.parse(intent.getStringExtra("imageUri"))

        detectIngredient(uri)
    }

    private fun detectIngredient(uri: Uri) {

        tvLoading.visibility = View.VISIBLE

        val bitmap = if (Build.VERSION.SDK_INT >= 28) {

            val source = ImageDecoder.createSource(
                contentResolver,
                uri
            )

            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
            }

        } else {

            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }

        val safeBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)

        imgAI.setImageBitmap(safeBitmap)

        val classifier = IngredientClassifier(this)

        val top3 = classifier.classifyTop3(safeBitmap)

        val list = top3.map {

            AIRecipe(
                name = it.first,
                origin = "Nguyên liệu",
                calories = "",
                ingredients = emptyList(),
                steps = emptyList(),
                confidence = it.second
            )
        }

        val adapter = AIRecipeAdapter(list) { item ->

            val data = ingredientMap[item.name]

            if (data != null) {

                showIngredientDetail(data, uri)

            } else {

                Toast.makeText(
                    this,
                    "Đang tạo thông tin bằng AI...",
                    Toast.LENGTH_SHORT
                ).show()

                generateIngredientInfo(item.name, uri)
            }
        }

        recyclerView.adapter = adapter

        tvLoading.visibility = View.GONE
    }

    private fun generateIngredientInfo(name: String, uri: Uri) {

        tvLoading.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {

            try {

                val prompt = """
                    
                    Trả về JSON:
                    
                    {
                      "name": "...",
                      "overview": "...",
                      "features": "...",
                      "cooking": "..."
                    }
                    
                    Yêu cầu:
                    - overview: khái niệm tổng quát về nguyên liệu
                    - features: mô tả đặc điểm, màu sắc, hương vị, dinh dưỡng
                    - cooking: các cách chế biến phổ biến
                    
                    Chỉ trả JSON.
                    
                    Nguyên liệu:
                    $name
                    
                """.trimIndent()

                val model = GenerativeModel(
                    modelName = "gemini-2.5-flash",
                    apiKey = BuildConfig.GEMINI_API_KEY
                )

                val response = model.generateContent(prompt)

                val text = response.text ?: ""

                Log.d("INGREDIENT_AI", text)

                parseIngredient(text, uri)

            } catch (e: Exception) {

                e.printStackTrace()

                runOnUiThread {

                    tvLoading.visibility = View.GONE

                    Toast.makeText(
                        this@IngredientResultsActivity,
                        "Gemini Error",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun parseIngredient(json: String, uri: Uri) {

        try {

            val clean = json
                .replace("```json", "")
                .replace("```", "")
                .trim()

            val start = clean.indexOf("{")
            val end = clean.lastIndexOf("}")

            val jsonString = clean.substring(start, end + 1)

            val obj = JSONObject(jsonString)

            val info = IngredientInfo(
                name = obj.optString("name"),
                overview = obj.optString("overview"),
                features = obj.optString("features"),
                cooking = obj.optString("cooking")
            )

            ingredientMap[info.name] = info

            runOnUiThread {

                tvLoading.visibility = View.GONE

                showIngredientDetail(info, uri)
            }

        } catch (e: Exception) {

            e.printStackTrace()

            runOnUiThread {

                tvLoading.visibility = View.GONE

                Toast.makeText(
                    this,
                    "Lỗi parse JSON!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showIngredientDetail(
        info: IngredientInfo,
        uri: Uri
    ) {

        val intent = Intent(
            this,
            IngredientDetailActivity::class.java
        )

        intent.putExtra("name", info.name)
        intent.putExtra("overview", info.overview)
        intent.putExtra("features", info.features)
        intent.putExtra("cooking", info.cooking)
        intent.putExtra("imageUri", uri.toString())

        startActivity(intent)
    }
}