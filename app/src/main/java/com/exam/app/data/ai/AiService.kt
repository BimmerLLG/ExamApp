package com.exam.app.data.ai

import com.exam.app.data.db.entity.Question
import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object AiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val JSON = "application/json".toMediaType()

    data class ModelInfo(val id: String)

    fun fetchModels(config: AiConfig): Result<List<String>> {
        return try {
            val url = "${config.baseUrl}/v1/models"
            val request = Request.Builder().url(url)
                .addHeader("Authorization", "Bearer ${config.apiKey}")
                .build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return Result.failure(Exception("空响应"))
            val json = JsonParser.parseString(body).asJsonObject
            val data = json.getAsJsonArray("data")
            val models = data.map { it.asJsonObject.get("id").asString }.sorted()
            Result.success(models)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun explain(question: Question, config: AiConfig): Result<String> {
        return try {
            val model = if (config.useCustomModel && config.customModelName.isNotBlank())
                config.customModelName else config.model

            val prompt = buildPrompt(question)
            val messages = listOf(
                mapOf("role" to "system", "content" to "你是一个专业的考试辅导老师。请详细解析这道题目，包括正确答案是什么、为什么选这个答案、以及其他选项为什么错误或不符合题意。请用中文回答。"),
                mapOf("role" to "user", "content" to prompt)
            )
            val requestBody = mapOf(
                "model" to model,
                "messages" to messages,
                "max_tokens" to config.maxTokens,
                "temperature" to config.temperature.toDouble()
            )
            val jsonBody = gson.toJson(requestBody)
            val url = "${config.baseUrl}/v1/chat/completions"

            val request = Request.Builder().url(url)
                .addHeader("Authorization", "Bearer ${config.apiKey}")
                .post(jsonBody.toRequestBody(JSON))
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return Result.failure(Exception("空响应"))
            val json = JsonParser.parseString(body).asJsonObject

            val error = json.get("error")
            if (error != null && !error.isJsonNull) {
                val msg = error.asJsonObject.get("message")?.asString ?: "未知错误"
                return Result.failure(Exception(msg))
            }

            val content = json.getAsJsonArray("choices")
                ?.first()?.asJsonObject
                ?.getAsJsonObject("message")
                ?.get("content")?.asString ?: ""

            Result.success(content)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildPrompt(question: Question): String {
        val sb = StringBuilder()
        sb.appendLine("题目：${question.content}")
        when (question.type) {
            1 -> sb.appendLine("题型：单选题")
            2 -> sb.appendLine("题型：多选题")
            3 -> sb.appendLine("题型：判断题")
            4 -> sb.appendLine("题型：填空题")
            5 -> sb.appendLine("题型：简答题")
            6 -> sb.appendLine("题型：不定项选择题")
            7 -> sb.appendLine("题型：排序题")
        }
        if (question.options != "[]") {
            sb.appendLine("选项：$question.options")
        }
        sb.appendLine("正确答案：${question.answer}")
        return sb.toString()
    }
}
