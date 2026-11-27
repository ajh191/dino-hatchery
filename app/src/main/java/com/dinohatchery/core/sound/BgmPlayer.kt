package com.dinohatchery.core.sound

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.dinohatchery.BuildConfig
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.model.GameSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 배경 음악 (명세 14-2, 14-6). MediaPlayer 로 반복 재생하고, 볼륨 조절로 크로스페이드·징글 줄이기·포커스 줄이기를 한다.
 *
 * 소리를 내는 조건: 설정을 불러왔고 · BGM 이 켜져 있고 · 음량 > 0 · 앱이 화면에 보이고(ProcessLifecycleOwner STARTED) ·
 * 오디오 포커스를 갖고 있다. 하나라도 어긋나면 그 자리에서 멈추고(pause, 위치 유지), 다시 맞으면 이어서 튼다(0.3초 페이드 인).
 *
 * - 곡이 바뀌면 0.5초 크로스페이드: 이전 곡은 줄이며 끝낸 뒤 풀고, 새 곡은 0 에서 올린다. 같은 곡이면 끊지 않는다.
 * - 징글: [duck] 으로 30% 까지 줄였다가 끝나면 되돌린다(겹치면 가장 늦게 끝나는 징글까지).
 * - 오디오 포커스: 다른 앱이 계속 소리를 내면(LOSS) 멈추고 우리 앱으로 돌아올 때 다시 요청한다. 잠깐(LOSS_TRANSIENT)이면 멈췄다가
 *   돌려받으면 이어서, "작게 해 달라"(CAN_DUCK)면 20% 로 줄인다.
 * - 결정(D-256): 멈출 때는 포커스를 돌려준다 → 우리 앱이 조용할 때 다른 앱 소리를 막지 않는다.
 * - res/raw 에 파일이 없으면 조용히 아무것도 하지 않는다(디버그 빌드만 로그).
 * - 모든 상태·MediaPlayer 는 메인 스레드에서만 다룬다.
 */
@Singleton
class BgmPlayer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    /** 재생 중(또는 멈춰 둔) 곡 하나. [fade] 는 크로스페이드·이어 틀기용 0~1 비율. */
    private class Voice(val key: SoundKey, val player: MediaPlayer) {
        var fade = 0f
        var fadeJob: Job? = null
    }

    private enum class Focus { NONE, GAINED, DUCKED, PAUSED, LOST }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager: AudioManager? = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var track: SoundKey? = null
    private var settings: GameSettings? = null
    private var inForeground = false
    private var focus = Focus.NONE
    private var focusRequest: AudioFocusRequest? = null

    private var current: Voice? = null
    private val fadingOut = mutableListOf<Voice>()
    private val missing = mutableSetOf<SoundKey>()

    /** 징글 줄이기 비율(1 = 원래, 0.3 = 징글 중). */
    private var duckLevel = 1f
    private var duckJob: Job? = null
    private var duckUntilMillis = 0L

    init {
        scope.launch(Dispatchers.Main.immediate) {
            ProcessLifecycleOwner.get().lifecycle.addObserver(
                LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            inForeground = true
                            // 다른 앱 때문에 멈췄던 것도 우리 앱으로 돌아오면 다시 튼다(포커스를 새로 요청).
                            if (focus == Focus.LOST) focus = Focus.NONE
                        }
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

    /** 지금 장면의 곡. 같은 곡이면 그대로 이어 튼다. */
    /** 틀 곡을 정한다. null 이면 배경 음악 없음 → 틀던 곡을 살짝 줄이며 멈추고 푼다. */
    fun setTrack(key: SoundKey?) = onMain {
        if ((key != null && key.kind != SoundKind.BGM) || track == key) return@onMain
        track = key
        update()
    }

    /** 징글이 나오는 [millis] 동안 BGM 을 [GameConfig.Sound.JINGLE_DUCK] 로 줄인다. */
    fun duck(millis: Long) = onMain {
        val until = android.os.SystemClock.elapsedRealtime() + millis
        if (until <= duckUntilMillis && duckJob?.isActive == true) return@onMain
        duckUntilMillis = until
        duckJob?.cancel()
        duckJob = scope.launch(Dispatchers.Main.immediate) {
            animate(from = duckLevel, to = GameConfig.Sound.JINGLE_DUCK, millis = GameConfig.Sound.DUCK_RAMP_MILLIS) {
                duckLevel = it
                applyVolumes()
            }
            delay((duckUntilMillis - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            animate(from = duckLevel, to = 1f, millis = GameConfig.Sound.DUCK_RAMP_MILLIS) {
                duckLevel = it
                applyVolumes()
            }
        }
    }

    // ─── 내부 (메인 스레드) ───

    private fun update() {
        val s = settings
        val wanted = track
        if (wanted == null) {
            // 배경 음악이 없는 장면(시작 화면): 틀던 곡은 크로스페이드 시간 동안 줄이며 끝낸다.
            fadeOutCurrent()
            abandonFocus()
            return
        }
        val audible = s != null && s.bgmEnabled && s.bgmVolume > 0f && inForeground && wanted != null && wanted !in missing
        if (!audible) {
            pauseAll()
            abandonFocus()
            return
        }
        if (!ensureFocus() || focus == Focus.PAUSED || focus == Focus.LOST) {
            pauseAll()
            return
        }
        val c = current
        if (c == null || c.key != wanted) {
            crossfadeTo(wanted)
            return
        }
        if (!c.player.isPlaying) {
            // 앱으로 돌아옴·BGM 다시 켬·포커스 돌려받음: 멈춘 자리에서 살짝 올리며 이어 튼다.
            runCatching { c.player.start() }
            fade(c, to = 1f, millis = GameConfig.Sound.RESUME_FADE_MILLIS)
        }
        applyVolumes()
    }

    /** 지금 곡을 [GameConfig.Sound.CROSSFADE_MILLIS] 동안 줄이며 끝낸다(멈춰 있던 곡은 바로 푼다). */
    private fun fadeOutCurrent() {
        current?.let { old ->
            current = null
            if (old.player.isPlaying) {
                fadingOut += old
                fade(old, to = 0f, millis = GameConfig.Sound.CROSSFADE_MILLIS) { release(old) }
            } else {
                release(old)
            }
        }
    }

    private fun crossfadeTo(key: SoundKey) {
        fadeOutCurrent()
        val player = create(key) ?: return
        if (BuildConfig.DEBUG) Log.d(TAG, "♪ ${key.baseName} (크로스페이드 ${GameConfig.Sound.CROSSFADE_MILLIS}ms)")
        val voice = Voice(key, player)
        current = voice
        player.setVolume(0f, 0f)
        runCatching { player.start() }
        fade(voice, to = 1f, millis = GameConfig.Sound.CROSSFADE_MILLIS)
    }

    /** 위치를 그대로 두고 멈춘다. 다시 틀 때 0 에서 올라오도록 페이드 비율을 0 으로 둔다. 꺼지던 곡은 바로 푼다. */
    private fun pauseAll() {
        fadingOut.toList().forEach(::release)
        val c = current ?: return
        c.fadeJob?.cancel()
        c.fade = 0f
        runCatching { if (c.player.isPlaying) c.player.pause() }
    }

    private fun fade(voice: Voice, to: Float, millis: Long, onEnd: (() -> Unit)? = null) {
        voice.fadeJob?.cancel()
        voice.fadeJob = scope.launch(Dispatchers.Main.immediate) {
            animate(from = voice.fade, to = to, millis = millis) {
                voice.fade = it
                applyVolume(voice)
            }
            onEnd?.invoke()
        }
    }

    private suspend fun animate(from: Float, to: Float, millis: Long, onStep: (Float) -> Unit) {
        val steps = (millis / GameConfig.Sound.FADE_STEP_MILLIS).toInt().coerceAtLeast(1)
        for (i in 1..steps) {
            onStep(from + (to - from) * i / steps)
            if (i < steps) delay(GameConfig.Sound.FADE_STEP_MILLIS)
        }
    }

    private fun applyVolumes() {
        current?.let(::applyVolume)
        fadingOut.forEach(::applyVolume)
    }

    private fun applyVolume(voice: Voice) {
        val base = settings?.bgmVolume ?: 0f
        val focusLevel = if (focus == Focus.DUCKED) GameConfig.Sound.FOCUS_DUCK else 1f
        val v = (base * voice.fade * duckLevel * focusLevel).coerceIn(0f, 1f)
        runCatching { voice.player.setVolume(v, v) }
    }

    private fun release(voice: Voice) {
        voice.fadeJob?.cancel()
        fadingOut -= voice
        if (current === voice) current = null
        runCatching { voice.player.release() }
    }

    // 결정(D-058 과 같은 이유): 에셋을 파일만 넣으면 되도록 이름으로 찾는다(res/raw/keep.xml 로 축소 방지).
    @SuppressLint("DiscouragedApi")
    private fun create(key: SoundKey): MediaPlayer? {
        val resId = context.resources.getIdentifier(key.baseName, "raw", context.packageName)
        val sessionId = audioManager?.generateAudioSessionId() ?: AudioManager.AUDIO_SESSION_ID_GENERATE
        val player = if (resId == 0) null else runCatching { MediaPlayer.create(context, resId, attributes, sessionId) }.getOrNull()
        if (player == null) {
            missing += key
            if (BuildConfig.DEBUG) Log.d(TAG, "BGM ${key.baseName} 을 틀 수 없어요(파일 없음·읽기 실패) → 조용히 넘어가요")
            return null
        }
        player.isLooping = true
        player.setOnErrorListener { mp, _, _ ->
            // 재생 중 고장(디코더 오류 등): 이 곡은 풀고 조용히 넘어간다. 다음 곡 바꿈에서 다시 시도한다.
            (listOf(current) + fadingOut).firstOrNull { it?.player === mp }?.let(::release)
            true
        }
        return player
    }

    // ─── 오디오 포커스 ───

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        focus = when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> Focus.GAINED
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> Focus.DUCKED
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> Focus.PAUSED
            AudioManager.AUDIOFOCUS_LOSS -> Focus.LOST
            else -> focus
        }
        if (focus == Focus.LOST) abandonFocus(keepLost = true)
        update()
    }

    /** 포커스가 없으면 요청한다. 거절되면 false (틀지 않는다). */
    private fun ensureFocus(): Boolean {
        if (focus == Focus.GAINED || focus == Focus.DUCKED || focus == Focus.PAUSED) return true
        if (focus == Focus.LOST) return false
        val am = audioManager ?: return true.also { focus = Focus.GAINED }
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            // 줄이기는 우리가 직접 한다(CAN_DUCK 을 받아 20%).
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener(focusListener, mainHandler)
            .build()
        val granted = runCatching { am.requestAudioFocus(request) }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        if (granted != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        focusRequest = request
        focus = Focus.GAINED
        return true
    }

    private fun abandonFocus(keepLost: Boolean = false) {
        focusRequest?.let { r -> runCatching { audioManager?.abandonAudioFocusRequest(r) } }
        focusRequest = null
        if (!keepLost) focus = Focus.NONE
    }

    private inline fun onMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post { block() }
    }

    private companion object {
        const val TAG = "BgmPlayer"
    }
}
