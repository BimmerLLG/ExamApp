package com.exam.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favorites",
    foreignKeys = [ForeignKey(
        entity = Question::class,
        parentColumns = ["id"],
        childColumns = ["questionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("questionId"), Index("subjectId")]
)
data class Favorite(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val subjectId: Long,
    val createdAt: Long = System.currentTimeMillis()
)
