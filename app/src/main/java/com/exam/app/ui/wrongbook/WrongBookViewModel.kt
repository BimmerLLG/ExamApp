package com.exam.app.ui.wrongbook

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.exam.app.ExamApp
import com.exam.app.data.db.entity.Question
import com.exam.app.data.db.entity.Subject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class WrongBookUiState(
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val showAnswer: Boolean = false,
    val isEmpty: Boolean = false
)

class WrongBookViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as ExamApp).repository

    private val _uiState = MutableStateFlow(WrongBookUiState())
    val uiState: StateFlow<WrongBookUiState> = _uiState.asStateFlow()

    fun load(subject: Subject) {
        viewModelScope.launch {
            val wrongIds = repo.getWrongQuestionIds(subject.id)()
            val questions = wrongIds.mapNotNull { repo.getQuestion(it) }
            _uiState.value = WrongBookUiState(questions = questions, isEmpty = questions.isEmpty())
        }
    }

    fun toggleAnswer() {
        _uiState.value = _uiState.value.copy(showAnswer = !_uiState.value.showAnswer)
    }

    fun removeFromWrongBook() {
        val state = _uiState.value
        val question = state.questions.getOrNull(state.currentIndex) ?: return
        viewModelScope.launch {
            repo.removeFromWrongBook(question.id)
            val newList = state.questions.toMutableList().also { it.removeAt(state.currentIndex) }
            val newIndex = if (state.currentIndex >= newList.size && newList.isNotEmpty()) newList.size - 1 else state.currentIndex
            _uiState.value = WrongBookUiState(questions = newList, currentIndex = newIndex, isEmpty = newList.isEmpty())
        }
    }
}
