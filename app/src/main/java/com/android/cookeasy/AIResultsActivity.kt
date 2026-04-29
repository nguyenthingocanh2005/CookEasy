package com.android.cookeasy

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.net.Uri
import android.widget.ImageView
import android.widget.TextView
import org.json.JSONObject
import org.json.JSONArray
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import com.android.cookeasy.ai.FoodClassifier

class AIResultsActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var layoutAI: View
    private lateinit var imgAI: ImageView
    private val aiRecipesMap = mutableMapOf<String, AIRecipe>()
    private var pendingLabel: String? = null
    private var lastConfidence: Float = 0f
    private val confidenceMap = mutableMapOf<String, Float>()
    private lateinit var tvLoading: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_results)

        layoutAI = findViewById(R.id.layoutAI)
        imgAI = findViewById(R.id.imgAI)
        tvLoading = findViewById(R.id.tvLoading)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener {
            if (layoutAI.visibility == View.VISIBLE && tvLoading.visibility == View.GONE) {
                layoutAI.visibility = View.GONE
                recyclerView.visibility = View.VISIBLE
            } else {
                finish()
            }
        }

        recyclerView = findViewById(R.id.rvSearchResults)
        recyclerView.layoutManager = GridLayoutManager(this, 1)

        val imageUriString = intent.getStringExtra("imageUri")
        val uri = Uri.parse(imageUriString)

        recyclerView.visibility = View.GONE
        handleAI(uri)
    }

    private fun handleAI(uri: Uri) {

        Log.d("AI_DEBUG", "handleAI called with URI: $uri")

        layoutAI.visibility = View.VISIBLE
        tvLoading.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE

        Toast.makeText(this, "Đang phân tích ảnh...", Toast.LENGTH_SHORT).show()

        // ================= LOAD BITMAP (FIX HARDWARE BUG) =================
        val bitmap = if (Build.VERSION.SDK_INT >= 28) {
            val source = android.graphics.ImageDecoder.createSource(contentResolver, uri)

            android.graphics.ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
                decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE) // 🔥 FIX
            }
        } else {
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }

        // 🔥 convert về ARGB_8888 (chắc chắn đọc pixel được)
        val safeBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)

        // 👉 hiển thị đúng ảnh đang dùng
        imgAI.setImageBitmap(safeBitmap)

        // DEBUG
        Log.d("BITMAP", "width=${safeBitmap.width}, height=${safeBitmap.height}")

        // ================= AI =================
        val classifier = FoodClassifier(this)
        val top3 = classifier.classifyTop3(safeBitmap)

        val (rawLabel, confidence) = top3[0]
        val label = rawLabel.replace(Regex("^\\d+\\s*"), "")

        Log.d("ML_DEBUG", "Detected: $label - $confidence")

        tvLoading.visibility = View.GONE
        layoutAI.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE

        lastConfidence = confidence

        val aiList = top3.map { (labelRaw, conf) ->

            val cleanLabel = labelRaw.replace(Regex("^\\d+\\s*"), "")

            confidenceMap[cleanLabel] = conf

            AIRecipe(
                name = cleanLabel,
                origin = "AI detected",
                calories = "",
                ingredients = emptyList(),
                steps = emptyList(),
                confidence = conf
            )
        }

        val adapterAI = AIRecipeAdapter(aiList) { clickedRecipe ->

            val name = clickedRecipe.name
            val real = aiRecipesMap[name]

            if (real != null) {
                showDetail(real, uri)
            } else {
                pendingLabel = name
                Toast.makeText(this, "Đang tạo công thức, vui lòng đợi...", Toast.LENGTH_SHORT).show()
            }
        }

        recyclerView.adapter = adapterAI

        // ================= CALL GPT =================
        top3.forEach { (labelRaw, _) ->
            val cleanLabel = labelRaw.replace(Regex("^\\d+\\s*"), "")
            callAIWithLabel(cleanLabel, uri)
        }
    }

    private fun uriToBase64(uri: Uri): String {
        Log.d("AI_DEBUG", "Converting URI to Base64")

        val inputStream = contentResolver.openInputStream(uri)
        val bytes = inputStream!!.readBytes()

        Log.d("AI_DEBUG", "Image size: ${bytes.size} bytes")

        return android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    }

    private fun callAIWithLabel(label: String, uri: Uri) {
        CoroutineScope(Dispatchers.IO).launch {
            try {

                val prompt = """
                    Trả về JSON theo format:
                    
                    {
                      "recipes": [
                        {
                          "name": "...",
                          "origin": "...",
                          "calories": "...",
                          "ingredients": ["..."],
                          "steps": [
                            "Bước 1: ... (mô tả chi tiết)",
                            "Bước 2: ... (mô tả chi tiết)",
                            "Bước 3: ..."
                          ]
                        }
                      ]
                    }
                    
                    Yêu cầu:
                    - Steps phải chi tiết, mỗi bước giải thích rõ ràng cách làm
                    - Không viết quá ngắn
                    - Ít nhất 5 bước
                    
                    Món ăn là: $label
                    """.trimIndent()

                val json = JSONObject()
                json.put("model", "openai/gpt-4o-mini")

                val messages = JSONArray()

                val user = JSONObject()
                user.put("role", "user")
                user.put("content", prompt)

                messages.put(user)
                json.put("messages", messages)

                val request = Request.Builder()
                    .url("https://openrouter.ai/api/v1/chat/completions")
                    .addHeader("Authorization", "Bearer ${BuildConfig.OPENAI_API_KEY}")
                    .addHeader("HTTP-Referer", "https://cookeasy.app")
                    .addHeader("X-Title", "CookEasy")
                    .post(json.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                val response = OkHttpClient().newCall(request).execute()
                val body = response.body?.string()

                Log.d("GPT_DEBUG", body ?: "null")

                if (body != null) {
                    parseAI(body, uri, label)
                }

                runOnUiThread {
                    tvLoading.visibility = View.VISIBLE
                    tvLoading.text = "Đã tạo công thức cho $label"
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun parseAI(json: String, uri: Uri, label: String) {
        try {
            val content = JSONObject(json)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")

            val clean = content
                .replace("```json", "")
                .replace("```", "")
                .trim()

            val start = clean.indexOf("{")
            val end = clean.lastIndexOf("}")

            if (start == -1 || end == -1) {
                throw Exception("Không tìm thấy JSON")
            }

            val jsonString = clean.substring(start, end + 1)

            val obj = JSONObject(jsonString)
            Log.d("AI_DEBUG", "JSON: $obj")
            Log.d("AI_JSON", jsonString)

            if (!obj.has("recipes")) {
                Toast.makeText(this, "AI trả dữ liệu sai format!", Toast.LENGTH_SHORT).show()
                return
            }
            val recipesArray = obj.optJSONArray("recipes") ?: JSONArray()

            val aiList = mutableListOf<AIRecipe>()

            for (i in 0 until recipesArray.length()) {
                val item = recipesArray.getJSONObject(i)

                val recipe = AIRecipe(
                    name = item.optString("name"),
                    origin = item.optString("origin"),
                    calories = item.optString("calories"),
                    ingredients = jsonArrayToList(item.optJSONArray("ingredients")),
                    steps = jsonArrayToList(item.optJSONArray("steps")),
                    confidence = confidenceMap[label] ?: 0f
                )

                aiList.add(recipe)
            }

            runOnUiThread {

                val recipe = aiList[0]

                aiRecipesMap[label] = recipe

                if (pendingLabel == label) {
                    pendingLabel = null
                    showDetail(recipe, uri)
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
            runOnUiThread {
                Toast.makeText(this, "Lỗi parse JSON!", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun jsonArrayToList(array: JSONArray?): List<String> {
        val list = mutableListOf<String>()
        if (array == null) return list

        for (i in 0 until array.length()) {
            list.add(array.getString(i))
        }
        return list
    }

    private fun showDetail(recipe: AIRecipe, uri: Uri) {

        val intent = Intent(this, AIRecipeDetailActivity::class.java)

        intent.putExtra("name", recipe.name)
        intent.putExtra("origin", recipe.origin)
        intent.putExtra("calories", recipe.calories)
        intent.putStringArrayListExtra("ingredients", ArrayList(recipe.ingredients))
        intent.putStringArrayListExtra("steps", ArrayList(recipe.steps))
        intent.putExtra("imageUri", uri.toString())

        startActivity(intent)
    }
}