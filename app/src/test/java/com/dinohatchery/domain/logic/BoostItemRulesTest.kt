package com.dinohatchery.domain.logic

import com.dinohatchery.domain.model.ItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoostItemRulesTest {

    @Test
    fun `부화 물약은 남은 탭의 30퍼센트를 버림해서 깎는다`() {
        assertEquals(30, BoostItemRules.potionTaps(100))
        assertEquals(17, BoostItemRules.potionTaps(58)) // 17.4
        assertEquals(3_000, BoostItemRules.potionTaps(10_000))
    }

    @Test
    fun `부화 물약은 최소 1탭이고 다 깬 알에는 0`() {
        assertEquals(1, BoostItemRules.potionTaps(3)) // 0.9 → 최소 1
        assertEquals(1, BoostItemRules.potionTaps(1))
        assertEquals(0, BoostItemRules.potionTaps(0))
    }

    @Test
    fun `부화 망치는 200탭, 자동 망치는 바로 깎지 않는다`() {
        assertEquals(200, BoostItemRules.instantTaps(ItemType.HATCH_HAMMER, 500))
        assertEquals(30, BoostItemRules.instantTaps(ItemType.POTION, 100))
        assertNull(BoostItemRules.instantTaps(ItemType.AUTO_HAMMER, 500))
    }
}
