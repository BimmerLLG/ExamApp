package com.exam.app.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.exam.app.ExamApp
import com.exam.app.data.db.entity.Subject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class SubjectDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as ExamApp).repository

    private val _subject = MutableStateFlow<Subject?>(null)
    val subject: StateFlow<Subject?> = _subject.asStateFlow()

    val wrongCount = MutableStateFlow(0)
    val favoriteCount = MutableStateFlow(0)
    val masteredCount = MutableStateFlow(0)
    val totalCount = MutableStateFlow(0)

    fun load(subjectId: Long) {
        viewModelScope.launch {
            _subject.value = repo.getSubject(subjectId)
            launch { repo.wrongCount(subjectId).collect { wrongCount.value = it } }
            launch { repo.favoriteCount(subjectId).collect { favoriteCount.value = it } }
            launch { repo.masteredCount(subjectId).collect { masteredCount.value = it } }
            launch { repo.totalCount(subjectId).collect { totalCount.value = it } }
        }
    }
}
