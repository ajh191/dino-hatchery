package com.dinohatchery.core.sound

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.model.GameSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 배경 음악 (MediaPlayer, 반복 재생). [SoundManager.setBgm] 으로 곡을 정하면 아래 조건이 모두 맞을 때만 소리를 낸다:
 * 설정을 불러왔고, 배경 음악이 켜져 있고, 음량이 0 보다 크고, 앱이 화면에 보인다(ProcessLifecycleOwner STARTED).
 *
 * - 결정: 설정을 읽기 전에는 틀지 않는다 → 배경 음악을 꺼 둔 아이에게 앱을 켤 때마다 잠깐 소리가 나지 않는다.
 * - 결정: 앱이 화면 밖으로 가면 멈추고(pause), 돌아오면 이어서 튼다. 곡이 바뀔 때만 새로 읽는다.
 * - res/raw 에 파일이 없으면(에셋 준비 전) 조용히 아무것도 하지 않는다.
 * - MediaPlayer 는 메인 스레드에서만 다룬다.
 */
@Singleton
class BgmPlayer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) {
    private var track: BgmTrack? = null
    private var settings: GameSettings? = null
    private var inForeground = false

    private var player: MediaPlayer? = null
    private var playerTrack: BgmTrack? = null
    private val missing = mutableSetOf<BgmTrack>()

    init {
        scope.launch(Dispatchers.Main.immediate) {
            ProcessLifecycleOwner.get().lifecycle.addObserver(
                LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> inForeground = true
                        Lifecycle.Event.ON_STOP -> inForeground = false
                        else -> return@LifecycleEventObserver
                    }
                    update()
                },
            )
            settingsRepository.settings.collect {
                settings = it
                update()
            }
        }
    }

    /** 메인 스레드에서 부른다(화면 이동 시). */
    fun setTrack(track: BgmTrack) {
        if (this.track == track) return
        this.track = track
        update()
    }

    private fun update() {
        val s = settings
        val wanted = track?.takeIf { s != null && s.bgmEnabled && s.bgmVolume > 0f && inForeground && it !in missing }
        if (s == null || wanted == null) {
            runCatching { player?.takeIf { it.isPlaying }?.pause() }
            return
        }
        if (playerTrack != wanted) {
            release()
            player = create(wanted)
            playerTrack = wanted
        }
        val p = player ?: return
        runCatching {
            p.setVolume(s.bgmVolume, s.bgmVolume)
            if (!p.isPlaying) p.start()
        }
    }

    // 결정(D-058 과 같은 이유): 에셋을 파일만 넣으면 되도록 이름으로 찾는다(res/raw/keep.xml 로 축소 방지).
    @SuppressLint("DiscouragedApi")
    private fun create(track: BgmTrack): MediaPlayer? {
        val resId = context.resources.getIdentifier(track.resourceName, "raw", context.packageName)
        if (resId == 0) {
            missing += track
            return null
        }
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val sessionId = context.getSystemService(AudioManager::class.java)?.generateAudioSessionId()
            ?: AudioManager.AUDIO_SESSION_ID_GENERATE
        return runCatching { MediaPlayer.create(context, resId, attributes, sessionId) }
            .getOrNull()
            ?.apply { isLooping = true }
    }

    private fun release() {
        runCatching { player?.release() }
        player = null
        playerTrack = null
    }
}
