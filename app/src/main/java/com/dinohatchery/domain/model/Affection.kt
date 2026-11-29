package com.dinohatchery.domain.model

import com.dinohatchery.core.config.GameConfig

/**
 * 보유한 공룡 한 마리의 호감도 (명세 16절, AffectionEntity). 미획득 공룡은 호감도가 없다.
 *
 * @param points 누적 호감도 점수. 하트 5 의 기준([GameConfig.Affection.MAX_POINTS])보다 커지지 않는다.
 * @param level 하트 단계 1~5. 점수로 정해지고 절대 내려가지 않는다.
 * @param rewardedLevel 단계 보상(다이아·상식)을 이미 준 가장 높은 단계. 같은 단계 보상을 두 번 주지 않는 기준이다.
 *   처음 부화했을 때 하트 1 이고 하트 1 에는 보상이 없으므로 1 에서 시작한다.
 */
data class Affection(
    val speciesId: String,
    val points: Int,
    val level: Int,
    val rewardedLevel: Int,
) {
    val isMaxed: Boolean get() = level >= GameConfig.Affection.MAX_LEVEL

    companion object {
        /** 처음 부화했을 때(그리고 기록이 없는 보유 공룡): 하트 1, 점수 0. */
        fun initial(speciesId: String): Affection = Affection(
            speciesId = speciesId,
            points = 0,
            level = GameConfig.Affection.START_LEVEL,
            rewardedLevel = GameConfig.Affection.START_LEVEL,
        )
    }
}

/** 하트 단계가 하나 오를 때 주는 보상. [unlockedFactIndex] = 새로 열리는 상식(facts 의 번호), 없으면 null. */
data class AffectionLevelUp(
    val level: Int,
    val diamonds: Long,
    val unlockedFactIndex: Int?,
)

/**
 * 호감도를 더한 결과. [gained] 는 실제로 오른 점수(하트 5 면 0).
 * [levelUps] 는 이번에 처음 받는 단계 보상(낮은 단계부터). 비어 있으면 단계가 오르지 않았다.
 */
data class AffectionChange(
    val before: Affection,
    val after: Affection,
    val gained: Int,
    val levelUps: List<AffectionLevelUp>,
) {
    val speciesId: String get() = after.speciesId
    val diamonds: Long get() = levelUps.sumOf { it.diamonds }
}

/** 간식 3종 (명세 16-2). [item] = 인벤토리에 저장되는 아이템. */
enum class Snack(val item: ItemType) {
    LEAF(ItemType.SNACK_LEAF),
    MEAT(ItemType.SNACK_MEAT),
    FRUIT(ItemType.SNACK_FRUIT),
    ;

    companion object {
        fun of(item: ItemType): Snack? = entries.firstOrNull { it.item == item }
    }
}

/** 간식을 줬을 때 공룡의 반응. */
sealed interface SnackReaction {
    /** 먹는다 → 호감도 +[points]. */
    data class Eats(val points: Int) : SnackReaction

    /** 식성에 맞지 않아 먹지 않는다. [favorite] = 좋아하는 간식(알려 준다). 간식·호감도는 그대로. */
    data class Refuses(val favorite: Snack) : SnackReaction
}

/** 호감도가 오른 곳. 소리·결과 화면 문구가 곳마다 다르다. */
enum class AffectionSource { PET, SNACK, RUN, METEOR, EXPEDITION }
