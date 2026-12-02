package com.dinohatchery.domain.usecase

import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.sync.SyncManager
import com.dinohatchery.domain.logic.NicknameCheck
import com.dinohatchery.domain.logic.NicknameProblem
import com.dinohatchery.domain.logic.NicknameRules
import javax.inject.Inject

sealed interface SaveNicknameResult {
    data object Saved : SaveNicknameResult
    data class Invalid(val problem: NicknameProblem) : SaveNicknameResult

    /** Google 로그인 상태가 아니다(게스트, 저장하는 사이 로그아웃). 아무것도 바꾸지 않는다. */
    data object NotSignedIn : SaveNicknameResult
}

/**
 * 닉네임 정하기·바꾸기 (Google 로그인 사용자만, D-314). 기기에 저장하는 즉시 상단 바가 바뀌고,
 * 이어서 클라우드에도 올린다(오프라인이면 연결됐을 때) → 다른 기기에서 로그인해도 같은 닉네임이다.
 */
class SaveNicknameUseCase @Inject constructor(
    private val auth: AuthRepository,
    private val syncManager: SyncManager,
) {
    suspend operator fun invoke(text: String): SaveNicknameResult =
        when (val check = NicknameRules.check(text)) {
            is NicknameCheck.Invalid -> SaveNicknameResult.Invalid(check.problem)
            is NicknameCheck.Valid -> if (auth.saveNickname(check.nickname)) {
                syncManager.onNicknameChanged()
                SaveNicknameResult.Saved
            } else {
                SaveNicknameResult.NotSignedIn
            }
        }
}

/** [나중에 할게요]: 다시 묻지 않는다. 설정 5.2 나 프로필 화면에서 언제든 정할 수 있다. */
class SkipNicknameUseCase @Inject constructor(
    private val auth: AuthRepository,
) {
    suspend operator fun invoke() = auth.skipNickname()
}
