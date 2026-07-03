package com.exam.app.ui.question

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.exam.app.ExamApp
import com.exam.app.data.db.entity.ExamRecord
import com.exam.app.data.db.entity.Question
import com.exam.app.data.db.entity.Subject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class QuestionMode { MEMORIZE, EXAM }

data class QuestionUiState(
    val mode: QuestionMode = QuestionMode.MEMORIZE,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswer: String = "",
    val multiSelected: Set<String> = emptySet(),
    val textInput: String = "",
    val showResult: Boolean = false,
    val isCorrect: Boolean? = null,
    val isFinished: Boolean = false,
    val score: Int = 0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 0,
    val elapsedSeconds: Int = 0,
    val sessionId: String = "",
    val filter: String = "all",
    val showTypeSelect: Boolean = false
) {
    val currentQuestion: Question? get() = questions.getOrNull(currentIndex)
    val progress: String get() = "${currentIndex + 1}/${questions.size}"
    val hasPrevious: Boolean get() = currentIndex > 0
    val hasNext: Boolean get() = currentIndex + 1 < questions.size
    val elapsedFormatted: String get() = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
}

class QuestionViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as ExamApp).repository

    private val _uiState = MutableStateFlow(QuestionUiState())
    val uiState: StateFlow<QuestionUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun load(subjectId: Long, mode: QuestionMode = QuestionMode.MEMORIZE, filter: String = "all") {
        viewModelScope.launch {
            val subject = repo.getSubject(subjectId)
            val allQuestions = repo.getQuestionsSync(subjectId)

            val questions = when (filter) {
                "wrong" -> {
                    val wrongIds = repo.getWrongQuestionIds(subjectId)()
                    allQuestions.filter { it.id in wrongIds }
                }
                "favorite" -> {
                    val favIds = repo.getFavoriteQuestionIdsSync(subjectId)
                    allQuestions.filter { it.id in favIds }
                }
                "mastered" -> {
                    val wrongIds = repo.getWrongQuestionIds(subjectId)()
                    allQuestions.filter { it.id !in wrongIds && wrongIds.isNotEmpty() }
                }
                "random" -> allQuestions.shuffled()
                "type_select" -> {
                    _uiState.value = QuestionUiState(
                        mode = mode, questions = emptyList(),
                        filter = filter, showTypeSelect = true
                    )
                    return@launch
                }
                else -> allQuestions
            }

            val finalQuestions = if (mode == QuestionMode.EXAM && filter != "random") questions.shuffled() else questions
            val sessionId = if (mode == QuestionMode.EXAM) repo.generateSessionId() else ""

            _uiState.value = QuestionUiState(
                mode = mode, questions = finalQuestions,
                totalQuestions = finalQuestions.size, sessionId = sessionId,
                showResult = mode == QuestionMode.MEMORIZE,
                filter = filter
            )
            if (mode == QuestionMode.EXAM) startTimer()
        }
    }

    fun loadByType(subjectId: Long, type: Int, mode: QuestionMode = QuestionMode.MEMORIZE) {
        viewModelScope.launch {
            val allQuestions = repo.getQuestionsSync(subjectId)
            val questions = allQuestions.filter { it.type == type }
            val finalQuestions = if (mode == QuestionMode.EXAM) questions.shuffled() else questions
            val sessionId = if (mode == QuestionMode.EXAM) repo.generateSessionId() else ""

            _uiState.value = QuestionUiState(
                mode = mode, questions = finalQuestions,
                totalQuestions = finalQuestions.size, sessionId = sessionId,
                showResult = mode == QuestionMode.MEMORIZE,
                filter = "type"
            )
            if (mode == QuestionMode.EXAM) startTimer()
        }
    }

    fun switchMode(mode: QuestionMode) {
        timerJob?.cancel()
        val state = _uiState.value
        _uiState.value = state.copy(
            mode = mode,
            showResult = mode == QuestionMode.MEMORIZE,
            selectedAnswer = "",
            multiSelected = emptySet(),
            textInput = "",
            isCorrect = null
        )
        if (mode == QuestionMode.EXAM) startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val s = _uiState.value
                if (s.isFinished) break
                _uiState.value = s.copy(elapsedSeconds = s.elapsedSeconds + 1)
            }
        }
    }

    fun goTo(index: Int) {
        val state = _uiState.value
        if (state.mode == QuestionMode.EXAM && !state.showResult) return
        val clamped = index.coerceIn(0, state.questions.size - 1)
        _uiState.value = state.copy(
            currentIndex = clamped, selectedAnswer = "",
            multiSelected = emptySet(), textInput = "",
            showResult = state.mode == QuestionMode.MEMORIZE,
            isCorrect = null
        )
    }

    fun previous() { goTo(_uiState.value.currentIndex - 1) }
    fun next() { goTo(_uiState.value.currentIndex + 1) }

    fun selectSingle(answer: String) {
        if (_uiState.value.showResult) return
        _uiState.value = _uiState.value.copy(selectedAnswer = answer)
    }

    fun toggleMulti(option: String) {
        if (_uiState.value.showResult) return
        val current = _uiState.value.multiSelected.toMutableSet()
        if (current.contains(option)) current.remove(option) else current.add(option)
        _uiState.value = _uiState.value.copy(multiSelected = current, selectedAnswer = current.sorted().joinToString(""))
    }

    fun updateTextInput(text: String) {
        if (_uiState.value.showResult) return
        _uiState.value = _uiState.value.copy(textInput = text)
    }

    fun confirmAnswer() {
        val state = _uiState.value
        val q = state.currentQuestion ?: return

        val userAnswer = when (q.type) {
            1, 3, 6 -> state.selectedAnswer
            2 -> state.multiSelected.sorted().joinToString("")
            4, 5 -> state.textInput.trim()
            7 -> state.selectedAnswer
            else -> state.selectedAnswer
        }
        if (userAnswer.isBlank()) return

        val isCorrect = userAnswer.equals(q.answer, ignoreCase = true)
        if (state.mode == QuestionMode.EXAM) {
            viewModelScope.launch(Dispatchers.IO) {
                repo.saveRecord(ExamRecord(
                    questionId = q.id, subjectId = q.subjectId,
                    userAnswer = userAnswer, isCorrect = isCorrect,
                    mode = "exam", examSessionId = state.sessionId
                ))
            }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                repo.saveRecord(ExamRecord(
                    questionId = q.id, subjectId = q.subjectId,
                    userAnswer = userAnswer, isCorrect = isCorrect,
                    isWrongBook = !isCorrect, mode = "memorize"
                ))
            }
        }
        _uiState.value = state.copy(showResult = true, isCorrect = isCorrect,
            correctCount = state.correctCount + if (isCorrect) 1 else 0)
    }

    fun toggleFavorite() {
        val q = _uiState.value.currentQuestion ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.toggleFavorite(q.id, q.subjectId) }
    }

    fun finish() {
        val state = _uiState.value
        timerJob?.cancel()
        _uiState.value = state.copy(isFinished = true,
            score = if (state.totalQuestions > 0) state.correctCount * 100 / state.totalQuestions else 0)
    }

    override fun onCleared() { timerJob?.cancel(); super.onCleared() }
}
