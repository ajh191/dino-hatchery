package com.dinohatchery.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dinohatchery.domain.model.GameSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 환경 설정 저장 (FN-SYS-002, DataStore Preferences).
 * 저장된 값이 없으면 GameSettings 기본값(= GameConfig.SettingsDefault)을 쓴다.
 */
@Singleton
class SettingsDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<GameSettings> = dataStore.data
        // 결정: 설정 파일이 깨져 읽을 수 없으면 앱을 멈추지 않고 기본값으로 동작한다.
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            val default = GameSettings()
            GameSettings(
                bgmEnabled = prefs[Keys.BGM_ENABLED] ?: default.bgmEnabled,
                bgmVolume = prefs[Keys.BGM_VOLUME] ?: default.bgmVolume,
                sfxEnabled = prefs[Keys.SFX_ENABLED] ?: default.sfxEnabled,
                sfxVolume = prefs[Keys.SFX_VOLUME] ?: default.sfxVolume,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: default.vibrationEnabled,
                notificationEnabled = prefs[Keys.NOTIFICATION_ENABLED] ?: default.notificationEnabled,
            )
        }

    /**
     * 알림 권한(Android 13+)을 이미 한 번 물어봤는지. 사용자 설정이 아니라 앱이 기억하는 값이다(FN-SYS-002).
     * 결정: 처음 알림이 필요한 순간(자동 망치 사용)에 한 번만 묻는다. 그 뒤로는 설정 화면의 알림 스위치로만 다시 묻는다.
     */
    val notificationPermissionAsked: Flow<Boolean> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[Keys.NOTIFICATION_PERMISSION_ASKED] ?: false }

    suspend fun setNotificationPermissionAsked() = put(Keys.NOTIFICATION_PERMISSION_ASKED, true)

    /**
     * 미니게임 플레이 캐릭터로 고른 공룡 id (FN-GAME-003). 고른 적이 없으면 null.
     * 결정: 진행 데이터가 아니라 "고른 것" 하나라서 설정과 같은 DataStore 에 둔다(Room 스키마 변경 없음).
     * 보유·탐험 여부는 읽을 때마다 다시 확인하므로(PlayCharacterRules) 이 값이 낡아도 문제없다.
     */
    val playCharacterId: Flow<String?> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[Keys.PLAY_CHARACTER_ID] }

    suspend fun setPlayCharacterId(speciesId: String) = put(Keys.PLAY_CHARACTER_ID, speciesId)

    suspend fun clearPlayCharacterId() {
        dataStore.edit { it.remove(Keys.PLAY_CHARACTER_ID) }
    }

    /**
     * 능력 안내 말풍선을 이미 본 공룡 id (명세 12-2: 공룡별로 처음 플레이할 때 한 번만).
     * 결정(D-229): 진행 기록이 아니라 기기의 "안내를 봤다" 기억이라 설정과 같은 DataStore 에 두고, 로그아웃해도 지우지 않는다.
     */
    val seenAbilityTips: Flow<Set<String>> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[Keys.SEEN_ABILITY_TIPS].orEmpty() }

    suspend fun markAbilityTipSeen(speciesId: String) {
        dataStore.edit { it[Keys.SEEN_ABILITY_TIPS] = it[Keys.SEEN_ABILITY_TIPS].orEmpty() + speciesId }
    }

    /**
     * 아이가 한 번 해내서 다시 보이지 않는 손가락 안내의 저장 이름(TutorialHint.storageKey, D-322).
     * D-229 와 같은 이유로 설정 DataStore 에 둔다(진행 기록이 아니라 "이 기기에서 해 봤다" 기억).
     */
    val doneTutorialHints: Flow<Set<String>> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[Keys.DONE_TUTORIAL_HINTS].orEmpty() }

    suspend fun markTutorialHintDone(storageKey: String) {
        dataStore.edit { it[Keys.DONE_TUTORIAL_HINTS] = it[Keys.DONE_TUTORIAL_HINTS].orEmpty() + storageKey }
    }

    suspend fun setBgmEnabled(enabled: Boolean) = put(Keys.BGM_ENABLED, enabled)

    suspend fun setBgmVolume(volume: Float) = put(Keys.BGM_VOLUME, volume.coerceVolume())

    suspend fun setSfxEnabled(enabled: Boolean) = put(Keys.SFX_ENABLED, enabled)

    suspend fun setSfxVolume(volume: Float) = put(Keys.SFX_VOLUME, volume.coerceVolume())

    suspend fun setVibrationEnabled(enabled: Boolean) = put(Keys.VIBRATION_ENABLED, enabled)

    suspend fun setNotificationEnabled(enabled: Boolean) = put(Keys.NOTIFICATION_ENABLED, enabled)

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    private fun Float.coerceVolume(): Float = coerceIn(MIN_VOLUME, MAX_VOLUME)

    private object Keys {
        val BGM_ENABLED = booleanPreferencesKey("bgm_enabled")
        val BGM_VOLUME = floatPreferencesKey("bgm_volume")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val NOTIFICATION_ENABLED = booleanPreferencesKey("notification_enabled")
        val NOTIFICATION_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val PLAY_CHARACTER_ID = stringPreferencesKey("play_character_id")
        val SEEN_ABILITY_TIPS = stringSetPreferencesKey("seen_ability_tips")
        val DONE_TUTORIAL_HINTS = stringSetPreferencesKey("done_tutorial_hints")
    }

    companion object {
        /** 실제 파일 이름은 "$FILE_NAME.preferences_pb" (filesDir/datastore/ 아래). */
        const val FILE_NAME = "settings"
        private const val MIN_VOLUME = 0f
        private const val MAX_VOLUME = 1f
    }
}
