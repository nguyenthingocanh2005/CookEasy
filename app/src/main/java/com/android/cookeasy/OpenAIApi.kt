package com.android.cookeasy

import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.*

interface OpenAIApi {
    //gửi http post đến openai để tạo công thức
    @POST("v1/chat/completions")
    //định nghĩa header của request
    @Headers(
        //định dạng request: dữ liệu gửi đi là JSON
        "Content-Type: application/json",
        //định dạng trả về là JSON
        "Accept: application/json" // 🔥 Cần thiết!
    )
    //gọi hàm generateRecipe để tạo công thức
    fun generateRecipe(
        //định nghĩa header Authorization
        @Header("Authorization") apiKey: String,
        //định nghĩa body của request
        @Body body: RequestBody
    ): Call<ChatResponse> // trả về đối tượng ChatResponse
}
