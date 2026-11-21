package com.dinohatchery.core.designsystem.ability

import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.RunnerAbilityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test

/** 능력 도트 아이콘: 모든 능력 종류에 12×12 아이콘이 있다(격자 크기가 틀리면 만들 때 실패한다). */
class AbilityIconsTest {

    @Test
    fun `모든 능력 종류에 아이콘이 있고 서로 다르다`() {
        val icons = RunnerAbilityType.entries.map { AbilityIcons.forType(it) }
        assertEquals(RunnerAbilityType.entries.size, icons.toSet().size)
    }

    @Test
    fun `특별 아이템 능력은 아이템에 따라 나뭇잎 또는 알 그림이다`() {
        assertEquals(AbilityIcons.Leaf, AbilityIcons.forType(RunnerAbilityType.BONUS_ITEM, BonusItemKind.LEAF))
        assertEquals(AbilityIcons.Egg, AbilityIcons.forType(RunnerAbilityType.BONUS_ITEM, BonusItemKind.EGG))
        assertNotSame(AbilityIcons.Leaf, AbilityIcons.Egg)
        BonusItemKind.entries.forEach { AbilityIcons.forBonusItem(it) }
    }

    @Test
    fun `보호막과 부활 개수 아이콘이 있다`() {
        assertEquals(AbilityIcons.Shield, AbilityIcons.forType(RunnerAbilityType.START_SHIELD))
        assertEquals(AbilityIcons.Bubble, AbilityIcons.forType(RunnerAbilityType.REVIVE))
    }
}
