package com.exam.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exam_records",
    foreignKeys = [ForeignKey(
        entity = Question::class,
        parentColumns = ["id"],
        childColumns = ["questionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("questionId"), Index("subjectId")]
)
data class ExamRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val subjectId: Long,
    val userAnswer: String,
    val isCorrect: Boolean,
    val isWrongBook: Boolean = false,
    val mode: String = "practice", // "practice" 练习 / "exam" 考试
    val examSessionId: String = "",
    val answeredAt: Long = System.currentTimeMillis()
)
