package com.exam.app.ui.subject

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.exam.app.ExamApp
import com.exam.app.data.db.entity.Subject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SubjectViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as ExamApp).repository

    val subjects: StateFlow<List<Subject>> = repo.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showDialog = MutableStateFlow(false)
    val showDialog: StateFlow<Boolean> = _showDialog.asStateFlow()

    private val _dialogSubject = MutableStateFlow(Subject(name = ""))
    val dialogSubject: StateFlow<Subject> = _dialogSubject.asStateFlow()

    fun showNewSubjectDialog() {
        _dialogSubject.value = Subject(name = "")
        _showDialog.value = true
    }

    fun dismissDialog() { _showDialog.value = false }

    fun saveSubject(name: String, description: String) {
        viewModelScope.launch {
            repo.saveSubject(Subject(name = name, description = description))
            _showDialog.value = false
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch { repo.deleteSubject(subject.id) }
    }

    fun getQuestionCount(subjectId: Long): StateFlow<Int> {
        val flow = MutableStateFlow(0)
        viewModelScope.launch {
            repo.countQuestions(subjectId).collect { flow.value = it }
        }
        return flow.asStateFlow()
    }
}
