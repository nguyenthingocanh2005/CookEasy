package com.android.cookeasy

//message trong format API
data class ChatMessage(
    val role: String,
    val content: String
)

//lựa chọn mà AI trả về (trong choices) chứa một message
data class ChatChoice(
    val message: ChatMessage
)

//định dạng trả về của API
data class ChatResponse(
    val choices: List<ChatChoice>
)

//định dạng yêu cầu gửi đến API
data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>
)
