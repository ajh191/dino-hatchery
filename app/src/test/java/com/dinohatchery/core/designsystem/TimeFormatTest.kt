package com.dinohatchery.core.designsystem

import com.dinohatchery.core.config.GameConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 남은 시간 나누기(D-159)와 GameConfig id ↔ 문자열 표가 빠짐없이 맞는지. */
class TimeFormatTest {

    private fun t(millis: Long) = RemainingTime.of(millis).let { Triple(it.hours, it.minutes, it.seconds) }

    @Test
    fun `1시간 이상은 시간과 분이고 분은 올림한다`() {
        assertEquals(Triple(8L, 0L, 0L), t(8 * 3_600_000L))
        assertEquals(Triple(3L, 12L, 0L), t(3 * 3_600_000L + 11 * 60_000L + 1))
        assertEquals(Triple(4L, 0L, 0L), t(3 * 3_600_000L + 59 * 60_000L + 30_000L))
        assertEquals(Triple(1L, 0L, 0L), t(3_600_000L))
    }

    @Test
    fun `1시간 밑은 분과 초이고 초는 올림해서 끝나기 전에는 0초가 아니다`() {
        assertEquals(Triple(0L, 59L, 59L), t(3_599_000L))
        assertEquals(Triple(0L, 12L, 30L), t(12 * 60_000L + 29_500L))
        assertEquals(Triple(0L, 0L, 1L), t(1))
        assertEquals(Triple(0L, 0L, 0L), t(0))
        assertEquals(Triple(0L, 0L, 0L), t(-5_000))
    }

    @Test
    fun `컬렉션 보상과 탐험지 이름 표가 GameConfig 와 1대1이다`() {
        assertEquals(GameConfig.Collections.ALL.map { it.id }.toSet(), CollectionNames.BY_ID.keys)
        assertEquals(GameConfig.Expedition.DESTINATION_IDS.toSet(), ExpeditionDestinations.BY_ID.keys)
        assertTrue(CollectionNames.BY_ID.values.toSet().size == CollectionNames.BY_ID.size)
    }
}
