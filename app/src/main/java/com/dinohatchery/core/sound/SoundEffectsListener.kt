package com.dinohatchery.core.sound

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.logic.runner.RunnerEvent
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.mission.MiniGame
import com.dinohatchery.domain.mission.RewardSource
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 게임 이벤트 → 소리 (명세 14-3, 14-4). [GameEventBus] 를 듣고 어떤 소리를 낼지 이 한 곳에서 정한다
 * → 기능 코드(부화장·러닝·운석·퀴즈·미션·탐험·상점·도감)에는 소리 코드가 없다(결정 D-258).
 * 효과음 ON/OFF·음량·중복 방지는 [SoundManager] 가 맡는다.
 *
 * - 골드·다이아를 받는 소리(coin_get·diamond_get)는 지갑이 늘어난 것을 보고 낸다 → 보상이 어디서 왔든 빠짐없이 같은 소리.
 * - 부화 공개: 알 깨짐 → 등급 징글 → 공룡 울음 → (처음 만난 공룡이면) [NEW!] 징글. 팝업을 닫으면 남은 소리는 그만한다.
 * - 공통 UI 소리(버튼·탭·팝업·스위치)는 디자인 시스템 컴포넌트가 [LocalUiSound] 로 낸다.
 *
 * 이벤트는 하나씩 차례로 처리하므로 아래 상태(코인 연속, 자동 망치 간격, 부화 공개 순서)는 한 코루틴에서만 바뀐다.
 */
@Singleton
class SoundEffectsListener @Inject constructor(
    private val gameEventBus: GameEventBus,
    private val walletRepository: WalletRepository,
    private val soundManager: SoundManager,
    private val clock: Clock,
) {
    private var job: Job? = null
    private val coinStreak = CoinStreak()
    private var lastAutoHammerMillis = Long.MIN_VALUE
    private var revealJob: Job? = null

    /** 앱이 켜질 때 한 번(DinoHatcheryApp). 여러 번 불러도 한 번만 듣는다. 바로 구독해 앱 시작 직후 이벤트도 놓치지 않는다. */
    @Synchronized
    fun start(scope: CoroutineScope) {
        if (job?.isActive == true) return
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            launch(start = CoroutineStart.UNDISPATCHED) { watchWallet() }
            gameEventBus.events.collect { event ->
                try {
                    onEvent(event, this@launch)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 무시: 소리 때문에 게임이 멈추면 안 된다.
                }
            }
        }
    }

    internal fun onEvent(event: GameEvent, scope: CoroutineScope) {
        when (event) {
            is GameEvent.EggHit -> onEggHit(event)
            is GameEvent.HatchRevealed -> {
                // 이어 낼 소리를 지금 읽어 둔다 → 처음 재생 때 읽느라 늦어져 앞뒤 소리가 겹치지 않게.
                // (부화장 묶음은 메인 장면에서 이미 읽혀 있고, 울음소리는 드물게 쓰여 미리 읽지 않는 묶음이다.)
                listOfNotNull(jingleFor(event.grade), SoundKey.JINGLE_NEW_DINO, SoundKey.roarFor(event.speciesId))
                    .forEach(soundManager::prepare)
                revealJob?.cancel()
                revealJob = scope.launch { playHatchReveal(event) }
            }
            GameEvent.HatchRevealClosed -> {
                revealJob?.cancel()
                revealJob = null
            }
            GameEvent.EggPlaced -> play(SoundKey.EGG_PLACE)
            is GameEvent.BoostItemUsed -> play(
                when (event.type) {
                    ItemType.AUTO_HAMMER -> SoundKey.ITEM_AUTO_HAMMER
                    ItemType.POTION -> SoundKey.ITEM_POTION
                    ItemType.HATCH_HAMMER -> SoundKey.ITEM_HATCH_HAMMER
                    // 간식은 부화장에서 쓰지 않는다(먹는 소리는 AffectionGained 로 낸다).
                    ItemType.SNACK_LEAF, ItemType.SNACK_MEAT, ItemType.SNACK_FRUIT -> SoundKey.SNACK_EAT
                },
            )
            GameEvent.DexDetailViewed -> play(SoundKey.DEX_CARD_OPEN)
            is GameEvent.DinoTouched -> soundManager.playRoar(event.speciesId)
            is GameEvent.RunnerAction -> onRunner(event)
            is GameEvent.MeteorHit -> {
                play(
                    when {
                        event.crackStageChanged -> SoundKey.METEOR_CRACK
                        event.weakSpot -> SoundKey.METEOR_WEAK_HIT
                        event.byHelper -> SoundKey.HELPER_TAP
                        else -> SoundKey.METEOR_HIT
                    },
                )
                if (event.comboStageUp) play(SoundKey.METEOR_COMBO)
            }
            GameEvent.MeteorFinisherStarted -> play(SoundKey.METEOR_FINISHER)
            GameEvent.MeteorBroken -> play(SoundKey.METEOR_BREAK)
            is GameEvent.MeteorTimerTick -> play(SoundKey.TIMER_TICK)
            is GameEvent.MiniGameResultShown -> play(
                when {
                    event.game == MiniGame.RUNNER && event.milestone -> SoundKey.JINGLE_MILESTONE
                    event.success -> SoundKey.JINGLE_RESULT_GOOD
                    else -> SoundKey.JINGLE_RESULT_TRY
                },
            )
            is GameEvent.QuizAnswered -> play(if (event.correct) SoundKey.QUIZ_CORRECT else SoundKey.QUIZ_WRONG)
            GameEvent.MissionCompleted -> play(
                SoundKey.MISSION_DONE,
                volume = if (soundManager.scene.isPlayingGame) GameConfig.Sound.MISSION_DONE_IN_GAME_VOLUME else 1f,
            )
            is GameEvent.RewardClaimed -> {
                play(SoundKey.REWARD_CLAIM)
                when (event.source) {
                    RewardSource.MISSION -> Unit
                    RewardSource.MISSION_BONUS -> play(SoundKey.JINGLE_ALL_MISSIONS)
                    RewardSource.COLLECTION -> play(SoundKey.JINGLE_COLLECTION)
                    RewardSource.EXPEDITION -> play(SoundKey.EXPEDITION_BACK)
                }
            }
            GameEvent.ExpeditionStarted -> play(SoundKey.EXPEDITION_GO)
            GameEvent.ShopPurchased -> play(SoundKey.PURCHASE_OK)
            // 16절 호감도: 쓰다듬기·간식 소리. 함께 놀기(러닝·운석·탐험)는 결과 징글이 이미 나온다.
            // 단계 상승 징글은 축하 팝업이 열릴 때 낸다(PopupSound.AFFECTION_UP) → 팝업과 소리가 함께 나온다.
            is GameEvent.AffectionGained -> when (event.source) {
                AffectionSource.PET -> play(SoundKey.PET_STROKE)
                AffectionSource.SNACK -> play(SoundKey.SNACK_EAT)
                AffectionSource.RUN, AffectionSource.METEOR, AffectionSource.EXPEDITION -> Unit
            }
            is GameEvent.SnackRefused -> play(SoundKey.SNACK_NO)
            // 미션 집계용 묶음 이벤트(소리는 위의 순간 이벤트로 이미 냈다).
            GameEvent.EggHatched, is GameEvent.EggTapped, is GameEvent.RunFinished,
            is GameEvent.MeteorFinished, GameEvent.AbilityUsed, is GameEvent.ExpeditionClaimed,
            -> Unit
        }
    }

    private fun onEggHit(event: GameEvent.EggHit) {
        when (event.newCrackStage) {
            CrackStage.CRACK_1 -> play(SoundKey.EGG_CRACK_1)
            CrackStage.CRACK_2 -> play(SoundKey.EGG_CRACK_2)
            CrackStage.NONE, null -> if (event.byAutoHammer) {
                // 자동 망치는 초당 5번이라 작은 소리로, 간격을 두고 반복한다(14-4 "동작 중에는 작은 소리로 반복").
                val now = clock.elapsedRealtimeMillis()
                if (lastAutoHammerMillis == Long.MIN_VALUE || now - lastAutoHammerMillis >= GameConfig.Sound.AUTO_HAMMER_LOOP_MILLIS) {
                    lastAutoHammerMillis = now
                    play(SoundKey.ITEM_AUTO_HAMMER, volume = GameConfig.Sound.AUTO_HAMMER_LOOP_VOLUME)
                }
            } else {
                play(SoundKey.EGG_TAP)
            }
        }
    }

    private fun onRunner(action: GameEvent.RunnerAction) {
        when (action.event) {
            RunnerEvent.JUMP -> play(SoundKey.RUN_JUMP)
            RunnerEvent.DOUBLE_JUMP -> play(SoundKey.RUN_DOUBLE_JUMP)
            RunnerEvent.LAND -> play(SoundKey.RUN_LAND, volume = GameConfig.Sound.RUN_LAND_VOLUME)
            RunnerEvent.SLIDE -> play(SoundKey.RUN_SLIDE)
            RunnerEvent.GLIDE -> play(SoundKey.ABILITY_GLIDE)
            RunnerEvent.COIN -> {
                val step = coinStreak.next(clock.elapsedRealtimeMillis())
                soundManager.play(SoundKey.RUN_COIN, variant = step.variant, rate = step.rate)
            }
            RunnerEvent.CRASH -> play(SoundKey.RUN_HIT)
            RunnerEvent.ABILITY_USE -> play(abilitySound(action.abilityType))
            RunnerEvent.ABILITY_READY -> play(SoundKey.ABILITY_READY)
            RunnerEvent.SHIELD_BREAK -> play(SoundKey.SHIELD_BREAK)
            RunnerEvent.REVIVE -> play(SoundKey.REVIVE)
            RunnerEvent.SMASH -> play(SoundKey.RUN_BREAK)
            RunnerEvent.STOMP -> play(SoundKey.ABILITY_STOMP)
            RunnerEvent.BONUS_ITEM -> play(SoundKey.RUN_ITEM)
            RunnerEvent.SHIELD_ON -> play(SoundKey.SHIELD_ON)
        }
    }

    /** 부화 공개 순서. 결정(D-259): 징글 끝 → 울음 → [NEW!] 징글로 이어 붙여 소리가 서로 덮지 않게 한다. */
    private suspend fun playHatchReveal(event: GameEvent.HatchRevealed) {
        play(SoundKey.EGG_HATCH)
        delay(GameConfig.Sound.HATCH_JINGLE_DELAY_MILLIS)
        val jingle = jingleFor(event.grade)
        play(jingle)
        delay(lengthOf(jingle) + GameConfig.Sound.SEQUENCE_GAP_MILLIS)
        soundManager.playRoar(event.speciesId)
        if (!event.isNew) return
        delay((SoundKey.roarFor(event.speciesId)?.let { lengthOf(it) } ?: ROAR_FALLBACK_MILLIS) + GameConfig.Sound.SEQUENCE_GAP_MILLIS)
        play(SoundKey.JINGLE_NEW_DINO)
    }

    private suspend fun lengthOf(key: SoundKey): Long =
        soundManager.durationMillis(key) ?: GameConfig.Sound.JINGLE_FALLBACK_MILLIS

    /** 지갑이 늘면 골드·다이아 소리. 처음 읽은 값은 기준으로만 쓴다. */
    private suspend fun watchWallet() {
        var previous: Wallet? = null
        walletRepository.wallet.catch { }.collect { wallet ->
            val before = previous
            previous = wallet
            if (before == null) return@collect
            val gold = wallet.gold > before.gold
            val diamond = wallet.diamond > before.diamond
            if (!gold && !diamond) return@collect
            // [받기] 소리와 겹쳐 뭉개지지 않게 조금 뒤에.
            delay(GameConfig.Sound.CURRENCY_AFTER_CLAIM_MILLIS)
            if (gold) play(SoundKey.COIN_GET)
            if (diamond) play(SoundKey.DIAMOND_GET)
        }
    }

    private fun play(key: SoundKey, volume: Float = 1f) = soundManager.play(key, volume = volume)

    internal companion object {
        /** 울음소리 길이를 모를 때(목소리 그룹으로 대신 낸 경우 등). */
        const val ROAR_FALLBACK_MILLIS = 1_000L

        fun jingleFor(grade: EggGrade): SoundKey = when (grade) {
            EggGrade.COMMON -> SoundKey.JINGLE_HATCH_COMMON
            EggGrade.RARE -> SoundKey.JINGLE_HATCH_RARE
            EggGrade.LEGENDARY -> SoundKey.JINGLE_HATCH_LEGENDARY
        }

        /** 능력 종류 → 사용 소리. 전용 소리가 없는 능력은 ability_use (명세 14-4). */
        fun abilitySound(type: RunnerAbilityType?): SoundKey = when (type) {
            RunnerAbilityType.CHARGE -> SoundKey.ABILITY_CHARGE
            RunnerAbilityType.CLEAR_SCREEN -> SoundKey.ABILITY_ROAR
            RunnerAbilityType.DIG -> SoundKey.ABILITY_DIG
            RunnerAbilityType.MAGNET -> SoundKey.ABILITY_MAGNET
            RunnerAbilityType.SLOW_TIME -> SoundKey.ABILITY_SLOW
            RunnerAbilityType.SMASH_FRONT -> SoundKey.ABILITY_SMASH
            RunnerAbilityType.TIMED_SHIELD -> SoundKey.SHIELD_ON
            else -> SoundKey.ABILITY_USE
        }
    }
}
