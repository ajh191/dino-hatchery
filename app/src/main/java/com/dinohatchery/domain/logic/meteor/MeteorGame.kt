package com.dinohatchery.domain.logic.meteor

import com.dinohatchery.core.config.GameConfig.Meteor
import com.dinohatchery.domain.ability.MeteorBonusCalculator
import com.dinohatchery.domain.ability.MeteorPoint
import com.dinohatchery.domain.ability.MeteorTapDamage
import com.dinohatchery.domain.ability.MeteorWeakSpot
import com.dinohatchery.domain.logic.TapRateLimiter
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.MeteorRunResult

/** 운석 부수기 한 판의 단계. */
enum class MeteorPhase {
    /** 첫 탭(또는 쉬었다가 다시 누를 탭)을 기다린다. 시간이 흐르지 않는다. */
    READY,

    /** 시간이 흐르고 탭을 받는다. */
    PLAYING,

    /** 쉬는 중(앱이 화면 밖으로 감·일시정지). 시간이 흐르지 않는다. */
    PAUSED,

    /** 제한 시간 안에 부쉈다. */
    BROKEN,

    /** 못 부수고 시간이 다 됐다. */
    TIME_UP,
}

/** 운석을 한 번 누른 결과. */
sealed interface MeteorTapResult {
    /** 쉬는 중·끝난 뒤이거나 1초 20회 제한에 걸려 무시했다. 화면은 아무 반응도 하지 않는다. */
    data object Ignored : MeteorTapResult

    /**
     * 단단함을 줄였다. [crackStageChanged] 면 균열 그림이 바뀌었다(강한 흔들림 + 균열 효과음).
     * [weakSpotHit] 면 약점을 눌렀고(WEAK_SPOT), [comboStageUp] 면 콤보 단계가 올랐다(COMBO).
     */
    data class Hit(
        val crackStageChanged: Boolean,
        val weakSpotHit: Boolean = false,
        val comboStageUp: Boolean = false,
    ) : MeteorTapResult

    /** 이 탭으로 부쉈다. */
    data object Broken : MeteorTapResult

    /** 누른 순간 이미 시간이 다 됐다(탭은 세지 않는다). */
    data object TimeUp : MeteorTapResult
}

/**
 * 운석 부수기 규칙 (FN-GAME-002). Android 를 모르는 순수 Kotlin 이라 시각(ms)을 넣어서 테스트한다.
 *
 * - 15초 제한, 단단함 120, 탭 1회 = 1 감소. 탭은 알과 같은 [TapRateLimiter](최근 1초 20회)를 받는다.
 * - 결정: 첫 탭에 시간이 흐르기 시작하고, 그 탭도 1 로 센다(아이가 준비되기 전에 시간이 줄지 않게).
 * - 결정: 쉬는 동안(앱이 화면 밖·일시정지)은 시간을 세지 않는다. 쉬었다 이어 할 때도 다음 탭에서 다시 흐른다.
 * - 결정: 시간은 [advance] 를 부를 때마다 흐른 만큼 더하되 한 번에 [maxStepMillis] 까지만 더한다
 *   → 화면이 잠깐 멈췄다 돌아와도 타이머가 한꺼번에 줄지 않는다(러너 D-081 과 같은 이유).
 * - 시간이 다 된 순간의 탭은 세지 않는다: 탭마다 먼저 시간을 반영하고 판정한다.
 * - 시각은 단조 증가 시계(Clock.elapsedRealtimeMillis)를 넣어야 한다. 스레드 안전하지 않다(메인 스레드 전용).
 *
 * 공룡 보너스(명세 12-4)는 [bonus] 계산기에게만 묻는다: 탭 피해(WEAK_SPOT·COMBO·FINISHER·BITE), 약점([weakSpot]),
 * 콤보([combo]), 마무리 구간([isFinisherActive]), 제한 시간(TIME), 자동 탭(HELPER), 성공 골드(REWARD).
 * 게임에는 보너스 종류별 if 문이 없다.
 * - HELPER: 플레이 시간이 간격(1초)의 배수를 지날 때마다 [advance] 안에서 한 번씩 두드린다(20회/초 제한과 별개).
 *   결정(D-227): 제한 시간이 끝나는 바로 그 순간의 자동 탭은 세지 않는다(사람 탭과 같은 규칙). 몇 번 두드렸는지는
 *   [drainHelperHits] 로 꺼내 화면이 "공룡이 대신 두드리는" 연출을 한다.
 */
class MeteorGame(
    val durability: Int = Meteor.DURABILITY,
    private val bonus: MeteorBonusCalculator = MeteorBonusCalculator(),
    val timeLimitMillis: Long = bonus.timeLimitMillis,
    private val maxStepMillis: Long = Meteor.MAX_STEP_MILLIS,
    private val rateLimiter: TapRateLimiter = TapRateLimiter(),
) {
    init {
        require(durability > 0) { "단단함은 1 이상이어야 해요: $durability" }
        require(timeLimitMillis > 0) { "제한 시간은 0 보다 커야 해요: $timeLimitMillis" }
        require(maxStepMillis > 0) { "한 번에 계산하는 시간은 0 보다 커야 해요: $maxStepMillis" }
    }

    /** 지금까지 자동으로 두드린 횟수(HELPER). */
    private var helperTaps = 0

    /** 아직 화면에 알리지 않은 자동 탭 수. */
    private var pendingHelperHits = 0

    /** 지난번 이후 공룡이 자동으로 두드린 횟수(HELPER 연출용). */
    fun drainHelperHits(): Int = pendingHelperHits.also { pendingHelperHits = 0 }

    var phase: MeteorPhase = MeteorPhase.READY
        private set

    var remainingDurability: Int = durability
        private set

    /** 실제로 흐른 플레이 시간(ms, 쉬는 시간 제외). */
    var playedMillis: Long = 0L
        private set

    /** 마지막으로 시간을 반영한 시각. [MeteorPhase.PLAYING] 동안만 뜻이 있다. */
    private var lastAdvanceAt: Long = 0L

    val remainingMillis: Long get() = (timeLimitMillis - playedMillis).coerceAtLeast(0L)

    /** 첫 탭으로 시작했는지. [MeteorPhase.READY] 에서 "처음 시작" 과 "쉬었다 이어 하기" 를 구분한다. */
    var hasStarted: Boolean = false
        private set

    val isOver: Boolean get() = phase == MeteorPhase.BROKEN || phase == MeteorPhase.TIME_UP

    /** 남은 단단함 구간마다 바뀌는 균열 그림 (D-020: 알과 같은 3단계). */
    val crackStage: CrackStage get() = crackStageOf(remainingDurability)

    /**
     * 지금 보이는 약점(WEAK_SPOT). 두드릴 수 있을 때(시작 전·이어 하기를 기다리는 중 포함)만 있다.
     * 시작 전에는 첫 약점이 시간이 흐를 때까지 기다려 준다 → 첫 탭으로 약점을 눌러도 된다.
     */
    val weakSpot: MeteorWeakSpot?
        get() = if (phase == MeteorPhase.READY || phase == MeteorPhase.PLAYING) bonus.weakSpotAt(playedMillis) else null

    /** 지금 콤보 수(COMBO). 0.4초 넘게 쉬거나 끝나면 0. */
    val combo: Int get() = if (isOver) 0 else bonus.comboAt(playedMillis)

    /** 마무리 구간인지(FINISHER, 남은 단단함 30% 이하). */
    val isFinisherActive: Boolean get() = bonus.isFinisherActive(remainingDurability, durability)

    /**
     * 운석을 누른다.
     * @param point 누른 곳(운석 칸 한 변에 대한 비율). 약점(WEAK_SPOT)에 맞았는지 볼 때 쓴다. null 이면 위치를 모른다.
     */
    fun tap(nowMillis: Long, point: MeteorPoint? = null): MeteorTapResult {
        when (phase) {
            MeteorPhase.READY -> {
                phase = MeteorPhase.PLAYING
                hasStarted = true
                lastAdvanceAt = nowMillis
            }
            MeteorPhase.PLAYING -> {
                if (advance(nowMillis)) return MeteorTapResult.TimeUp
                // 그 사이 공룡이 자동으로 두드려 부쉈다.
                if (phase == MeteorPhase.BROKEN) return MeteorTapResult.Broken
            }
            MeteorPhase.PAUSED, MeteorPhase.BROKEN, MeteorPhase.TIME_UP -> return MeteorTapResult.Ignored
        }
        if (!rateLimiter.tryAcquire(nowMillis)) return MeteorTapResult.Ignored

        val before = crackStage
        val damage = hit(point, auto = false)
        if (phase == MeteorPhase.BROKEN) return MeteorTapResult.Broken
        return MeteorTapResult.Hit(
            crackStageChanged = crackStage != before,
            weakSpotHit = damage.weakSpotHit,
            comboStageUp = damage.comboStageUp,
        )
    }

    /** 한 번 두드린다(사람 탭·자동 탭 공통). 단단함이 0 이 되면 부서진다. */
    private fun hit(point: MeteorPoint?, auto: Boolean): MeteorTapDamage {
        val damage = bonus.damageForTap(
            playedMillis = playedMillis,
            remainingDurability = remainingDurability,
            durability = durability,
            point = point,
            auto = auto,
        )
        remainingDurability = (remainingDurability - damage.damage).coerceAtLeast(0)
        if (remainingDurability == 0) phase = MeteorPhase.BROKEN
        return damage
    }

    /**
     * [nowMillis] 까지 흐른 시간을 반영한다(화면 프레임마다 부른다).
     * @return 이번 호출로 시간이 다 됐으면 true.
     */
    fun advance(nowMillis: Long): Boolean {
        if (phase != MeteorPhase.PLAYING) return false
        val step = (nowMillis - lastAdvanceAt).coerceIn(0L, maxStepMillis)
        lastAdvanceAt = nowMillis
        val played = (playedMillis + step).coerceAtMost(timeLimitMillis)
        bonus.helperIntervalMillis?.let { interval ->
            while (true) {
                val at = (helperTaps + 1) * interval
                if (at > played || at >= timeLimitMillis) break
                helperTaps++
                pendingHelperHits++
                playedMillis = at // 자동 탭을 그 순간의 플레이 시각으로 센다(부쉈으면 부순 순간)
                hit(point = null, auto = true)
                if (phase == MeteorPhase.BROKEN) return false
            }
        }
        playedMillis = played
        if (playedMillis < timeLimitMillis) return false
        phase = MeteorPhase.TIME_UP
        return true
    }

    /** 잠깐 멈춘다. 멈추기 직전까지 흐른 시간은 반영한다(그 사이 시간이 다 됐으면 끝난다). */
    fun pause(nowMillis: Long) {
        if (phase != MeteorPhase.PLAYING) return
        if (!advance(nowMillis)) phase = MeteorPhase.PAUSED
    }

    /** 이어 하기: 다음 탭부터 시간이 다시 흐른다. */
    fun resume() {
        if (phase == MeteorPhase.PAUSED) phase = MeteorPhase.READY
    }

    /** 끝난 판의 기록. */
    fun result(): MeteorRunResult {
        check(isOver) { "아직 끝나지 않은 판이에요: $phase" }
        return MeteorRunResult(
            broken = phase == MeteorPhase.BROKEN,
            durability = durability,
            remainingDurability = remainingDurability,
            playedMillis = playedMillis,
            timeLimitMillis = timeLimitMillis,
            rewardBonusPercent = bonus.rewardBonusPercent,
        )
    }

    /**
     * 부순 양이 33% 이상이면 균열 1, 66% 이상이면 균열 2.
     * 알(HatchingEngine)과 같이 "부순 양 × 100 ≥ 기준% × 단단함" 정수 비교로 경계를 정확히 맞춘다(120 → 40·80번째 탭).
     */
    private fun crackStageOf(remaining: Int): CrackStage {
        val damageScaled = (durability - remaining).toLong() * PERCENT
        return when {
            damageScaled >= Meteor.CRACK_STAGE_2_PERCENT.toLong() * durability -> CrackStage.CRACK_2
            damageScaled >= Meteor.CRACK_STAGE_1_PERCENT.toLong() * durability -> CrackStage.CRACK_1
            else -> CrackStage.NONE
        }
    }

    private companion object {
        const val PERCENT = 100
    }
}
