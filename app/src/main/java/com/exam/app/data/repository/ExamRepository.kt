package com.exam.app.data.repository

import com.exam.app.data.db.dao.*
import com.exam.app.data.db.entity.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ExamRepository(private val db: com.exam.app.data.db.AppDatabase) {
    private val subjectDao: SubjectDao = db.subjectDao()
    private val questionDao: QuestionDao = db.questionDao()
    private val examRecordDao: ExamRecordDao = db.examRecordDao()
    private val favoriteDao: FavoriteDao = db.favoriteDao()
    private val subjectDetailDao: SubjectDetailDao = db.subjectDetailDao()

    // ---------- Subject ----------
    val allSubjects: Flow<List<Subject>> = subjectDao.getAll()

    suspend fun getSubject(id: Long): Subject? = subjectDao.getById(id)

    suspend fun saveSubject(subject: Subject): Long = subjectDao.insert(subject)

    suspend fun deleteSubject(id: Long) = subjectDao.deleteById(id)

    // ---------- Question ----------
    fun getQuestions(subjectId: Long): Flow<List<Question>> = questionDao.getBySubject(subjectId)

    suspend fun getQuestionsSync(subjectId: Long): List<Question> = questionDao.getBySubjectSync(subjectId)

    suspend fun getQuestion(id: Long): Question? = questionDao.getById(id)

    suspend fun addQuestions(questions: List<Question>) = questionDao.insertAll(questions)

    suspend fun deleteQuestionsBySubject(subjectId: Long) = questionDao.deleteBySubject(subjectId)

    fun countQuestions(subjectId: Long): Flow<Int> = questionDao.countBySubject(subjectId)

    // ---------- Exam Record ----------
    suspend fun saveRecord(record: ExamRecord): Long = examRecordDao.insert(record)

    fun getWrongQuestionIds(subjectId: Long): suspend () -> List<Long> = { examRecordDao.getWrongQuestionIds(subjectId) }

    suspend fun removeFromWrongBook(questionId: Long) = examRecordDao.removeFromWrongBook(questionId)

    fun getWrongRecords(subjectId: Long): Flow<List<ExamRecord>> = examRecordDao.getWrongBySubject(subjectId)

    fun getRecordCount(subjectId: Long, mode: String): Flow<Int> = examRecordDao.countBySubject(subjectId, mode)

    fun getAccuracy(subjectId: Long): Flow<Double?> = examRecordDao.accuracyBySubject(subjectId)

    suspend fun getSessionRecords(sessionId: String): List<ExamRecord> = examRecordDao.getBySession(sessionId)

    // ---------- Favorite ----------
    fun getFavoriteQuestionIds(subjectId: Long): Flow<List<Favorite>> = favoriteDao.getBySubject(subjectId)

    fun countFavorites(subjectId: Long): Flow<Int> = favoriteDao.countBySubject(subjectId)

    suspend fun isFavorite(questionId: Long): Boolean = favoriteDao.exists(questionId) > 0

    suspend fun toggleFavorite(questionId: Long, subjectId: Long) {
        if (favoriteDao.exists(questionId) > 0) {
            favoriteDao.deleteByQuestion(questionId)
        } else {
            favoriteDao.insert(Favorite(questionId = questionId, subjectId = subjectId))
        }
    }

    suspend fun getFavoriteQuestionIdsSync(subjectId: Long): List<Long> = favoriteDao.getQuestionIds(subjectId)

    // ---------- Subject Detail Stats ----------
    fun wrongCount(subjectId: Long): Flow<Int> = subjectDetailDao.wrongCount(subjectId)

    fun favoriteCount(subjectId: Long): Flow<Int> = subjectDetailDao.favoriteCount(subjectId)

    fun masteredCount(subjectId: Long): Flow<Int> = subjectDetailDao.masteredCount(subjectId)

    fun totalCount(subjectId: Long): Flow<Int> = subjectDetailDao.totalCount(subjectId)

    // ---------- Exam Session ----------
    fun generateSessionId(): String = UUID.randomUUID().toString().take(8)
}
