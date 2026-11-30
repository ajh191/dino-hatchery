package com.dinohatchery.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dinohatchery.domain.model.AccountMode
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.CloudUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton

/** 계정 DataStore(파일 "account") 를 설정 DataStore 와 구분하는 한정자. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AccountPreferences

/**
 * 계정 상태 저장 (FN-SYS-003, 명세 6절 DataStore: accountMode, uid, displayName, lastCloudSavedAt, startScreenDone).
 *
 * 결정(D-164): 설정(settings)과 다른 파일에 둔다 → 백업 규칙이 설정·진행 데이터만 포함하므로 계정 파일은 자동 백업에서 빠진다.
 * 닉네임(D-314)도 여기에 둔다 → 자동 백업에 들어가지 않고, 로그아웃하면 지워져 다른 계정으로 넘어가지 않는다.
 * 백업으로 앱을 되살려도 "로그인된 것처럼" 보이지 않고 시작 화면부터 다시 고른다(Firebase 로그인 정보도 백업에 없다).
 */
@Singleton
class AccountDataStore @Inject constructor(
    @param:AccountPreferences private val dataStore: DataStore<Preferences>,
) {
    val account: Flow<AccountState> = dataStore.data
        // 결정: 파일이 깨졌으면 앱을 멈추지 않고 "아직 고르지 않음" 으로 본다 → 시작 화면에서 다시 고른다.
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            AccountState(
                mode = prefs[Keys.MODE]?.let { name -> AccountMode.entries.firstOrNull { it.name == name } },
                uid = prefs[Keys.UID],
                displayName = prefs[Keys.DISPLAY_NAME],
                nickname = prefs[Keys.NICKNAME],
                nicknameAsked = prefs[Keys.NICKNAME_ASKED] ?: false,
                lastCloudSavedAt = prefs[Keys.LAST_CLOUD_SAVED_AT],
                startScreenDone = prefs[Keys.START_SCREEN_DONE] ?: false,
                lastPlayedAt = prefs[Keys.LAST_PLAYED_AT],
            )
        }

    /** 게스트로 시작(0.1). 다음 실행부터 시작 화면 없이 메인으로(0.2). */
    suspend fun setGuest() {
        dataStore.edit { prefs ->
            prefs[Keys.MODE] = AccountMode.GUEST.name
            prefs.remove(Keys.UID)
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.NICKNAME)
            prefs.remove(Keys.NICKNAME_ASKED)
            prefs.remove(Keys.LAST_CLOUD_SAVED_AT)
            prefs[Keys.START_SCREEN_DONE] = true
        }
    }

    /**
     * Google 계정으로 확정한다(병합까지 끝난 뒤). [cloudSavedAt] 은 병합 때 클라우드에 있다고 확인한 사본의 시각,
     * [nickname] 은 그 계정의 클라우드 기록에 있던 닉네임(없으면 null → 한 번 물어본다).
     */
    suspend fun setGoogle(user: CloudUser, cloudSavedAt: Long?, nickname: String? = null) {
        dataStore.edit { prefs ->
            prefs[Keys.MODE] = AccountMode.GOOGLE.name
            prefs[Keys.UID] = user.uid
            if (user.displayName.isNullOrBlank()) prefs.remove(Keys.DISPLAY_NAME) else prefs[Keys.DISPLAY_NAME] = user.displayName
            if (nickname == null) prefs.remove(Keys.NICKNAME) else prefs[Keys.NICKNAME] = nickname
            prefs.remove(Keys.NICKNAME_ASKED)
            if (cloudSavedAt == null) prefs.remove(Keys.LAST_CLOUD_SAVED_AT) else prefs[Keys.LAST_CLOUD_SAVED_AT] = cloudSavedAt
            prefs[Keys.START_SCREEN_DONE] = true
        }
    }

    /**
     * 클라우드가 [savedAt] 사본을 받았다. 지금도 같은 계정([uid])으로 로그인 중일 때만, 더 새 시각일 때만 적는다
     * → 늦게 도착한 옛 저장 확인이 시각을 되돌리거나, 로그아웃 뒤에 적히지 않는다.
     */
    suspend fun recordCloudSave(uid: String, savedAt: Long) {
        dataStore.edit { prefs ->
            if (prefs[Keys.MODE] != AccountMode.GOOGLE.name || prefs[Keys.UID] != uid) return@edit
            val previous = prefs[Keys.LAST_CLOUD_SAVED_AT]
            if (previous == null || savedAt > previous) prefs[Keys.LAST_CLOUD_SAVED_AT] = savedAt
        }
    }

    /** 닉네임을 저장한다. 지금 Google 로그인일 때만(저장하는 사이 로그아웃했으면 false 이고 아무것도 바꾸지 않는다). */
    suspend fun setNickname(nickname: String): Boolean {
        var saved = false
        dataStore.edit { prefs ->
            saved = prefs[Keys.MODE] == AccountMode.GOOGLE.name
            if (!saved) return@edit
            prefs[Keys.NICKNAME] = nickname
            prefs[Keys.NICKNAME_ASKED] = true
        }
        return saved
    }

    /** 닉네임을 나중에 정하기로 했다 → 다시 묻지 않는다. */
    suspend fun setNicknameAsked() {
        dataStore.edit { prefs ->
            if (prefs[Keys.MODE] == AccountMode.GOOGLE.name) prefs[Keys.NICKNAME_ASKED] = true
        }
    }

    suspend fun setLastPlayedAt(at: Long) {
        dataStore.edit { it[Keys.LAST_PLAYED_AT] = at }
    }

    /** 로그아웃: 계정 정보를 모두 지운다 → 다음 화면은 시작 화면(0.0). */
    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val MODE = stringPreferencesKey("account_mode")
        val UID = stringPreferencesKey("uid")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val NICKNAME = stringPreferencesKey("nickname")
        val NICKNAME_ASKED = booleanPreferencesKey("nickname_asked")
        val LAST_CLOUD_SAVED_AT = longPreferencesKey("last_cloud_saved_at")
        val START_SCREEN_DONE = booleanPreferencesKey("start_screen_done")
        val LAST_PLAYED_AT = longPreferencesKey("last_played_at")
    }

    companion object {
        /** 실제 파일 이름은 "$FILE_NAME.preferences_pb" (filesDir/datastore/ 아래). 백업 규칙에 넣지 않는다. */
        const val FILE_NAME = "account"
    }
}
