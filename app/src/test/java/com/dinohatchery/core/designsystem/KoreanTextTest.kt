package com.dinohatchery.core.designsystem

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KoreanTextTest {

    @Test
    fun `받침이 있으면 true (정답은 ○○이에요)`() {
        listOf("초식", "육식", "잡식", "몽골", "미국", "백악기 공룡").forEach { assertTrue(it, hasFinalConsonant(it)) }
    }

    @Test
    fun `받침이 없으면 false (정답은 ○○예요)`() {
        listOf("쥐라기", "백악기", "트라이아스기", "우리나라", "벨로키랍토르", "트리케라톱스").forEach {
            assertFalse(it, hasFinalConsonant(it))
        }
    }

    @Test
    fun `괄호·숫자는 건너뛰고 마지막 한글을 본다`() {
        assertFalse(hasFinalConsonant("아르카이옵테릭스(시조새)"))
        assertTrue(hasFinalConsonant("공룡 3"))
        assertFalse(hasFinalConsonant("ABC"))
    }
}
