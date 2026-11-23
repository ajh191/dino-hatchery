package com.dinohatchery.core.sound

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.GameSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 명세 14-6 재생 규칙: 설정 OFF 면 재생 안 함 · 같은 효과음 50ms 중복 방지 · 변형 번갈아 · 피치 랜덤 ±5%. */
class SfxPlaybackPolicyTest {

    private val on = GameSettings(sfxEnabled = true, sfxVolume = 0.8f)
    private val off = GameSettings(sfxEnabled = false, sfxVolume = 0.8f)

    // ─── 설정 OFF ───

    @Test
    fun `효과음이 꺼져 있으면 효과음 징글 울음소리 목소리 모두 재생하지 않는다`() {
        val policy = SfxPlaybackPolicy()
        SoundKey.entries.forEachIndexed { i, key ->
            assertNull(key.name, policy.decide(key, off, nowMillis = i * 1_000L))
        }
    }

    @Test
    fun `효과음 음량이 0 이거나 설정을 아직 못 읽었으면 재생하지 않는다`() {
        val policy = SfxPlaybackPolicy()
        assertNull(policy.decide(SoundKey.UI_TAP, GameSettings(sfxEnabled = true, sfxVolume = 0f), 0L))
        assertNull(policy.decide(SoundKey.UI_TAP, null, 1_000L))
        assertNull(policy.decide(SoundKey.UI_TAP, on, 2_000L, volumeScale = 0f))
    }

    @Test
    fun `껐다가 다시 켜면 바로 다시 재생한다`() {
        val policy = SfxPlaybackPolicy()
        assertNull(policy.decide(SoundKey.COIN_GET, off, 0L))
        assertNotNull(policy.decide(SoundKey.COIN_GET, on, 1L)) // 꺼져 있던 요청은 중복 방지 시각을 남기지 않는다
    }

    @Test
    fun `BGM 키는 효과음으로 재생하지 않는다`() {
        assertNull(SfxPlaybackPolicy().decide(SoundKey.BGM_MAIN, on, 0L))
    }

    @Test
    fun `음량 = 효과음 음량 설정 x 소리별 비율`() {
        val p = SfxPlaybackPolicy().decide(SoundKey.RUN_LAND, on, 0L, volumeScale = 0.5f)!!
        assertEquals(0.4f, p.volume, 0.0001f)
    }

    // ─── 50ms 중복 방지 ───

    @Test
    fun `같은 효과음은 50ms 안에 겹쳐 재생하지 않는다`() {
        val policy = SfxPlaybackPolicy()
        assertNotNull(policy.decide(SoundKey.EGG_TAP, on, 1_000L))
        assertNull(policy.decide(SoundKey.EGG_TAP, on, 1_000L))
        assertNull(policy.decide(SoundKey.EGG_TAP, on, 1_000L + GameConfig.Sound.DEDUPE_MILLIS - 1))
        assertNotNull(policy.decide(SoundKey.EGG_TAP, on, 1_000L + GameConfig.Sound.DEDUPE_MILLIS))
    }

    @Test
    fun `다른 효과음은 같은 순간에도 함께 재생한다`() {
        val policy = SfxPlaybackPolicy()
        assertNotNull(policy.decide(SoundKey.REWARD_CLAIM, on, 0L))
        assertNotNull(policy.decide(SoundKey.JINGLE_COLLECTION, on, 0L))
        assertNotNull(policy.decide(SoundKey.COIN_GET, on, 0L))
    }

    @Test
    fun `연타 20번을 10ms 간격으로 누르면 50ms 마다 한 번씩만 난다`() {
        val policy = SfxPlaybackPolicy()
        val played = (0 until 20).count { policy.decide(SoundKey.METEOR_HIT, on, it * 10L) != null }
        assertEquals(4, played) // 0, 50, 100, 150ms
    }

    @Test
    fun `미리 듣기도 연타는 막지만 저장된 OFF 와 상관없이 낸다`() {
        val policy = SfxPlaybackPolicy()
        assertEquals(0.3f, policy.decidePreview(SoundKey.UI_TAP, 0.3f, 0L)!!.volume, 0f)
        assertNull(policy.decidePreview(SoundKey.UI_TAP, 0.3f, 10L))
    }

    // ─── 변형 파일 · 피치 ───

    @Test
    fun `변형이 있는 효과음은 1 2 3 1 번갈아 고른다`() {
        val policy = SfxPlaybackPolicy()
        val names = (0 until 4).map { policy.decide(SoundKey.EGG_TAP, on, it * 100L)!!.resourceName }
        assertEquals(listOf("egg_tap_1", "egg_tap_2", "egg_tap_3", "egg_tap_1"), names)
    }

    @Test
    fun `코인은 부르는 쪽이 고른 번호를 쓰고 범위를 넘으면 가장 가까운 번호`() {
        val policy = SfxPlaybackPolicy()
        assertEquals("run_coin_2", policy.decide(SoundKey.RUN_COIN, on, 0L, variant = 2)!!.resourceName)
        assertEquals("run_coin_3", policy.decide(SoundKey.RUN_COIN, on, 100L, variant = 9)!!.resourceName)
        assertEquals("run_coin_1", policy.decide(SoundKey.RUN_COIN, on, 200L)!!.resourceName)
    }

    @Test
    fun `반복 효과음은 피치를 5퍼센트 안에서 랜덤으로 바꾸고 나머지는 그대로`() {
        val policy = SfxPlaybackPolicy(Random(7))
        val rates = (0 until 50).map { policy.decide(SoundKey.EGG_TAP, on, it * 100L)!!.rate }
        assertTrue(rates.all { it in 0.95f..1.05f })
        assertTrue("랜덤이어야 해요", rates.toSet().size > 10)
        assertEquals(1f, policy.decide(SoundKey.UI_TAP, on, 0L)!!.rate, 0f)
    }

    @Test
    fun `부르는 쪽이 정한 재생 속도는 SoundPool 범위로 자른다`() {
        val policy = SfxPlaybackPolicy()
        assertEquals(1.2f, policy.decide(SoundKey.VOICE_HUM, on, 0L, rate = 1.2f)!!.rate, 0f)
        assertEquals(GameConfig.Sound.MAX_RATE, policy.decide(SoundKey.VOICE_CHIRP, on, 0L, rate = 3f)!!.rate, 0f)
        assertEquals(GameConfig.Sound.MIN_RATE, policy.decide(SoundKey.VOICE_BIG, on, 0L, rate = 0.1f)!!.rate, 0f)
    }

    // ─── 코인 연속 ───

    @Test
    fun `코인을 이어 주울수록 1 2 3 번 파일 다음 피치가 조금씩 올라가고 끊기면 처음으로`() {
        val streak = CoinStreak()
        val gap = GameConfig.Sound.COIN_STREAK_WINDOW_MILLIS
        val steps = (0 until 6).map { streak.next(it * 100L) }
        assertEquals(listOf(1, 2, 3, 3, 3, 3), steps.map { it.variant })
        assertEquals(1f, steps[2].rate, 0f)
        assertTrue(steps[3].rate > steps[2].rate && steps[5].rate > steps[4].rate)

        val after = streak.next(500L + gap + 1)
        assertEquals(CoinStreak.Step(1, 1f), after)
    }

    @Test
    fun `코인 연속 피치는 최대치를 넘지 않는다`() {
        val streak = CoinStreak()
        val last = (0 until 100).map { streak.next(it * 10L) }.last()
        assertEquals(GameConfig.Sound.COIN_STREAK_PITCH_MAX, last.rate, 0f)
    }
}
