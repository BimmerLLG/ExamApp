package com.exam.app.data.db.dao

import androidx.room.*
import com.exam.app.data.db.entity.ExamRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamRecordDao {
    @Query("SELECT * FROM exam_records WHERE subjectId = :subjectId ORDER BY answeredAt DESC")
    fun getBySubject(subjectId: Long): Flow<List<ExamRecord>>

    @Query("SELECT * FROM exam_records WHERE isWrongBook = 1 AND subjectId = :subjectId ORDER BY answeredAt DESC")
    fun getWrongBySubject(subjectId: Long): Flow<List<ExamRecord>>

    @Query("SELECT DISTINCT questionId FROM exam_records WHERE isWrongBook = 1 AND subjectId = :subjectId")
    suspend fun getWrongQuestionIds(subjectId: Long): List<Long>

    @Query("SELECT COUNT(*) FROM exam_records WHERE subjectId = :subjectId AND mode = :mode")
    fun countBySubject(subjectId: Long, mode: String): Flow<Int>

    @Query("SELECT SUM(CASE WHEN isCorrect = 1 THEN 1 ELSE 0 END) * 1.0 / COUNT(*) FROM exam_records WHERE subjectId = :subjectId")
    fun accuracyBySubject(subjectId: Long): Flow<Double?>

    @Query("SELECT * FROM exam_records WHERE examSessionId = :sessionId ORDER BY answeredAt")
    suspend fun getBySession(sessionId: String): List<ExamRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ExamRecord): Long

    @Query("DELETE FROM exam_records WHERE questionId = :questionId AND isWrongBook = 1")
    suspend fun removeFromWrongBook(questionId: Long)
}
