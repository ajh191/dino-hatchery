package com.dinohatchery.data.auth

import android.content.Context

/**
 * 게스트 빌드(D-320)의 Sign in with Google: 로그인 화면이 없으니 불리지 않지만, 불려도 창을 띄우지 않고 실패로 끝난다.
 * 클라우드 빌드는 src/cloud/java 의 같은 이름 클래스(Credential Manager)를 쓴다.
 */
@Suppress("UNUSED_PARAMETER")
class GoogleIdTokenRequester(appContext: Context) {

    suspend fun request(activityContext: Context): GoogleIdTokenResult = GoogleIdTokenResult.Failed
}
