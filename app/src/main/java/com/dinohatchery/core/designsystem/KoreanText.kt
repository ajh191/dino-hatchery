package com.dinohatchery.core.designsystem

/**
 * 한국어 받침 판별 (순수 Kotlin). "정답은 백악기예요 / 초식이에요" 처럼 낱말에 따라 바뀌는 말끝을 고를 때 쓴다.
 * 결정: 낱말의 마지막 한글 글자를 본다(괄호·숫자·영문은 건너뛴다 — "아르카이옵테릭스(시조새)" → "새").
 * 한글이 없으면 받침 없음으로 본다.
 */
fun hasFinalConsonant(word: String): Boolean {
    val last = word.lastOrNull { it in HANGUL_FIRST..HANGUL_LAST } ?: return false
    return (last - HANGUL_FIRST) % FINAL_CONSONANT_COUNT != 0
}

private const val HANGUL_FIRST = '가'
private const val HANGUL_LAST = '힣'

/** 한글 음절 = (초성 × 21 + 중성) × 28 + 종성. 종성 0 = 받침 없음. */
private const val FINAL_CONSONANT_COUNT = 28
