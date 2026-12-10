package com.dinohatchery.data.auth

import com.dinohatchery.data.local.datastore.AccountDataStore
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.CloudUser
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * 로그인·로그아웃·계정 상태 (FN-SYS-003).
 *
 * 결정(D-165): 계정 상태의 기준은 DataStore 다. Firebase 로그인은 병합(FN-SYS-004)까지 끝난 뒤에야
 * [saveGoogle] 로 확정한다 → 병합 중에 앱이 꺼져도 "반쯤 로그인" 상태가 남지 않는다(다음 실행 때 [signOutFirebase] 로 정리).
 */
interface AuthRepository {
    val account: Flow<AccountState>

    /** Credential Manager 로 받은 Google ID 토큰으로 Firebase 에 로그인한다. 실패하면 null. 계정 상태는 아직 바꾸지 않는다. */
    suspend fun signInWithGoogleToken(idToken: String): CloudUser?

    /** 지금 Firebase 에 로그인된 uid. Firebase 설정 전이거나 로그인 전이면 null. */
    fun currentFirebaseUid(): String?

    /** 게스트로 시작한다(시작 화면 완료). */
    suspend fun saveGuest()

    /**
     * Google 계정으로 확정한다(시작 화면 완료). [cloudSavedAt] = 클라우드에 있다고 확인한 사본의 시각,
     * [nickname] = 그 계정의 클라우드 기록에 있던 닉네임.
     */
    suspend fun saveGoogle(user: CloudUser, cloudSavedAt: Long?, nickname: String? = null)

    /** 닉네임을 저장한다(D-314). Google 로그인이 아니면 false 이고 아무것도 바꾸지 않는다. */
    suspend fun saveNickname(nickname: String): Boolean

    /** 닉네임을 나중에 정하기로 했다 → 다시 묻지 않는다. */
    suspend fun skipNickname()

    /** 클라우드가 [savedAt] 사본을 받았다(같은 계정일 때만, 더 새 시각만 적는다). */
    suspend fun recordCloudSave(uid: String, savedAt: Long)

    /** 이 기기에서 마지막으로 논 시각. */
    suspend fun recordPlayed(at: Long)

    /** Firebase 로그인만 끊는다(병합 취소·실패, 남은 세션 정리). 계정 상태는 그대로 둔다. */
    fun signOutFirebase()

    /** 계정 정보를 지운다(로그아웃 → 다음은 시작 화면). Firebase 로그인은 [signOutFirebase] 로 따로 끊는다. */
    suspend fun clearAccount()
}

/**
 * Firebase Auth 로그인 세션 (FN-SYS-003). 결정(D-320): 클라우드 빌드는 Firebase 구현(src/cloud/java), 게스트 빌드는
 * 늘 로그아웃된 빈 구현(src/guest/java)을 쓴다 → 계정 상태(DataStore)를 다루는 [DataStoreAuthRepository] 는 두 빌드가 같다.
 */
interface CloudAuth {
    /** Google ID 토큰으로 로그인한다. 실패하거나 Firebase 가 없으면 null. */
    suspend fun signInWithGoogleToken(idToken: String): CloudUser?

    /** 지금 로그인된 uid. 로그인 전이거나 Firebase 가 없으면 null. */
    fun currentUid(): String?

    fun signOut()
}

class DataStoreAuthRepository @Inject constructor(
    private val accountDataStore: AccountDataStore,
    private val cloudAuth: CloudAuth,
) : AuthRepository {

    override val account: Flow<AccountState> = accountDataStore.account

    override suspend fun signInWithGoogleToken(idToken: String): CloudUser? = cloudAuth.signInWithGoogleToken(idToken)

    override fun currentFirebaseUid(): String? = cloudAuth.currentUid()

    override suspend fun saveGuest() = accountDataStore.setGuest()

    override suspend fun saveGoogle(user: CloudUser, cloudSavedAt: Long?, nickname: String?) =
        accountDataStore.setGoogle(user, cloudSavedAt, nickname)

    override suspend fun saveNickname(nickname: String): Boolean = accountDataStore.setNickname(nickname)

    override suspend fun skipNickname() = accountDataStore.setNicknameAsked()

    override suspend fun recordCloudSave(uid: String, savedAt: Long) = accountDataStore.recordCloudSave(uid, savedAt)

    override suspend fun recordPlayed(at: Long) = accountDataStore.setLastPlayedAt(at)

    override fun signOutFirebase() = cloudAuth.signOut()

    override suspend fun clearAccount() = accountDataStore.clear()
}
