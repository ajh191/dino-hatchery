package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 닉네임 규칙 (D-315). */
class NicknameRulesTest {

    private fun assertValid(expected: String, text: String) =
        assertEquals(text, NicknameCheck.Valid(expected), NicknameRules.check(text))

    private fun assertProblem(problem: NicknameProblem, text: String) =
        assertEquals(text, NicknameCheck.Invalid(problem), NicknameRules.check(text))

    @Test
    fun `한글·영어·숫자·빈칸을 쓸 수 있다`() {
        listOf("티라노대장", "Rex", "공룡 123", "티라노ㅋㅋ", "Dino 7").forEach { assertValid(it, it) }
    }

    @Test
    fun `앞뒤 빈칸은 빼고 이어진 빈칸은 하나로 줄인다`() {
        assertValid("공룡 대장", "  공룡   대장 ")
    }

    @Test
    fun `자모가 풀린 한글(NFD)은 합쳐서 글자 수를 센다`() {
        assertValid("공룡대장", "공룡대장")
    }

    @Test
    fun `너무 짧거나 길면 쓸 수 없다`() {
        assertProblem(NicknameProblem.TOO_SHORT, "")
        assertProblem(NicknameProblem.TOO_SHORT, "   ")
        assertProblem(NicknameProblem.TOO_SHORT, "룡")
        assertValid("가".repeat(GameConfig.Nickname.MAX_LENGTH), "가".repeat(GameConfig.Nickname.MAX_LENGTH))
        assertProblem(NicknameProblem.TOO_LONG, "가".repeat(GameConfig.Nickname.MAX_LENGTH + 1))
    }

    @Test
    fun `이메일·링크·그림 글자·줄바꿈은 쓸 수 없다`() {
        listOf("a@b.com", "dino.kr", "공룡🦖", "공룡!", "공룡\n대장", "<b>공룡").forEach {
            assertProblem(NicknameProblem.BAD_CHARACTER, it)
        }
    }

    @Test
    fun `전화번호처럼 숫자가 많으면 쓸 수 없다`() {
        assertProblem(NicknameProblem.TOO_MANY_DIGITS, "12345678")
        assertProblem(NicknameProblem.TOO_MANY_DIGITS, "공룡12345")
        assertProblem(NicknameProblem.TOO_LONG, "01012345678")
        assertProblem(NicknameProblem.BAD_CHARACTER, "010-1234")
        assertValid("공룡2026", "공룡2026")
    }

    @Test
    fun `클라우드에서 읽은 닉네임이 규칙에 맞지 않으면 없는 것으로 본다`() {
        assertEquals("티라노대장", NicknameRules.validOrNull("티라노대장"))
        assertNull(NicknameRules.validOrNull("a@b.com"))
        assertNull(NicknameRules.validOrNull(""))
        assertNull(NicknameRules.validOrNull(null))
    }
}
