package com.dinohatchery.data.asset

import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.ClearTarget
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.ability.RunnerAbility
import com.dinohatchery.domain.ability.RunnerAbilityParams
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.logic.runner.ObstacleKind
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** abilities.json 이 형식에 맞지 않을 때. 앱에 포함된 정적 파일이라 개발 중에 바로 드러나도록 실패시킨다. */
class AbilityCatalogException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * abilities.json 문자열 → 공룡별 능력 (명세 12-5·12-6). Android 의존성이 없어 JVM 단위 테스트로 검증한다.
 *
 * 형식: { "version": 1, "abilities": { speciesId: { name, description, trait, runnerAbilities: [ {type, params} ],
 * meteorBonus: {type, legendary} } } }. 결정(D-221): dinosaurs.json 처럼 version 으로 감싸고, 능력 이름·설명·"왜 이런 능력일까?"
 * 문장도 표 한 줄과 함께 json 에 둔다(공룡 상식처럼 정적 데이터).
 *
 * 형식 검사: 능력 1~2개, 같은 능력 두 번 금지, 액티브는 하나까지, 종류에 꼭 필요한 값(IGNORE_OBSTACLE 의 obstacle,
 * BONUS_ITEM 의 item), 수치 범위(0 보다 큼, 쿨타임 ≥ 지속시간). 30종이 빠짐없는지는 dinosaurs.json 과 맞춰 보는 [validateAgainst].
 */
object AbilityCatalogParser {

    private val json = Json { ignoreUnknownKeys = true }

    private const val MAX_RUNNER_ABILITIES = 2
    private const val MAX_PERCENT = 100

    fun parse(text: String): Map<String, DinoAbilities> {
        val catalog = try {
            json.decodeFromString<CatalogDto>(text)
        } catch (e: IllegalArgumentException) {
            // SerializationException(형식 오류, 모르는 enum 값 등)도 IllegalArgumentException 의 하위 타입이다.
            throw AbilityCatalogException("abilities.json 을 읽을 수 없어요: ${e.message}", e)
        }
        return catalog.abilities.mapValues { (id, dto) -> dto.toDomain(id).also(::validate) }
    }

    /**
     * 공룡 목록과 맞춰 본다: 모든 공룡이 능력을 가지고(빠짐없음), 모르는 speciesId 가 없다.
     * [legendaryIds] 는 전설 공룡 — 액티브 1 + 패시브 1 이고 운석 보너스가 강화(legendary)여야 한다. 나머지는 능력 1개.
     */
    fun validateAgainst(abilities: Map<String, DinoAbilities>, speciesIds: Set<String>, legendaryIds: Set<String>) {
        val missing = speciesIds - abilities.keys
        val unknown = abilities.keys - speciesIds
        ensure(missing.isEmpty()) { "능력이 없는 공룡이 있어요: $missing" }
        ensure(unknown.isEmpty()) { "모르는 공룡 id 예요: $unknown" }
        for ((id, a) in abilities) {
            if (id in legendaryIds) {
                ensure(a.runnerAbilities.size == 2 && a.activeAbility != null) { "$id: 전설은 액티브 1 + 패시브 1 이어야 해요" }
                ensure(a.meteorBonus.legendary) { "$id: 전설은 운석 보너스가 강화여야 해요" }
            } else {
                ensure(a.runnerAbilities.size == 1) { "$id: 러닝 능력은 1개여야 해요" }
                ensure(!a.meteorBonus.legendary) { "$id: 전설이 아니면 운석 보너스 강화가 없어요" }
            }
        }
    }

    private fun validate(a: DinoAbilities) {
        val id = a.speciesId
        ensure(a.name.isNotBlank() && a.description.isNotBlank() && a.trait.isNotBlank()) { "$id: 이름·설명·특징이 비어 있어요" }
        ensure(a.runnerAbilities.size in 1..MAX_RUNNER_ABILITIES) { "$id: 러닝 능력은 1~2개여야 해요" }
        val types = a.runnerAbilities.map { it.type }
        ensure(types.size == types.toSet().size) { "$id: 같은 능력이 두 번 있어요: $types" }
        ensure(types.count { it.isActive } <= 1) { "$id: 액티브 능력은 하나만 가질 수 있어요" }
        a.runnerAbilities.forEach { validate(id, it) }
    }

    private fun validate(id: String, ability: RunnerAbility) {
        val p = ability.params
        val where = "$id/${ability.type}"
        p.percent?.let { ensure(it in 1..MAX_PERCENT) { "$where: percent 는 1~100 이어야 해요" } }
        p.speedPercent?.let { ensure(it in 1 until MAX_PERCENT) { "$where: speedPercent 는 1~99 여야 해요" } }
        p.count?.let { ensure(it > 0) { "$where: count 는 0 보다 커야 해요" } }
        p.multiplier?.let { ensure(it > 1.0) { "$where: multiplier 는 1 보다 커야 해요" } }
        p.coinMultiplier?.let { ensure(it >= 1.0) { "$where: coinMultiplier 는 1 이상이어야 해요" } }
        p.durationSeconds?.let { ensure(it > 0.0) { "$where: durationSeconds 는 0 보다 커야 해요" } }
        p.cooldownSeconds?.let { ensure(it > 0.0) { "$where: cooldownSeconds 는 0 보다 커야 해요" } }
        when (ability.type) {
            RunnerAbilityType.IGNORE_OBSTACLE -> ensure(p.obstacle != null) { "$where: 어떤 장애물인지(obstacle) 있어야 해요" }
            RunnerAbilityType.BONUS_ITEM -> ensure(p.item != null) { "$where: 어떤 아이템인지(item) 있어야 해요" }
            else -> Unit
        }
        if (ability.type.isActive) {
            ensure(ability.cooldownSeconds >= ability.durationSeconds) { "$where: 쿨타임이 지속시간보다 짧아요" }
        }
    }

    private inline fun ensure(condition: Boolean, message: () -> String) {
        if (!condition) throw AbilityCatalogException(message())
    }

    @Serializable
    private data class CatalogDto(
        val version: Int,
        val abilities: Map<String, DinoAbilitiesDto>,
    )

    @Serializable
    private data class DinoAbilitiesDto(
        val name: String,
        val description: String,
        val trait: String,
        val runnerAbilities: List<RunnerAbilityDto>,
        val meteorBonus: MeteorBonusDto,
    ) {
        fun toDomain(speciesId: String) = DinoAbilities(
            speciesId = speciesId,
            name = name,
            description = description,
            trait = trait,
            runnerAbilities = runnerAbilities.map { it.toDomain() },
            meteorBonus = MeteorBonus(meteorBonus.type, meteorBonus.legendary),
        )
    }

    @Serializable
    private data class RunnerAbilityDto(
        val type: RunnerAbilityType,
        val params: ParamsDto = ParamsDto(),
    ) {
        fun toDomain() = RunnerAbility(
            type = type,
            params = RunnerAbilityParams(
                percent = params.percent,
                count = params.count,
                multiplier = params.multiplier,
                durationSeconds = params.durationSeconds,
                cooldownSeconds = params.cooldownSeconds,
                speedPercent = params.speedPercent,
                coinMultiplier = params.coinMultiplier,
                obstacle = params.obstacle,
                item = params.item,
                target = params.target,
            ),
        )
    }

    @Serializable
    private data class ParamsDto(
        val percent: Int? = null,
        val count: Int? = null,
        val multiplier: Double? = null,
        val durationSeconds: Double? = null,
        val cooldownSeconds: Double? = null,
        val speedPercent: Int? = null,
        val coinMultiplier: Double? = null,
        val obstacle: ObstacleKind? = null,
        val item: BonusItemKind? = null,
        val target: ClearTarget? = null,
    )

    @Serializable
    private data class MeteorBonusDto(
        val type: MeteorBonusType,
        val legendary: Boolean = false,
    )
}
