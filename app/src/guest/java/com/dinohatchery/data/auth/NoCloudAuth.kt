package com.dinohatchery.data.auth

import com.dinohatchery.domain.model.CloudUser
import javax.inject.Inject

/** 게스트 빌드(D-320)의 로그인 세션: 늘 로그아웃 상태이고 로그인은 늘 실패한다. Firebase 를 쓰지 않는다. */
class NoCloudAuth @Inject constructor() : CloudAuth {

    override suspend fun signInWithGoogleToken(idToken: String): CloudUser? = null

    override fun currentUid(): String? = null

    override fun signOut() = Unit
}
