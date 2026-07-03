package com.exam.app.data.db.dao

import androidx.room.*
import com.exam.app.data.db.entity.Favorite
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites WHERE subjectId = :subjectId ORDER BY createdAt DESC")
    fun getBySubject(subjectId: Long): Flow<List<Favorite>>

    @Query("SELECT COUNT(*) FROM favorites WHERE subjectId = :subjectId")
    fun countBySubject(subjectId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM favorites WHERE questionId = :questionId")
    suspend fun exists(questionId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: Favorite): Long

    @Query("DELETE FROM favorites WHERE questionId = :questionId")
    suspend fun deleteByQuestion(questionId: Long)

    @Query("SELECT questionId FROM favorites WHERE subjectId = :subjectId")
    suspend fun getQuestionIds(subjectId: Long): List<Long>
}
