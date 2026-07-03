package com.exam.app

import android.app.Application
import com.exam.app.data.ai.AiSettings
import com.exam.app.data.db.AppDatabase
import com.exam.app.data.repository.ExamRepository

class ExamApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    val repository by lazy { ExamRepository(database) }

    override fun onCreate() {
        super.onCreate()
        AiSettings.init(this)
    }
}
