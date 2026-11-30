package com.dinohatchery.domain.model

/** 계정 종류 (FN-SYS-003). 저장된 이름은 바꾸지 않는다(DataStore 에 이름으로 저장, D-029 와 같은 규칙). */
enum class AccountMode {
    /** 로그인 없이 이 기기(Room)에만 저장. */
    GUEST,

    /** Google 로그인. 기기(Room)가 기준이고 클라우드(Firestore)에도 저장한다(FN-SYS-004). */
    GOOGLE,
}

/**
 * 계정 상태 (명세 6절 DataStore: accountMode, uid, displayName, lastCloudSavedAt, startScreenDone).
 *
 * @param mode null 이면 아직 시작 화면에서 고르지 않았다(첫 실행·로그아웃 직후).
 * @param uid / [displayName] Google 로그인일 때만 있다. 앱은 이 두 가지 말고 다른 Google 계정 정보를 쓰지 않는다(명세 9절).
 * @param nickname 아이가 직접 정한 닉네임(Google 로그인일 때만, D-314). 정하지 않았으면 null.
 * @param nicknameAsked 이 기기에서 닉네임을 정했거나 [나중에 할게요] 를 골랐다 → 다시 묻지 않는다.
 * @param lastCloudSavedAt 클라우드가 받았다고 확인한 마지막 사본의 시각(기기 시간). 없으면 아직 저장 전.
 * @param lastPlayedAt 이 기기에서 마지막으로 놀았던 시각(주요 기록이 바뀌었거나 앱을 닫은 때). 기록 고르기 팝업에 보인다.
 */
data class AccountState(
    val mode: AccountMode? = null,
    val uid: String? = null,
    val displayName: String? = null,
    val nickname: String? = null,
    val nicknameAsked: Boolean = false,
    val lastCloudSavedAt: Long? = null,
    val startScreenDone: Boolean = false,
    val lastPlayedAt: Long? = null,
) {
    /** 클라우드에 저장할 수 있는 로그인 상태. */
    val isGoogle: Boolean get() = mode == AccountMode.GOOGLE && uid != null

    /** "닉네임을 정해 볼까요?" 를 물어봐야 하는지(Google 로그인 뒤 한 번). */
    val shouldAskNickname: Boolean get() = isGoogle && nickname == null && !nicknameAsked
}

/** 상단 바 프로필에 보일 계정 (FN-SYS-005). 화면에 보일 글자는 화면이 strings.xml 로 정한다. */
sealed interface AccountProfile {
    data object Guest : AccountProfile

    /** @param displayName 보여 줄 이름: 닉네임, 없으면 Google 표시 이름. 둘 다 없으면 null → 화면이 "공룡 친구" 로 보여 준다. */
    data class Google(val displayName: String?) : AccountProfile
}

/** 프로필에 보일 계정. 아직 시작 화면에서 고르지 않았으면(첫 실행·로그아웃 직후) null → 로그인 직후 "Guest" 가 잠깐 보이지 않는다. */
fun AccountState.toProfile(): AccountProfile? = when {
    !startScreenDone -> null
    isGoogle -> AccountProfile.Google(nickname ?: displayName?.trim()?.ifEmpty { null })
    else -> AccountProfile.Guest
}

/** Firebase 로 로그인한 Google 계정. 앱은 uid 와 표시 이름만 쓴다(명세 9절). */
data class CloudUser(val uid: String, val displayName: String?)
