package com.dinohatchery.data.auth

/** Sign in with Google 결과 (FN-SYS-003). 클라우드·게스트 빌드의 GoogleIdTokenRequester 가 함께 쓴다(D-320). */
sealed interface GoogleIdTokenResult {
    data class Success(val idToken: String) : GoogleIdTokenResult

    /** 취소·기기에 계정 없음·네트워크 없음·설정 오류. 아이에게는 모두 같은 안내를 보여 준다(FN-SYS-003). */
    data object Failed : GoogleIdTokenResult
}
