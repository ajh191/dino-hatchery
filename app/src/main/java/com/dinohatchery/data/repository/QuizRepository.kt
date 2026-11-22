package com.dinohatchery.data.repository

import com.dinohatchery.data.local.db.dao.QuizDayDao
import com.dinohatchery.data.local.db.entity.QuizDayEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** [FN-ECON-001] 오늘의 퀴즈 푼 기록 저장소. */
interface QuizRepository {
    /** 문제 번호 → 맞혔는지. 키가 없으면 아직 풀지 않았다. */
    fun answers(dateKey: String): Flow<Map<Int, Boolean>>

    /** 처음 푼 문제면 true. 이미 풀었으면 아무것도 바꾸지 않고 false(한 문제는 하루에 한 번만). */
    suspend fun recordAnswer(dateKey: String, questionIndex: Int, correct: Boolean): Boolean

    /** [dateKey] 가 아닌 날의 기록을 지운다. */
    suspend fun deleteOtherDays(dateKey: String)
}

class RoomQuizRepository @Inject constructor(
    private val dao: QuizDayDao,
) : QuizRepository {

    override fun answers(dateKey: String): Flow<Map<Int, Boolean>> =
        dao.observe(dateKey).map { rows -> rows.filter { it.answered }.associate { it.questionIndex to it.correct } }

    override suspend fun recordAnswer(dateKey: String, questionIndex: Int, correct: Boolean): Boolean =
        dao.insertIgnore(QuizDayEntity(dateKey, questionIndex, answered = true, correct = correct)) != -1L

    override suspend fun deleteOtherDays(dateKey: String) = dao.deleteOtherDays(dateKey)
}
