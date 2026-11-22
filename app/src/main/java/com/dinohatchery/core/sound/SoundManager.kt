package com.dinohatchery.core.sound

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.model.GameSettings
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 효과음 종류. [resourceName] 은 res/raw 파일 이름(확장자 제외)이다. 목록은 docs/ASSETS.md 참고.
 */
sealed class SoundEffect(val resourceName: String) {
    data object Tap : SoundEffect("tap")
    data object Crack : SoundEffect("crack")
    data object Hatch : SoundEffect("hatch")
    data object Coin : SoundEffect("coin")
    data object Jump : SoundEffect("jump")
    data object Fail : SoundEffect("fail")

    /** 운석 부수기에서 운석이 부서질 때 (FN-GAME-002). */
    data object Smash : SoundEffect("smash")

    /** 러닝 능력 버튼의 쿨타임이 다 찼을 때 (명세 12-2). */
    data object AbilityReady : SoundEffect("ability_ready")

    /** 러닝 능력을 썼을 때(버튼). 능력으로 장애물을 부술 때도 쓴다. */
    data object AbilityUse : SoundEffect("ability_use")

    /** 보호막이 충돌을 막고 깨졌을 때. */
    data object ShieldBreak : SoundEffect("shield_break")

    /** 부활(REVIVE)로 다시 달릴 때. */
    data object Revive : SoundEffect("revive")

    /** 오늘의 퀴즈 정답 (FN-ECON-001). */
    data object QuizCorrect : SoundEffect("quiz_correct")

    /** 오늘의 퀴즈 오답: 짧고 부드럽게(실망스럽지 않게). */
    data object QuizWrong : SoundEffect("quiz_wrong")

    /** [받기] 로 미션·보너스 보상 받기 (FN-ECON-002). */
    data object RewardClaim : SoundEffect("reward_claim")

    /** 유료 다이아 결제 완료 (FN-SHOP-004). */
    data object PurchaseOk : SoundEffect("purchase_ok")

    /** 러닝 기록 달성 (FN-ECON-003). */
    data object Milestone : SoundEffect("jingle_milestone")

    /** 공룡 울음소리. 파일 이름 = DinosaurSpecies.soundRes (roar_{id}). */
    data class Roar(val soundRes: String) : SoundEffect(soundRes)
}

/** 배경 음악. [resourceName] 은 res/raw 파일 이름(확장자 제외)이다. */
enum class BgmTrack(val resourceName: String) {
    /** 부화장·도감·상점 등 메인 화면. */
    MAIN("bgm_main"),

    /** 미니게임 플레이 화면. */
    GAME("bgm_game"),
}

/**
 * 효과음(SoundPool) + 배경 음악(MediaPlayer). 설정(FN-SYS-002)의 ON/OFF·음량을 따르고,
 * 파일이 없으면 아무 일도 하지 않는다.
 */
interface SoundManager {
    /** 효과음을 한 번 재생한다. 효과음이 꺼져 있으면 무시한다. */
    fun play(effect: SoundEffect)

    /** 설정 화면의 음량 미리 듣기: 저장된 설정과 상관없이 [volume](0.0~1.0) 으로 한 번 재생한다. */
    fun preview(effect: SoundEffect, volume: Float)

    /** 지금 화면에 맞는 배경 음악. 같은 곡이면 이어서 튼다. 배경 음악이 꺼져 있거나 앱이 화면 밖이면 멈춰 둔다. */
    fun setBgm(track: BgmTrack)
}

/**
 * SoundPool 기반 구현.
 * - 결정: res/raw 에 파일이 없으면(에셋 준비 전) 조용히 무시한다. 이름으로 찾으므로 파일만 넣으면 바로 소리가 난다.
 * - 자주 쓰는 효과음은 미리 읽고, 울음소리처럼 드문 것은 처음 재생할 때 읽은 뒤 읽기가 끝나면 재생한다.
 * - 효과음 ON/OFF·음량은 설정(DataStore)을 따른다.
 */
@Singleton
class SoundPoolSoundManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
    private val bgmPlayer: BgmPlayer,
) : SoundManager {

    @Volatile
    private var settings = GameSettings()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    /** 파일 이름 → SoundPool 샘플 id (읽는 중 포함). */
    private val sampleIds = ConcurrentHashMap<String, Int>()
    private val missing = ConcurrentHashMap.newKeySet<String>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    private val playWhenLoaded = ConcurrentHashMap.newKeySet<Int>()

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == LOAD_SUCCESS) {
                loaded += sampleId
                if (playWhenLoaded.remove(sampleId)) playLoaded(sampleId)
            }
        }
        scope.launch { settingsRepository.settings.collect { settings = it } }
        PRELOAD.forEach { sampleIdFor(it.resourceName) }
    }

    override fun play(effect: SoundEffect) {
        if (!settings.sfxEnabled || settings.sfxVolume <= 0f) return
        val sampleId = sampleIdFor(effect.resourceName) ?: return
        if (sampleId in loaded) playLoaded(sampleId) else playWhenLoaded += sampleId
    }

    override fun preview(effect: SoundEffect, volume: Float) {
        val sampleId = sampleIdFor(effect.resourceName) ?: return
        val v = volume.coerceIn(0f, 1f)
        if (sampleId in loaded) {
            soundPool.play(sampleId, v, v, PRIORITY, NO_LOOP, NORMAL_RATE)
        }
    }

    override fun setBgm(track: BgmTrack) = bgmPlayer.setTrack(track)

    private fun playLoaded(sampleId: Int) {
        val volume = settings.sfxVolume
        soundPool.play(sampleId, volume, volume, PRIORITY, NO_LOOP, NORMAL_RATE)
    }

    // 결정: 에셋이 준비되는 대로 파일만 추가하면 되도록 리소스 id 대신 이름으로 찾는다(res/raw/keep.xml 로 축소 방지).
    @SuppressLint("DiscouragedApi")
    private fun sampleIdFor(name: String): Int? {
        if (name in missing) return null
        sampleIds[name]?.let { return it }
        val resId = context.resources.getIdentifier(name, "raw", context.packageName)
        if (resId == 0) {
            missing += name
            return null
        }
        return runCatching { soundPool.load(context, resId, PRIORITY) }
            .getOrNull()
            ?.also { sampleIds[name] = it }
    }

    private companion object {
        val PRELOAD = listOf(SoundEffect.Tap, SoundEffect.Crack, SoundEffect.Hatch)
        const val MAX_STREAMS = 6
        const val PRIORITY = 1
        const val NO_LOOP = 0
        const val NORMAL_RATE = 1f
        const val LOAD_SUCCESS = 0
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SoundModule {
    @Binds
    abstract fun bindSoundManager(impl: SoundPoolSoundManager): SoundManager
}
