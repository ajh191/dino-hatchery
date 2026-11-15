package com.dinohatchery.testutil

import androidx.test.core.app.ApplicationProvider
import com.dinohatchery.DinoHatcheryApp
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/**
 * MainActivity 를 띄우기 전에 게스트로 정해 시작 화면(0.0)을 건너뛴다 → 테스트가 바로 부화장에서 시작한다.
 * 같은 프로세스의 앱 싱글턴(계정 DataStore)으로 쓴다(같은 파일에 DataStore 를 하나 더 만들면 안 된다).
 * 사용: `@get:Rule(order = 0) val guest = StartAsGuestRule()` + `@get:Rule(order = 1) val composeRule = ...`
 */
class StartAsGuestRule : ExternalResource() {
    override fun before() {
        val app = ApplicationProvider.getApplicationContext<DinoHatcheryApp>()
        runBlocking { app.authRepository.saveGuest() }
    }
}
