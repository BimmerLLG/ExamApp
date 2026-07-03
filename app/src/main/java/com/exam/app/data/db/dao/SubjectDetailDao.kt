package com.exam.app.data.db.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDetailDao {
    @Query("SELECT COUNT(DISTINCT questionId) FROM exam_records WHERE isWrongBook = 1 AND subjectId = :subjectId")
    fun wrongCount(subjectId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM favorites WHERE subjectId = :subjectId")
    fun favoriteCount(subjectId: Long): Flow<Int>

    @Query("SELECT COUNT(DISTINCT questionId) FROM exam_records WHERE isCorrect = 1 AND subjectId = :subjectId")
    fun masteredCount(subjectId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE subjectId = :subjectId")
    fun totalCount(subjectId: Long): Flow<Int>
}
