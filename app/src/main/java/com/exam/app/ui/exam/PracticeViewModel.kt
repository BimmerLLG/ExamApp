package com.exam.app.ui.exam

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.exam.app.ExamApp
import com.exam.app.data.db.entity.ExamRecord
import com.exam.app.data.db.entity.Question
import com.exam.app.data.db.entity.Subject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PracticeUiState(
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswer: String = "",
    val showResult: Boolean = false,
    val wrongQuestionIds: Set<Long> = emptySet(),
    val isFinished: Boolean = false
)

class PracticeViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as ExamApp).repository

    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    fun load(subject: Subject) {
        viewModelScope.launch {
            val questions = repo.getQuestionsSync(subject.id)
            val wrongIds = repo.getWrongQuestionIds(subject.id)().toSet()
            _uiState.value = PracticeUiState(questions = questions, wrongQuestionIds = wrongIds)
        }
    }

    fun selectAnswer(answer: String) {
        if (_uiState.value.showResult) return
        _uiState.value = _uiState.value.copy(selectedAnswer = answer)
    }

    fun confirmAnswer() {
        val state = _uiState.value
        val question = state.questions.getOrNull(state.currentIndex) ?: return
        if (state.selectedAnswer.isBlank()) return
        val isCorrect = state.selectedAnswer == question.answer

        viewModelScope.launch {
            repo.saveRecord(ExamRecord(
                questionId = question.id, subjectId = question.subjectId,
                userAnswer = state.selectedAnswer, isCorrect = isCorrect,
                isWrongBook = !isCorrect, mode = "practice"
            ))
        }
        _uiState.value = state.copy(showResult = true)
    }

    fun nextQuestion() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.questions.size) {
            _uiState.value = state.copy(isFinished = true)
        } else {
            _uiState.value = state.copy(currentIndex = nextIndex, selectedAnswer = "", showResult = false)
        }
    }
}
