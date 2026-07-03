package com.exam.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.exam.app.data.ai.AiConfig
import com.exam.app.data.ai.AiService
import com.exam.app.data.ai.AiSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AiSettingsUiState(
    val config: AiConfig = AiConfig(),
    val models: List<String> = emptyList(),
    val loadingModels: Boolean = false,
    val modelError: String = "",
    val saved: Boolean = false
)

class AiSettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(AiSettingsUiState())
    val uiState: StateFlow<AiSettingsUiState> = _uiState.asStateFlow()

    init {
        AiSettings.init(application)
        _uiState.value = _uiState.value.copy(config = AiSettings.load())
    }

    fun updateBaseUrl(url: String) {
        _uiState.value = _uiState.value.copy(config = _uiState.value.config.copy(baseUrl = url))
    }

    fun updateApiKey(key: String) {
        _uiState.value = _uiState.value.copy(config = _uiState.value.config.copy(apiKey = key))
    }

    fun updateModel(model: String) {
        _uiState.value = _uiState.value.copy(config = _uiState.value.config.copy(model = model, useCustomModel = false))
    }

    fun updateCustomModelName(name: String) {
        _uiState.value = _uiState.value.copy(config = _uiState.value.config.copy(useCustomModel = true, customModelName = name))
    }

    fun toggleCustomModel(enable: Boolean) {
        _uiState.value = _uiState.value.copy(config = _uiState.value.config.copy(useCustomModel = enable))
    }

    fun updateMaxTokens(tokens: Int) {
        _uiState.value = _uiState.value.copy(config = _uiState.value.config.copy(maxTokens = tokens))
    }

    fun updateTemperature(temp: Float) {
        _uiState.value = _uiState.value.copy(config = _uiState.value.config.copy(temperature = temp))
    }

    fun fetchModels() {
        val config = _uiState.value.config
        if (config.apiKey.isBlank()) {
            _uiState.value = _uiState.value.copy(modelError = "请先输入 API 密钥")
            return
        }
        _uiState.value = _uiState.value.copy(loadingModels = true, modelError = "")
        viewModelScope.launch(Dispatchers.IO) {
            val result = AiService.fetchModels(config)
            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { models ->
                        _uiState.value = _uiState.value.copy(models = models, loadingModels = false, modelError = "")
                    },
                    onFailure = { e ->
                        _uiState.value = _uiState.value.copy(loadingModels = false, modelError = "获取失败：${e.message}")
                    }
                )
            }
        }
    }

    fun save() {
        AiSettings.save(_uiState.value.config)
        _uiState.value = _uiState.value.copy(saved = true)
    }

    fun dismissSaved() {
        _uiState.value = _uiState.value.copy(saved = false)
    }
}
