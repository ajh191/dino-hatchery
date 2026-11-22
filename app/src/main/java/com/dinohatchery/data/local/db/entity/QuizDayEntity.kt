package com.dinohatchery.data.local.db.entity

import androidx.room.Entity

/**
 * [FN-ECON-001] 오늘의 퀴즈 푼 기록. 한 행 = 한 문제. 행이 없으면 아직 풀지 않은 것.
 * 문제 자체는 저장하지 않는다(날짜 시드로 다시 만든다, QuizGenerator). (dateKey, questionIndex) 가 키라
 * 같은 문제는 하루에 한 번만 기록된다(중복 수령 불가).
 * @param answered 결정: 행이 있으면 늘 true(명세 필드 그대로 둔다).
 */
@Entity(tableName = "quiz_day", primaryKeys = ["dateKey", "questionIndex"])
data class QuizDayEntity(
    val dateKey: String,
    val questionIndex: Int,
    val answered: Boolean,
    val correct: Boolean,
)
