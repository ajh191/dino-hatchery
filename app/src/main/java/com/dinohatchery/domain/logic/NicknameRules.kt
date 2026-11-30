package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import java.text.Normalizer

/** 닉네임을 쓸 수 없는 이유. 화면이 아이가 읽기 쉬운 문구로 바꿔 보여 준다. */
enum class NicknameProblem {
    TOO_SHORT,
    TOO_LONG,

    /** 한글·영어·숫자·빈칸이 아닌 글자(@, . 같은 기호나 그림 글자). */
    BAD_CHARACTER,

    /** 숫자가 너무 많다(전화번호를 쓰지 않게). */
    TOO_MANY_DIGITS,
}

sealed interface NicknameCheck {
    /** @param nickname 앞뒤 빈칸을 빼고 다듬은, 저장할 닉네임. */
    data class Valid(val nickname: String) : NicknameCheck
    data class Invalid(val problem: NicknameProblem) : NicknameCheck
}

/**
 * 닉네임 규칙 (Google 로그인 사용자). 순수 Kotlin.
 *
 * 결정(D-315): 아이가 개인정보를 적지 않게 기호(이메일·링크)를 막고 숫자 수를 제한한다(전화번호).
 * 닉네임은 본인 화면에만 보이고 다른 사람에게 보이지 않아서(친구·순위 기능 없음) 나쁜 말 거르기는 두지 않는다.
 */
object NicknameRules {

    fun check(text: String): NicknameCheck {
        val nickname = clean(text)
        val problem = when {
            nickname.any { !isAllowed(it) } -> NicknameProblem.BAD_CHARACTER
            nickname.length < GameConfig.Nickname.MIN_LENGTH -> NicknameProblem.TOO_SHORT
            nickname.length > GameConfig.Nickname.MAX_LENGTH -> NicknameProblem.TOO_LONG
            nickname.count { it in '0'..'9' } > GameConfig.Nickname.MAX_DIGITS -> NicknameProblem.TOO_MANY_DIGITS
            else -> return NicknameCheck.Valid(nickname)
        }
        return NicknameCheck.Invalid(problem)
    }

    /** 클라우드에서 읽은 닉네임. 규칙에 맞지 않으면(깨진 기록 등) 없는 것으로 본다. */
    fun validOrNull(saved: String?): String? = saved?.let { (check(it) as? NicknameCheck.Valid)?.nickname }

    /** 글자 수를 셀 때 쓰는 다듬기: 자모가 풀린 한글은 합치고(NFC), 앞뒤 빈칸을 빼고, 이어진 빈칸은 하나로. */
    fun clean(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFC).trim().replace(SPACES, " ")

    private fun isAllowed(c: Char): Boolean =
        c == ' ' ||
            c in 'a'..'z' ||
            c in 'A'..'Z' ||
            c in '0'..'9' ||
            c in '가'..'힣' || // 가 ~ 힣
            c in 'ㄱ'..'ㅣ' // ㄱ ~ ㅣ ("ㅋㅋ" 처럼 쓰는 낱자)

    private val SPACES = Regex(" +")
}
