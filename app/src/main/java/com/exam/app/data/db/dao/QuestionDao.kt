package com.exam.app.data.db.dao

import androidx.room.*
import com.exam.app.data.db.entity.Question
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE subjectId = :subjectId ORDER BY orderIndex")
    fun getBySubject(subjectId: Long): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun getById(id: Long): Question?

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId ORDER BY orderIndex")
    suspend fun getBySubjectSync(subjectId: Long): List<Question>

    @Query("SELECT COUNT(*) FROM questions WHERE subjectId = :subjectId")
    fun countBySubject(subjectId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<Question>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(question: Question): Long

    @Update
    suspend fun update(question: Question)

    @Delete
    suspend fun delete(question: Question)

    @Query("DELETE FROM questions WHERE subjectId = :subjectId")
    suspend fun deleteBySubject(subjectId: Long)
}
