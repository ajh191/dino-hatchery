package com.dinohatchery.feature.start.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.dinohatchery.data.auth.GoogleIdTokenRequester
import com.dinohatchery.data.auth.GoogleIdTokenResult
import kotlinx.coroutines.launch

/**
 * Sign in with Google 창을 띄우는 함수를 돌려준다 (FN-SYS-003). 창은 Activity 위에 떠야 하므로 화면이 띄우고,
 * 받은 결과(토큰 또는 실패)만 ViewModel 에 넘긴다(D-166). 시작 화면과 설정(계정 연결)이 함께 쓴다.
 */
@Composable
fun rememberGoogleSignInLauncher(onResult: (GoogleIdTokenResult) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    val requester = remember(context) { GoogleIdTokenRequester(context.applicationContext) }
    return remember(context, requester, scope) {
        { scope.launch { currentOnResult(requester.request(context)) } }
    }
}
