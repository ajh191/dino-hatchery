package com.dinohatchery.core.haptic

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.data.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** 진동 종류. */
enum class HapticType {
    /** 알 탭: 아주 짧고 가볍게. */
    TAP,

    /** 균열 단계가 바뀔 때: 강하게. */
    CRACK,

    /** 부화: 두 번 톡톡. */
    HATCH,

    /** 미니게임에서 장애물에 부딪혔을 때: 강하게 한 번. */
    BUMP,
}

/** 진동. 설정에서 진동을 끄면 아무 일도 하지 않는다. */
interface HapticManager {
    fun perform(type: HapticType)
}

/**
 * Vibrator 기반 구현.
 * 결정: Compose HapticFeedback 은 기기의 "터치 진동" 설정이 꺼져 있으면 동작하지 않아서 Vibrator 를 쓴다
 * (일반 권한 VIBRATE 필요). Android 10+ 는 기기에 맞춘 기본 진동 효과, 그 아래는 짧은 단발 진동.
 * 결정(D-287): 용도(attributes)를 비워 두면 Android 가 짧은 진동을 "터치 피드백"(USAGE_TOUCH)으로 분류해서
 * 기기의 터치 진동 설정이 꺼져 있으면 버린다(삼성 기기에서 확인). 게임 진동이므로 미디어 용도로 보낸다.
 */
@Singleton
class VibratorHapticManager @Inject constructor(
    @ApplicationContext context: Context,
    settingsRepository: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) : HapticManager {

    @Volatile
    private var enabled = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    init {
        scope.launch { settingsRepository.settings.collect { enabled = it.vibrationEnabled } }
    }

    override fun perform(type: HapticType) {
        val v = vibrator ?: return
        if (!enabled || !v.hasVibrator()) return
        // 진동 서비스 오류로 게임이 멈추지 않게 한다.
        runCatching {
            val effect = effectFor(type)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                v.vibrate(effect, MEDIA_VIBRATION)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(effect, GAME_AUDIO)
            }
        }
    }

    private fun effectFor(type: HapticType): VibrationEffect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(
                when (type) {
                    HapticType.TAP -> VibrationEffect.EFFECT_TICK
                    HapticType.CRACK -> VibrationEffect.EFFECT_HEAVY_CLICK
                    HapticType.HATCH -> VibrationEffect.EFFECT_DOUBLE_CLICK
                    HapticType.BUMP -> VibrationEffect.EFFECT_HEAVY_CLICK
                },
            )
        } else {
            val millis = when (type) {
                HapticType.TAP -> TAP_MILLIS
                HapticType.CRACK -> CRACK_MILLIS
                HapticType.HATCH -> HATCH_MILLIS
                HapticType.BUMP -> BUMP_MILLIS
            }
            VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE)
        }

    private companion object {
        val MEDIA_VIBRATION: VibrationAttributes by lazy {
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA)
        }
        val GAME_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        const val TAP_MILLIS = 10L
        const val CRACK_MILLIS = 40L
        const val HATCH_MILLIS = 80L
        const val BUMP_MILLIS = 60L
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class HapticModule {
    @Binds
    abstract fun bindHapticManager(impl: VibratorHapticManager): HapticManager
}
