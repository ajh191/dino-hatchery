package com.dinohatchery.core.sound

import com.dinohatchery.core.config.GameConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 공룡 한 마리의 목소리 그룹과 피치 (명세 14-5). roar_{speciesId} 를 불러오지 못했을 때만
 * [group] 소리(voice_*)를 [rate] 재생 속도로 대신 낸다(작은 공룡일수록 높게).
 */
data class VoiceProfile(val group: SoundKey, val rate: Float)

/**
 * app/src/main/assets/voices.json 파서. 결정(D-257): 이 파일은 tools/soundgen build 가 recipes/roars.toml 과
 * dinosaurs.json 몸길이로 만든다(울음소리 레시피와 늘 같은 음높이 계산) → 손으로 고치지 않는다.
 * rate = 그 공룡 울음의 기본 음높이 ÷ 그룹 목소리 파일의 기본 음높이.
 */
object VoiceProfileParser {
    const val ASSET_FILE_NAME = "voices.json"

    @Serializable
    private data class VoiceFile(val voices: Map<String, VoiceJson>)

    @Serializable
    private data class VoiceJson(val group: String, val rate: Float)

    private val json = Json { ignoreUnknownKeys = true }

    /** 모르는 그룹은 건너뛰고, 재생 속도는 SoundPool 이 받는 범위로 자른다. 형식이 틀리면 예외. */
    fun parse(text: String): Map<String, VoiceProfile> =
        json.decodeFromString<VoiceFile>(text).voices.mapNotNull { (speciesId, v) ->
            val group = SoundKey.voiceFor(v.group) ?: return@mapNotNull null
            speciesId to VoiceProfile(group, v.rate.coerceIn(GameConfig.Sound.MIN_RATE, GameConfig.Sound.MAX_RATE))
        }.toMap()
}
