package com.exam.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.exam.app.data.db.dao.ExamRecordDao
import com.exam.app.data.db.dao.FavoriteDao
import com.exam.app.data.db.dao.QuestionDao
import com.exam.app.data.db.dao.SubjectDao
import com.exam.app.data.db.dao.SubjectDetailDao
import com.exam.app.data.db.entity.ExamRecord
import com.exam.app.data.db.entity.Favorite
import com.exam.app.data.db.entity.Question
import com.exam.app.data.db.entity.Subject

@Database(
    entities = [Subject::class, Question::class, ExamRecord::class, Favorite::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun questionDao(): QuestionDao
    abstract fun examRecordDao(): ExamRecordDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun subjectDetailDao(): SubjectDetailDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "exam_app.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
