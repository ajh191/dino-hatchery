package com.dinohatchery.domain.model

/**
 * 아이템 종류 (명세 6절 ItemInventoryEntity.itemType). 이름으로 저장되므로(D-029) 상수 이름은 바꾸지 않는다.
 *
 * - 가속 아이템(부화장 슬롯): 자동 망치 · 부화 물약 · 부화 망치
 * - 간식(16절 호감도): 나뭇잎 · 고기 · 열매. 결정(D-288): 같은 아이템 표에 넣고 [isSnack] 으로 나눈다
 *   → 상점 구매·보유 수량·클라우드 저장을 가속 아이템과 같은 길로 처리한다.
 */
enum class ItemType(val isSnack: Boolean = false) {
    AUTO_HAMMER,
    POTION,
    HATCH_HAMMER,
    SNACK_LEAF(isSnack = true),
    SNACK_MEAT(isSnack = true),
    SNACK_FRUIT(isSnack = true),
    ;

    companion object {
        /** 부화장 가속 아이템 슬롯 순서. */
        val BOOSTS: List<ItemType> = entries.filterNot { it.isSnack }

        /** 간식 (상점·간식 고르기 팝업 순서). */
        val SNACKS: List<ItemType> = entries.filter { it.isSnack }
    }
}
