package com.dinohatchery.domain.logic

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.Expedition
import com.dinohatchery.domain.model.ExpeditionBoard
import com.dinohatchery.domain.model.ExpeditionDinoChoice
import com.dinohatchery.domain.model.ExpeditionRewardPreview
import com.dinohatchery.domain.model.ExpeditionStartError
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.domain.model.Reward
import kotlin.random.Random

/**
 * 방치형 탐험대 파견 규칙 (FN-SHOP-003). 상태가 없는 순수 계산이다.
 *
 * 결정(D-152): 시간은 명세대로 기기 시간(벽시계)으로 잰다. 끝나는 시각 = 시작 시각 + 시간 × 1시간.
 * 기기 시간을 앞으로 돌리면 바로 끝나고, 뒤로 돌리면 남은 시간은 전체 시간을 넘지 않게 자른다.
 * 결정(D-151): 공룡은 종 단위로 다룬다(D-144). 보상을 받기 전까지 탐험 중이다.
 */
object ExpeditionRules {

    private const val PERCENT = 100

    fun durationMillis(durationHours: Int): Long = durationHours * GameConfig.Expedition.HOUR_MILLIS

    fun endAt(expedition: Expedition): Long = expedition.startAt + durationMillis(expedition.durationHours)

    fun isFinished(expedition: Expedition, now: Long): Boolean = now >= endAt(expedition)

    /** 남은 시간(ms). 끝났으면 0, 기기 시간을 뒤로 돌렸어도 전체 시간보다 길지 않다. */
    fun remainingMillis(expedition: Expedition, now: Long): Long =
        (endAt(expedition) - now).coerceIn(0L, durationMillis(expedition.durationHours))

    /** 지나간 비율 0.0~1.0 (진행 막대). */
    fun progressFraction(expedition: Expedition, now: Long): Float {
        val total = durationMillis(expedition.durationHours)
        if (total <= 0) return 1f
        return (total - remainingMillis(expedition, now)).toFloat() / total
    }

    /** 공룡 수 보너스를 더한 골드: 1마리 100%, 2마리 120%, 3마리 140% (D-019: 골드에만 적용). */
    fun gold(baseGold: Long, dinoCount: Int): Long {
        val extra = (dinoCount - GameConfig.Expedition.MIN_DINOS).coerceAtLeast(0)
        return baseGold * (PERCENT + GameConfig.Expedition.EXTRA_DINO_BONUS_PERCENT * extra) / PERCENT
    }

    /** 출발 전에 보여 줄 선물. 없는 시간이면 null. */
    fun preview(durationHours: Int, dinoCount: Int): ExpeditionRewardPreview? {
        val table = GameConfig.Expedition.rewardTable(durationHours) ?: return null
        return ExpeditionRewardPreview(
            gold = Reward.Gold(gold(table.gold, dinoCount)),
            guaranteed = table.guaranteed,
            chances = table.chance,
        )
    }

    /**
     * 실제로 받을 선물: 골드 + 반드시 받는 것 + 확률 보상(하나씩 [RewardRoller] 로 뽑는다).
     * 결정(D-152): 받는 순간에 한 번 뽑는다(출발할 때 정해 두지 않아 DB 스키마가 그대로다).
     */
    fun roll(durationHours: Int, dinoCount: Int, random: Random): List<Reward> {
        val preview = preview(durationHours, dinoCount) ?: return emptyList()
        return buildList {
            if (preview.gold.amount > 0) add(preview.gold)
            addAll(preview.guaranteed)
            preview.chances.forEach { chance -> RewardRoller.roll(chance, random)?.let(::add) }
        }
    }

    /** 탐험 중인 공룡 종 id (보상을 받기 전까지). */
    fun awayIds(expeditions: List<Expedition>): Set<String> = PlayCharacterRules.awayIds(expeditions)

    /** 탐험대가 가 있는 탐험지 id. */
    fun busyDestinations(expeditions: List<Expedition>): Set<String> =
        expeditions.asSequence().filterNot { it.claimed }.map { it.destinationId }.toSet()

    /**
     * 한 번에 고를 수 있는 공룡 수: 최대 3마리, 그리고 집에 1마리는 남긴다(D-151).
     * @param availableCount 보유 중이고 탐험 중이 아닌 공룡 종 수.
     */
    fun maxSelectable(availableCount: Int): Int =
        (availableCount - GameConfig.Expedition.MIN_DINOS_AT_HOME)
            .coerceAtMost(GameConfig.Expedition.MAX_DINOS)
            .coerceAtLeast(0)

    /** 보유 공룡(도감 순)과 탐험 중 여부. 보유 수 0 이하·카탈로그에 없는 기록은 뺀다. */
    fun dinoChoices(
        catalog: List<DinosaurSpecies>,
        owned: List<OwnedDinosaur>,
        expeditions: List<Expedition>,
    ): List<ExpeditionDinoChoice> {
        val countById = owned.filter { it.count > 0 }.associate { it.speciesId to it.count }
        val away = awayIds(expeditions)
        return catalog.filter { it.id in countById }.map { species ->
            ExpeditionDinoChoice(
                species = species,
                ownedCount = countById.getValue(species.id),
                isAway = species.id in away,
            )
        }
    }

    /** 탐험지 순서(GameConfig)대로 진행 중인 탐험을 붙인 판. */
    fun board(
        catalog: List<DinosaurSpecies>,
        owned: List<OwnedDinosaur>,
        expeditions: List<Expedition>,
    ): ExpeditionBoard {
        val active = expeditions.filterNot { it.claimed }
        return ExpeditionBoard(
            parties = GameConfig.Expedition.DESTINATION_IDS.map { id -> id to active.firstOrNull { it.destinationId == id } },
            dinos = dinoChoices(catalog, owned, active),
        )
    }

    /** 보낼 수 있으면 null, 아니면 이유. 저장 직전에 UseCase 가 지금 DB 상태로 부른다. */
    fun validate(
        destinationId: String,
        dinoIds: List<String>,
        durationHours: Int,
        catalog: List<DinosaurSpecies>,
        owned: List<OwnedDinosaur>,
        expeditions: List<Expedition>,
    ): ExpeditionStartError? {
        if (destinationId !in GameConfig.Expedition.DESTINATION_IDS) return ExpeditionStartError.UNKNOWN_DESTINATION
        if (durationHours !in GameConfig.Expedition.DURATION_HOURS) return ExpeditionStartError.INVALID_DURATION
        val count = dinoIds.size
        if (count !in GameConfig.Expedition.MIN_DINOS..GameConfig.Expedition.MAX_DINOS || dinoIds.toSet().size != count) {
            return ExpeditionStartError.INVALID_DINO_COUNT
        }
        val active = expeditions.filterNot { it.claimed }
        val parties = active.count { it.destinationId == destinationId }
        if (parties >= GameConfig.Expedition.MAX_PARTIES_PER_DESTINATION) return ExpeditionStartError.DESTINATION_BUSY
        val available = dinoChoices(catalog, owned, active).filterNot { it.isAway }.mapTo(HashSet()) { it.species.id }
        if (!available.containsAll(dinoIds)) return ExpeditionStartError.DINO_UNAVAILABLE
        if (count > maxSelectable(available.size)) return ExpeditionStartError.NO_DINO_LEFT_HOME
        return null
    }
}
