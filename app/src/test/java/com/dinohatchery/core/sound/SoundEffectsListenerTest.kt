package com.dinohatchery.core.sound

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.logic.runner.RunnerEvent
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.MiniGame
import com.dinohatchery.domain.mission.RewardSource
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.testutil.FakeClock
import com.dinohatchery.testutil.FakeSoundManager
import com.dinohatchery.testutil.listenSounds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 명세 14-3·14-4: 게임 이벤트 → 소리. 기능 코드는 이벤트만 보내고 소리는 리스너 한 곳에서 정한다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SoundEffectsListenerTest {

    private val bus = GameEventBus()
    private val sound = FakeSoundManager()
    private val clock = FakeClock()

    private fun TestScope.start(wallet: MutableStateFlow<Wallet?> = MutableStateFlow(null)) {
        listenSounds(bus, sound, clock, wallet.filterNotNull())
    }

    // ─── 부화장 ───

    @Test
    fun `알 두드리기 - 보통은 두드리기, 균열 단계가 바뀌면 단계별 균열 소리`() = runTest {
        start()
        bus.send(GameEvent.EggHit(byAutoHammer = false, newCrackStage = null))
        bus.send(GameEvent.EggHit(byAutoHammer = false, newCrackStage = CrackStage.CRACK_1))
        bus.send(GameEvent.EggHit(byAutoHammer = false, newCrackStage = CrackStage.CRACK_2))
        assertEquals(listOf(SoundKey.EGG_TAP, SoundKey.EGG_CRACK_1, SoundKey.EGG_CRACK_2), sound.played)
    }

    @Test
    fun `자동 망치는 작은 소리로 간격을 두고 반복하고 균열은 그대로 알린다`() = runTest {
        start()
        repeat(10) {
            bus.send(GameEvent.EggHit(byAutoHammer = true, newCrackStage = null))
            clock.advance(GameConfig.Accelerator.AUTO_HAMMER_TICK_MILLIS) // 0.2초 박자
        }
        bus.send(GameEvent.EggHit(byAutoHammer = true, newCrackStage = CrackStage.CRACK_1))

        val loop = sound.plays.filter { it.key == SoundKey.ITEM_AUTO_HAMMER }
        assertEquals(5, loop.size) // 2초 동안 0.4초마다
        assertTrue(loop.all { it.volume == GameConfig.Sound.AUTO_HAMMER_LOOP_VOLUME })
        assertEquals(SoundKey.EGG_CRACK_1, sound.played.last())
    }

    @Test
    fun `가속 아이템마다 전용 소리, 알 올리기 소리`() = runTest {
        start()
        ItemType.entries.forEach { bus.send(GameEvent.BoostItemUsed(it)) }
        bus.send(GameEvent.EggPlaced)
        assertEquals(
            listOf(SoundKey.ITEM_AUTO_HAMMER, SoundKey.ITEM_POTION, SoundKey.ITEM_HATCH_HAMMER, SoundKey.EGG_PLACE),
            sound.played,
        )
    }

    @Test
    fun `부화 공개 - 알 깨짐, 등급 징글, 울음, 처음 만난 공룡이면 NEW 징글 순서`() = runTest {
        sound.durations[SoundKey.JINGLE_HATCH_LEGENDARY] = 4_000L
        sound.durations[SoundKey.ROAR_TYRANNOSAURUS] = 1_400L
        start()

        bus.send(GameEvent.HatchRevealed(EggGrade.LEGENDARY, "tyrannosaurus", isNew = true))
        runCurrent()
        assertEquals(listOf(SoundKey.EGG_HATCH), sound.played)
        assertEquals(
            "이어 낼 소리를 미리 읽어 둔다",
            listOf(SoundKey.JINGLE_HATCH_LEGENDARY, SoundKey.JINGLE_NEW_DINO, SoundKey.ROAR_TYRANNOSAURUS),
            sound.prepared,
        )

        advanceTimeBy(GameConfig.Sound.HATCH_JINGLE_DELAY_MILLIS + 1)
        assertEquals(listOf(SoundKey.EGG_HATCH, SoundKey.JINGLE_HATCH_LEGENDARY), sound.played)
        assertTrue(sound.roars.isEmpty()) // 징글이 끝날 때까지 기다린다

        advanceTimeBy(4_000L + GameConfig.Sound.SEQUENCE_GAP_MILLIS)
        assertEquals(listOf("tyrannosaurus"), sound.roars)

        advanceTimeBy(BACKGROUND_WAIT)
        assertEquals(SoundKey.JINGLE_NEW_DINO, sound.played.last())
    }

    @Test
    fun `등급마다 다른 징글, 이미 있는 공룡이면 NEW 징글 없음`() = runTest {
        start()
        bus.send(GameEvent.HatchRevealed(EggGrade.COMMON, "eoraptor", isNew = false))
        advanceTimeBy(BACKGROUND_WAIT)
        bus.send(GameEvent.HatchRevealed(EggGrade.RARE, "triceratops", isNew = false))
        advanceTimeBy(BACKGROUND_WAIT)
        assertTrue(SoundKey.JINGLE_HATCH_COMMON in sound.played)
        assertTrue(SoundKey.JINGLE_HATCH_RARE in sound.played)
        assertTrue(SoundKey.JINGLE_NEW_DINO !in sound.played)
        assertEquals(listOf("eoraptor", "triceratops"), sound.roars)
    }

    @Test
    fun `결과 팝업을 닫으면 남은 공개 소리는 그만한다`() = runTest {
        start()
        bus.send(GameEvent.HatchRevealed(EggGrade.COMMON, "eoraptor", isNew = true))
        advanceTimeBy(GameConfig.Sound.HATCH_JINGLE_DELAY_MILLIS + 1)
        bus.send(GameEvent.HatchRevealClosed)
        advanceTimeBy(BACKGROUND_WAIT)
        assertTrue(sound.roars.isEmpty())
        assertTrue(SoundKey.JINGLE_NEW_DINO !in sound.played)
    }

    // ─── 도감 ───

    @Test
    fun `도감 상세를 열면 카드 소리, 공룡을 만지면 그 공룡 울음소리`() = runTest {
        start()
        bus.send(GameEvent.DexDetailViewed)
        bus.send(GameEvent.DinoTouched("stegosaurus"))
        assertEquals(listOf(SoundKey.DEX_CARD_OPEN), sound.played)
        assertEquals(listOf("stegosaurus"), sound.roars)
    }

    // ─── 러닝 ───

    @Test
    fun `러닝 동작마다 소리`() = runTest {
        start()
        listOf(
            RunnerEvent.JUMP, RunnerEvent.DOUBLE_JUMP, RunnerEvent.LAND, RunnerEvent.SLIDE, RunnerEvent.GLIDE,
            RunnerEvent.CRASH, RunnerEvent.ABILITY_READY, RunnerEvent.SHIELD_BREAK, RunnerEvent.REVIVE,
            RunnerEvent.SMASH, RunnerEvent.STOMP, RunnerEvent.BONUS_ITEM, RunnerEvent.SHIELD_ON,
        ).forEach { bus.send(GameEvent.RunnerAction(it)) }
        assertEquals(
            listOf(
                SoundKey.RUN_JUMP, SoundKey.RUN_DOUBLE_JUMP, SoundKey.RUN_LAND, SoundKey.RUN_SLIDE, SoundKey.ABILITY_GLIDE,
                SoundKey.RUN_HIT, SoundKey.ABILITY_READY, SoundKey.SHIELD_BREAK, SoundKey.REVIVE,
                SoundKey.RUN_BREAK, SoundKey.ABILITY_STOMP, SoundKey.RUN_ITEM, SoundKey.SHIELD_ON,
            ),
            sound.played,
        )
        assertEquals(GameConfig.Sound.RUN_LAND_VOLUME, sound.plays.first { it.key == SoundKey.RUN_LAND }.volume, 0f)
    }

    @Test
    fun `코인을 이어 주우면 번호와 피치가 올라간다`() = runTest {
        start()
        repeat(5) {
            bus.send(GameEvent.RunnerAction(RunnerEvent.COIN))
            clock.advance(100)
        }
        val coins = sound.plays.filter { it.key == SoundKey.RUN_COIN }
        assertEquals(listOf(1, 2, 3, 3, 3), coins.map { it.variant })
        assertTrue(coins[4].rate!! > coins[3].rate!!)
    }

    @Test
    fun `능력을 쓰면 능력 종류별 소리, 전용 소리가 없으면 공통 소리`() = runTest {
        start()
        val types = listOf(
            RunnerAbilityType.CHARGE, RunnerAbilityType.CLEAR_SCREEN, RunnerAbilityType.DIG, RunnerAbilityType.MAGNET,
            RunnerAbilityType.SLOW_TIME, RunnerAbilityType.SMASH_FRONT, RunnerAbilityType.TIMED_SHIELD, null,
        )
        types.forEach {
            bus.send(GameEvent.RunnerAction(RunnerEvent.ABILITY_USE, it))
            clock.advance(100)
        }
        assertEquals(
            listOf(
                SoundKey.ABILITY_CHARGE, SoundKey.ABILITY_ROAR, SoundKey.ABILITY_DIG, SoundKey.ABILITY_MAGNET,
                SoundKey.ABILITY_SLOW, SoundKey.ABILITY_SMASH, SoundKey.SHIELD_ON, SoundKey.ABILITY_USE,
            ),
            sound.played,
        )
    }

    // ─── 운석 ───

    @Test
    fun `운석 두드리기 균열 대신 두드림 부서짐 째깍`() = runTest {
        start()
        bus.send(GameEvent.MeteorHit(crackStageChanged = false))
        bus.send(GameEvent.MeteorHit(crackStageChanged = true))
        bus.send(GameEvent.MeteorHit(crackStageChanged = false, byHelper = true))
        bus.send(GameEvent.MeteorTimerTick(3))
        bus.send(GameEvent.MeteorBroken)
        assertEquals(
            listOf(SoundKey.METEOR_HIT, SoundKey.METEOR_CRACK, SoundKey.HELPER_TAP, SoundKey.TIMER_TICK, SoundKey.METEOR_BREAK),
            sound.played,
        )
    }

    @Test
    fun `미니게임 결과 - 성공 기록 달성 실패마다 다른 징글`() = runTest {
        start()
        bus.send(GameEvent.MiniGameResultShown(MiniGame.METEOR, success = true))
        bus.send(GameEvent.MiniGameResultShown(MiniGame.METEOR, success = false))
        bus.send(GameEvent.MiniGameResultShown(MiniGame.RUNNER, success = true, milestone = true))
        clock.advance(100)
        bus.send(GameEvent.MiniGameResultShown(MiniGame.RUNNER, success = true))
        assertEquals(
            listOf(SoundKey.JINGLE_RESULT_GOOD, SoundKey.JINGLE_RESULT_TRY, SoundKey.JINGLE_MILESTONE, SoundKey.JINGLE_RESULT_GOOD),
            sound.played,
        )
    }

    // ─── 퀴즈·미션·탐험·상점·보상 ───

    @Test
    fun `퀴즈 정답 오답 탐험 출발 구매`() = runTest {
        start()
        bus.send(GameEvent.QuizAnswered(correct = true))
        bus.send(GameEvent.QuizAnswered(correct = false))
        bus.send(GameEvent.ExpeditionStarted)
        bus.send(GameEvent.ShopPurchased)
        assertEquals(listOf(SoundKey.QUIZ_CORRECT, SoundKey.QUIZ_WRONG, SoundKey.EXPEDITION_GO, SoundKey.PURCHASE_OK), sound.played)
    }

    @Test
    fun `보상 받기 - 받기 소리 + 곳마다 징글`() = runTest {
        start()
        RewardSource.entries.forEach {
            bus.send(GameEvent.RewardClaimed(it))
            clock.advance(100)
        }
        assertEquals(
            listOf(
                SoundKey.REWARD_CLAIM,
                SoundKey.REWARD_CLAIM, SoundKey.JINGLE_ALL_MISSIONS,
                SoundKey.REWARD_CLAIM, SoundKey.JINGLE_COLLECTION,
                SoundKey.REWARD_CLAIM, SoundKey.EXPEDITION_BACK,
            ),
            sound.played,
        )
    }

    @Test
    fun `미션 완료 소리는 미니게임 중에는 아주 작게, 밖에서는 크게`() = runTest {
        start()
        bus.send(GameEvent.MissionCompleted)
        sound.currentScene = SoundScene.RUNNER
        bus.send(GameEvent.MissionCompleted)
        val volumes = sound.plays.filter { it.key == SoundKey.MISSION_DONE }.map { it.volume }
        assertEquals(listOf(1f, GameConfig.Sound.MISSION_DONE_IN_GAME_VOLUME), volumes)
    }

    @Test
    fun `지갑의 골드 다이아가 늘면 받는 소리, 줄면 소리 없음`() = runTest {
        val wallet = MutableStateFlow<Wallet?>(Wallet(gold = 1_000, diamond = 50))
        start(wallet)
        assertTrue(sound.played.isEmpty()) // 처음 읽은 값은 기준

        wallet.value = Wallet(gold = 1_200, diamond = 50)
        advanceTimeBy(BACKGROUND_WAIT)
        wallet.value = Wallet(gold = 1_200, diamond = 70)
        advanceTimeBy(BACKGROUND_WAIT)
        wallet.value = Wallet(gold = 700, diamond = 40) // 구매
        advanceTimeBy(BACKGROUND_WAIT)
        wallet.value = Wallet(gold = 750, diamond = 60)
        advanceTimeBy(BACKGROUND_WAIT)

        assertEquals(
            listOf(SoundKey.COIN_GET, SoundKey.DIAMOND_GET, SoundKey.COIN_GET, SoundKey.DIAMOND_GET),
            sound.played,
        )
    }

    @Test
    fun `미션 집계용 묶음 이벤트에는 소리를 내지 않는다`() = runTest {
        start()
        bus.send(GameEvent.EggHatched)
        bus.send(GameEvent.EggTapped(10))
        bus.send(GameEvent.RunFinished(300, 20))
        bus.send(GameEvent.MeteorFinished(true))
        bus.send(GameEvent.AbilityUsed)
        assertTrue(sound.played.isEmpty())
    }
}

/** 리스너는 backgroundScope 에서 돈다 → advanceUntilIdle 은 그 일을 기다리지 않으므로 시간을 넉넉히 흘린다. */
private const val BACKGROUND_WAIT = 20_000L
