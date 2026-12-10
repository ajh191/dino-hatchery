package com.dinohatchery.data.auth

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase 인스턴스를 꺼내는 유일한 곳 (FN-SYS-003·004).
 *
 * 결정(D-163): app/google-services.json 없이 빌드하면 FirebaseApp 이 자동으로 만들어지지 않는다.
 * 그때는 null 을 돌려주고, 로그인은 "지금은 로그인할 수 없어요" 안내로 끝난다. 게스트 플레이는 Firebase 를 전혀 쓰지 않는다.
 */
@Singleton
class FirebaseServices @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    val isConfigured: Boolean get() = FirebaseApp.getApps(context).isNotEmpty()

    fun auth(): FirebaseAuth? = if (isConfigured) FirebaseAuth.getInstance() else null

    /** 결정(D-167): 기본 설정(기기 캐시 켜짐)을 쓴다 → 오프라인에서 저장하면 기기에 쌓였다가 연결되면 자동으로 올라간다. */
    fun firestore(): FirebaseFirestore? = if (isConfigured) FirebaseFirestore.getInstance() else null
}
