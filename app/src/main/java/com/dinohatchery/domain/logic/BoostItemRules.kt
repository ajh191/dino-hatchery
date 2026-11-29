package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.ItemType

/** 즉시 효과 가속 아이템이 깎는 탭 수 (FN-MAIN-004). 자동 망치는 [AutoHammerEngine] 이 계산한다. */
object BoostItemRules {

    /**
     * 부화 물약: 남은 탭의 30% (최소 1).
     * 결정: 소수점은 버린다(남은 58탭 → 17탭). 남은 탭이 0 이면 0.
     */
    fun potionTaps(remainingTaps: Int): Int {
        if (remainingTaps <= 0) return 0
        val percent = remainingTaps * GameConfig.Accelerator.POTION_REMAINING_PERCENT / PERCENT
        return percent.coerceAtLeast(GameConfig.Accelerator.POTION_MIN_TAPS)
    }

    /** 바로 깎는 탭 수. 자동 망치처럼 시간에 따라 깎는 아이템은 null. 남은 탭보다 많이 깎는 일은 HatchingEngine 이 막는다. */
    fun instantTaps(type: ItemType, remainingTaps: Int): Int? = when (type) {
        ItemType.AUTO_HAMMER -> null
        ItemType.POTION -> potionTaps(remainingTaps)
        ItemType.HATCH_HAMMER -> GameConfig.Accelerator.HATCH_HAMMER_TAPS
        // 간식은 부화 가속 아이템이 아니다(부화장 슬롯에 없다).
        ItemType.SNACK_LEAF, ItemType.SNACK_MEAT, ItemType.SNACK_FRUIT -> null
    }

    private const val PERCENT = 100
}
