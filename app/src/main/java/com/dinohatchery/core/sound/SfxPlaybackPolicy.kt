package com.dinohatchery.core.sound

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.GameSettings
import kotlin.random.Random

/** 실제로 재생할 파일 하나와 음량·재생 속도. */
data class SfxPlayback(val resourceName: String, val volume: Float, val rate: Float)

/**
 * 효과음(징글·울음소리 포함) 재생 규칙 (명세 14-1, 14-6). Android 의존성이 없는 순수 Kotlin 이라 단위 테스트한다.
 *
 * - 효과음이 꺼져 있거나 음량이 0 이면 재생하지 않는다(울음소리·징글 포함).
 * - 같은 키는 [GameConfig.Sound.DEDUPE_MILLIS] 안에 겹쳐 재생하지 않는다(변형 파일이 달라도 같은 키면 막는다).
 * - 변형 파일은 번갈아(ROTATE) 또는 부르는 쪽이 고른 번호(CALLER)로 고른다.
 * - [SoundKey.pitchJitter] 면 재생 속도를 ±[GameConfig.Sound.PITCH_JITTER] 안에서 랜덤으로.
 *
 * 스레드: SoundManager 가 한 스레드(메인)에서만 부른다.
 */
class SfxPlaybackPolicy(private val random: Random = Random.Default) {
    private val lastPlayedAt = mutableMapOf<SoundKey, Long>()
    private val nextVariant = mutableMapOf<SoundKey, Int>()

    /**
     * @param nowMillis 단조 증가 시각(elapsedRealtime).
     * @param volumeScale 이 소리만의 음량 비율(0~1, 예: 착지 소리 작게). 효과음 음량 설정에 곱한다.
     * @param variant CALLER 방식일 때 고른 번호(1부터). 범위를 넘으면 가장 가까운 번호.
     * @param rate 부르는 쪽이 정한 재생 속도(코인 연속 피치, 공룡별 피치). null 이면 1.0(+ 랜덤 피치).
     * @return null 이면 재생하지 않는다.
     */
    fun decide(
        key: SoundKey,
        settings: GameSettings?,
        nowMillis: Long,
        volumeScale: Float = 1f,
        variant: Int? = null,
        rate: Float? = null,
    ): SfxPlayback? {
        if (key.kind == SoundKind.BGM) return null
        if (settings == null || !settings.sfxEnabled) return null
        val volume = (settings.sfxVolume * volumeScale).coerceIn(0f, 1f)
        if (volume <= 0f) return null
        val last = lastPlayedAt[key]
        if (last != null && nowMillis - last < GameConfig.Sound.DEDUPE_MILLIS) return null
        lastPlayedAt[key] = nowMillis
        return SfxPlayback(
            resourceName = key.resourceNames[pickVariant(key, variant) - 1],
            volume = volume,
            rate = pickRate(key, rate),
        )
    }

    /** 설정 화면 미리 듣기: 저장된 ON/OFF 와 상관없이 [volume] 으로 (중복 방지만 적용). */
    fun decidePreview(key: SoundKey, volume: Float, nowMillis: Long): SfxPlayback? =
        decide(key, GameSettings(sfxEnabled = true, sfxVolume = volume), nowMillis)

    private fun pickVariant(key: SoundKey, requested: Int?): Int = when (key.variantMode) {
        VariantMode.SINGLE -> 1
        VariantMode.CALLER -> (requested ?: 1).coerceIn(1, key.variants)
        VariantMode.ROTATE -> {
            val n = nextVariant[key] ?: 1
            nextVariant[key] = n % key.variants + 1
            n
        }
    }

    private fun pickRate(key: SoundKey, requested: Float?): Float {
        val base = requested ?: 1f
        val jitter = if (key.pitchJitter) {
            1f + (random.nextFloat() * 2f - 1f) * GameConfig.Sound.PITCH_JITTER
        } else {
            1f
        }
        return (base * jitter).coerceIn(GameConfig.Sound.MIN_RATE, GameConfig.Sound.MAX_RATE)
    }
}

/**
 * 러닝 코인 연속 줍기 (14-4 run_coin_1~3): 연속으로 주울수록 피치가 조금씩 올라가고, 끊기면 처음으로.
 * 1번째 = run_coin_1, 2번째 = run_coin_2, 3번째부터 run_coin_3 + 한 번 이어질 때마다 재생 속도를 조금씩 올린다.
 */
class CoinStreak {
    private var count = 0
    private var lastAtMillis = Long.MIN_VALUE

    data class Step(val variant: Int, val rate: Float)

    fun next(nowMillis: Long): Step {
        val continues = lastAtMillis != Long.MIN_VALUE && nowMillis - lastAtMillis <= GameConfig.Sound.COIN_STREAK_WINDOW_MILLIS
        count = if (continues) count + 1 else 1
        lastAtMillis = nowMillis
        val variant = count.coerceAtMost(SoundKey.RUN_COIN.variants)
        val extra = (count - SoundKey.RUN_COIN.variants).coerceAtLeast(0)
        val rate = (1f + extra * GameConfig.Sound.COIN_STREAK_PITCH_STEP).coerceAtMost(GameConfig.Sound.COIN_STREAK_PITCH_MAX)
        return Step(variant, rate)
    }

    fun reset() {
        count = 0
        lastAtMillis = Long.MIN_VALUE
    }
}
