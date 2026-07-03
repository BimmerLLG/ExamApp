package com.exam.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "questions",
    foreignKeys = [ForeignKey(
        entity = Subject::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId"), Index("type")]
)
data class Question(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val type: Int = 1,    // 1=单选, 2=多选, 3=判断, 4=填空
    val content: String,  // 题干
    val options: String,  // JSON: ["A. xxx","B. xxx","C. xxx","D. xxx"] 或 ["正确","错误"]
    val answer: String,   // 正确答案 (单选"A"/多选"AB"/判断"正确"/填空"答案文本")
    val explanation: String = "",
    val orderIndex: Int = 0
)
