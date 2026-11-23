package com.dinohatchery.core.sound

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.dinohatchery.BuildConfig
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.coroutine.IoDispatcher
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.model.GameSettings
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 게임 소리 (명세 14절). 화면·기능 코드는 [SoundKey] 로만 부른다. 설정(FN-SYS-002)의 ON/OFF·음량을 즉시 따르고,
 * 파일이 없거나 읽지 못한 키는 조용히 넘어간다(디버그 빌드에서만 로그) — 앱이 멈추지 않는다.
 */
interface SoundManager {
    /** 지금 장면(마지막으로 [setScene] 한 값). */
    val scene: SoundScene

    /**
     * 효과음·징글·울음소리를 한 번 재생한다. 효과음이 꺼져 있으면 무시한다. 징글이면 그동안 BGM 을 30% 로 줄인다.
     * @param volume 이 소리만의 음량 비율(0~1). 효과음 음량 설정에 곱한다.
     * @param variant 변형을 부르는 쪽이 고르는 키(코인 연속)의 번호(1부터).
     * @param rate 재생 속도(피치). null 이면 1.0, 반복 효과음은 ±5% 랜덤.
     */
    fun play(key: SoundKey, volume: Float = 1f, variant: Int? = null, rate: Float? = null)

    /** 공룡 울음소리 roar_{speciesId}. 불러오지 못하면 목소리 그룹(voice_*)을 공룡별 피치로 대신 재생한다(14-5). */
    fun playRoar(speciesId: String)

    /** 곧 낼 소리를 미리 읽어 둔다(재생하지 않음). 처음 재생할 때 읽느라 늦어지지 않게(부화 공개의 울음소리 등). */
    fun prepare(key: SoundKey)

    /** 설정 화면 음량 미리 듣기: 저장된 ON/OFF 와 상관없이 [volume](0.0~1.0) 으로 한 번 재생한다. */
    fun preview(key: SoundKey, volume: Float)

    /** 화면 묶음이 바뀌었다 → 그 장면의 BGM(같은 곡이면 이어서, 다르면 크로스페이드) + 효과음 묶음 미리 불러오기/해제. */
    fun setScene(scene: SoundScene)

    /** 소리 길이(ms). 모르면 null. 징글 → 울음소리처럼 이어 틀 때 쓴다. */
    suspend fun durationMillis(key: SoundKey): Long?
}

/**
 * SoundPool(효과음, 최대 동시 8개) + [BgmPlayer](배경 음악) 구현.
 *
 * - 장면별 미리 불러오기: [setScene] 때 공통 + 그 장면 묶음을 읽고, 다른 게임 묶음(부화장·러닝·운석)은 해제한다.
 *   [SoundBundle.ON_DEMAND](울음소리·드문 징글)와 아직 안 읽은 키는 처음 재생할 때 읽고, 읽기가 끝나면 바로 재생한다.
 * - 효과음 OFF 로 바꾸면 지금 나는 효과음도 바로 멈춘다. 앱이 화면 밖으로 가도 멈추고, 화면 밖에서는 새로 재생하지 않는다.
 * - 결정(D-058 과 같은 이유): 리소스 id 대신 이름(getIdentifier)으로 찾는다 → 파일이 빠져도 컴파일·실행이 된다
 *   (res/raw/keep.xml 로 릴리스 축소에서 지워지지 않게 했다).
 * - 상태는 메인 스레드에서만 바꾼다(다른 스레드에서 부르면 메인으로 넘긴다). SoundPool 읽기 완료 알림도 메인으로 온다.
 */
@Singleton
class SoundPoolSoundManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock,
    private val bgmPlayer: BgmPlayer,
) : SoundManager {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var settings: GameSettings? = null

    @Volatile
    override var scene: SoundScene = SoundScene.MAIN
        private set

    private var inForeground = false
    private val policy = SfxPlaybackPolicy()

    // SoundPool 은 메인 스레드에서 만들어야 읽기 완료 알림이 메인 Looper 로 온다 → 처음 쓸 때(메인) 만든다.
    private var pool: SoundPool? = null

    /** 파일 이름 → SoundPool 샘플 id (읽는 중 포함). */
    private val sampleIds = mutableMapOf<String, Int>()
    private val loaded = mutableSetOf<Int>()

    /** res/raw 에 없거나 읽기에 실패한 파일 이름. 다시 시도하지 않는다. */
    private val unavailable = mutableSetOf<String>()

    /** 읽기가 끝나면 재생할 것. 실패하면 [Pending.onFail](울음소리 → 목소리 그룹). */
    private class Pending(val playback: SfxPlayback, val onFail: (() -> Unit)?)

    private val pending = mutableMapOf<Int, Pending>()

    /** 최근에 튼 스트림 — 효과음 OFF·앱이 화면 밖으로 갈 때 멈춘다. */
    private val activeStreams = ArrayDeque<Int>()

    private val durations = ConcurrentHashMap<SoundKey, Long>()

    @Volatile
    private var voices: Map<String, VoiceProfile> = emptyMap()

    init {
        scope.launch(Dispatchers.Main.immediate) {
            ProcessLifecycleOwner.get().lifecycle.addObserver(
                LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> inForeground = true
                        Lifecycle.Event.ON_STOP -> {
                            inForeground = false
                            stopAllStreams()
                        }
                        else -> Unit
                    }
                },
            )
            loadScene(scene)
            settingsRepository.settings.collect {
                val wasOn = settings?.sfxEnabled != false
                settings = it
                if (wasOn && !it.sfxEnabled) stopAllStreams()
            }
        }
        scope.launch(ioDispatcher) {
            voices = runCatching {
                context.assets.open(VoiceProfileParser.ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { VoiceProfileParser.parse(it.readText()) }
            }.onFailure { debugLog("voices.json 을 읽지 못했어요: $it") }.getOrDefault(emptyMap())
            // 징글 길이를 미리 재 둔다 → 처음 징글을 틀 때도 BGM 줄이는 시간이 맞는다.
            SoundKey.entries.filter { it.kind == SoundKind.JINGLE }.forEach { durationMillis(it) }
        }
    }

    override fun play(key: SoundKey, volume: Float, variant: Int?, rate: Float?) = onMain {
        if (!inForeground) return@onMain
        val playback = policy.decide(key, settings, clock.elapsedRealtimeMillis(), volume, variant, rate) ?: return@onMain
        start(playback, onFail = null)
        if (key.kind == SoundKind.JINGLE) duckBgmFor(key)
    }

    override fun playRoar(speciesId: String) = onMain {
        if (!inForeground) return@onMain
        val key = SoundKey.roarFor(speciesId)
        val fallback = { playVoice(speciesId) }
        if (key == null) {
            fallback()
            return@onMain
        }
        val playback = policy.decide(key, settings, clock.elapsedRealtimeMillis()) ?: return@onMain
        start(playback, onFail = fallback)
    }

    override fun prepare(key: SoundKey) = onMain {
        if (key.kind != SoundKind.BGM) key.resourceNames.forEach(::sampleIdFor)
    }

    override fun preview(key: SoundKey, volume: Float) = onMain {
        val playback = policy.decidePreview(key, volume, clock.elapsedRealtimeMillis()) ?: return@onMain
        start(playback, onFail = null)
    }

    override fun setScene(scene: SoundScene) = onMain {
        this.scene = scene
        bgmPlayer.setTrack(scene.bgm)
        loadScene(scene)
    }

    override suspend fun durationMillis(key: SoundKey): Long? {
        durations[key]?.let { return it }
        val resId = resIdOf(key.resourceNames.first())
        if (resId == 0) return null
        val millis = withContext(ioDispatcher) {
            runCatching {
                context.resources.openRawResourceFd(resId).use { afd ->
                    MediaMetadataRetriever().run {
                        try {
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                        } finally {
                            release()
                        }
                    }
                }
            }.onFailure { debugLog("${key.baseName} 길이를 읽지 못했어요: $it") }.getOrNull()
        } ?: return null
        debugLog("⏱ ${key.baseName} = ${millis}ms")
        durations[key] = millis
        return millis
    }

    // ─── 내부 (메인 스레드) ───

    /** 목소리 그룹으로 대신: 공룡별 피치. 프로필이 없는 공룡은 소리 없이 넘어간다. */
    private fun playVoice(speciesId: String) {
        val profile = voices[speciesId]
        if (profile == null) {
            debugLog("$speciesId 의 목소리 그룹이 없어요(voices.json)")
            return
        }
        val playback = policy.decide(profile.group, settings, clock.elapsedRealtimeMillis(), rate = profile.rate) ?: return
        start(playback, onFail = null)
    }

    private fun start(playback: SfxPlayback, onFail: (() -> Unit)?) {
        val sampleId = sampleIdFor(playback.resourceName)
        when {
            sampleId == null -> onFail?.invoke()
            sampleId in loaded -> playLoaded(sampleId, playback)
            else -> pending[sampleId] = Pending(playback, onFail) // 읽는 중: 끝나면 재생(같은 소리는 마지막 요청 하나만).
        }
    }

    private fun playLoaded(sampleId: Int, playback: SfxPlayback) {
        val p = pool ?: return
        val streamId = p.play(sampleId, playback.volume, playback.volume, PRIORITY, NO_LOOP, playback.rate)
        // 디버그 빌드: 무엇을 어떤 음량·속도로 틀었는지 (기기에서 "이 동작에 이 소리" 를 확인할 때 logcat -s SoundManager).
        debugLog("▶ ${playback.resourceName} vol=${"%.2f".format(playback.volume)} rate=${"%.2f".format(playback.rate)}")
        if (streamId == 0) return
        activeStreams.addLast(streamId)
        while (activeStreams.size > TRACKED_STREAMS) activeStreams.removeFirst()
    }

    private fun stopAllStreams() {
        val p = pool ?: return
        activeStreams.forEach { runCatching { p.stop(it) } }
        activeStreams.clear()
        pending.clear()
    }

    private fun duckBgmFor(key: SoundKey) {
        val known = durations[key]
        if (known != null) {
            bgmPlayer.duck(known)
            return
        }
        bgmPlayer.duck(GameConfig.Sound.JINGLE_FALLBACK_MILLIS)
        scope.launch(Dispatchers.Main.immediate) { durationMillis(key)?.let(bgmPlayer::duck) }
    }

    /** 공통 + 장면 묶음을 읽고, 이 장면에 필요 없는 게임 묶음은 해제한다. 울음소리 등 그때그때 읽은 소리는 남겨 둔다. */
    private fun loadScene(scene: SoundScene) {
        val wanted = scene.preloadKeys.flatMap { it.resourceNames }.toSet()
        val releasable = SoundKey.entries
            .filter { it.bundle in SCENE_BUNDLES && it.bundle !in scene.bundles }
            .flatMap { it.resourceNames }
        val p = pool
        if (p != null) {
            for (name in releasable) {
                val id = sampleIds.remove(name) ?: continue
                loaded -= id
                pending -= id
                runCatching { p.unload(id) }
            }
        }
        wanted.forEach(::sampleIdFor)
    }

    private fun sampleIdFor(name: String): Int? {
        if (name in unavailable) return null
        sampleIds[name]?.let { return it }
        val resId = resIdOf(name)
        if (resId == 0) {
            unavailable += name
            debugLog("res/raw/$name 파일이 없어요 → 조용히 넘어가요")
            return null
        }
        val id = runCatching { soundPool().load(context, resId, PRIORITY) }.getOrNull()?.takeIf { it != 0 }
        if (id == null) {
            unavailable += name
            debugLog("res/raw/$name 을 SoundPool 에 넣지 못했어요")
            return null
        }
        sampleIds[name] = id
        return id
    }

    private fun soundPool(): SoundPool = pool ?: SoundPool.Builder()
        .setMaxStreams(GameConfig.Sound.MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
        .also { created ->
            created.setOnLoadCompleteListener { _, sampleId, status -> onMain { onLoaded(sampleId, status) } }
            pool = created
        }

    private fun onLoaded(sampleId: Int, status: Int) {
        val waiting = pending.remove(sampleId)
        if (status == LOAD_SUCCESS) {
            loaded += sampleId
            if (waiting != null && inForeground && settings?.sfxEnabled != false) playLoaded(sampleId, waiting.playback)
            return
        }
        // 읽기 실패(깨진 파일 등): 이 이름은 다시 시도하지 않는다.
        val name = sampleIds.entries.firstOrNull { it.value == sampleId }?.key
        if (name != null) {
            sampleIds -= name
            unavailable += name
            debugLog("res/raw/$name 을 읽지 못했어요(status=$status)")
        }
        waiting?.onFail?.invoke()
    }

    @SuppressLint("DiscouragedApi")
    private fun resIdOf(name: String): Int = context.resources.getIdentifier(name, "raw", context.packageName)

    private inline fun onMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post { block() }
    }

    private fun debugLog(message: String) {
        if (BuildConfig.DEBUG) Log.d(TAG, message)
    }

    private companion object {
        const val TAG = "SoundManager"
        val SCENE_BUNDLES = setOf(SoundBundle.HATCHERY, SoundBundle.RUNNER, SoundBundle.METEOR)
        const val PRIORITY = 1
        const val NO_LOOP = 0
        const val LOAD_SUCCESS = 0
        const val TRACKED_STREAMS = 16
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SoundModule {
    @Binds
    abstract fun bindSoundManager(impl: SoundPoolSoundManager): SoundManager
}
