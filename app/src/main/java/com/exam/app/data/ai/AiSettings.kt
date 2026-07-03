package com.exam.app.data.ai

import android.content.Context
import android.content.SharedPreferences

data class AiConfig(
    val baseUrl: String = "https://api.openai.com",
    val apiKey: String = "",
    val model: String = "gpt-4o-mini",
    val useCustomModel: Boolean = false,
    val customModelName: String = "",
    val maxTokens: Int = 2048,
    val temperature: Float = 0.7f
)

object AiSettings {
    private const val PREFS_NAME = "ai_settings"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_USE_CUSTOM = "use_custom_model"
    private const val KEY_CUSTOM_MODEL = "custom_model"
    private const val KEY_MAX_TOKENS = "max_tokens"
    private const val KEY_TEMPERATURE = "temperature"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun load(): AiConfig = AiConfig(
        baseUrl = prefs.getString(KEY_BASE_URL, "https://api.openai.com") ?: "https://api.openai.com",
        apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
        model = prefs.getString(KEY_MODEL, "gpt-4o-mini") ?: "gpt-4o-mini",
        useCustomModel = prefs.getBoolean(KEY_USE_CUSTOM, false),
        customModelName = prefs.getString(KEY_CUSTOM_MODEL, "") ?: "",
        maxTokens = prefs.getInt(KEY_MAX_TOKENS, 2048),
        temperature = prefs.getFloat(KEY_TEMPERATURE, 0.7f)
    )

    fun save(config: AiConfig) {
        prefs.edit().apply {
            putString(KEY_BASE_URL, config.baseUrl.trimEnd('/'))
            putString(KEY_API_KEY, config.apiKey)
            putString(KEY_MODEL, config.model)
            putBoolean(KEY_USE_CUSTOM, config.useCustomModel)
            putString(KEY_CUSTOM_MODEL, config.customModelName)
            putInt(KEY_MAX_TOKENS, config.maxTokens)
            putFloat(KEY_TEMPERATURE, config.temperature)
            apply()
        }
    }
}
