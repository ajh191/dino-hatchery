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

    /** 공룡 울음소리. 파일 이름 = DinosaurSpecies.soundRes (roar_{id}). */
    data class Roar(val soundRes: String) : SoundEffect(soundRes)
}

/** 효과음 재생. 효과음 설정이 꺼져 있거나 파일이 없으면 아무 일도 하지 않는다. */
interface SoundManager {
    fun play(effect: SoundEffect)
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
