package com.dinohatchery.data.auth

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException

/** Sign in with Google 결과. */
sealed interface GoogleIdTokenResult {
    data class Success(val idToken: String) : GoogleIdTokenResult

    /** 취소·기기에 계정 없음·네트워크 없음·설정 오류. 아이에게는 모두 같은 안내를 보여 준다(FN-SYS-003). */
    data object Failed : GoogleIdTokenResult
}

/**
 * Credential Manager 의 Sign in with Google 로 Google ID 토큰을 받는다 (FN-SYS-003).
 * 토큰은 곧바로 Firebase Auth 로 넘기고([AuthRepository.signInWithGoogleToken]) 저장하지 않는다.
 *
 * 결정(D-166): [GetSignInWithGoogleOption] 을 쓴다 → 아이가 [Google로 로그인] 을 눌렀을 때만 계정 고르기 창이 뜬다
 * (앱을 켤 때 저절로 로그인 창을 띄우거나 자동으로 계정을 고르지 않는다). 창은 Activity 위에 떠야 하므로 화면(Composable)이 부른다.
 */
class GoogleIdTokenRequester(private val appContext: Context) {

    suspend fun request(activityContext: Context): GoogleIdTokenResult {
        val clientId = webClientId() ?: run {
            Log.w(TAG, "default_web_client_id 가 없어요. Google 로그인을 켠 뒤 google-services.json 을 다시 받아 주세요(docs/FIREBASE_SETUP.md)")
            return GoogleIdTokenResult.Failed
        }
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
            .build()
        return try {
            val credential = CredentialManager.create(activityContext).getCredential(activityContext, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                Log.w(TAG, "예상하지 못한 자격 증명: ${credential.type}")
                GoogleIdTokenResult.Failed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.w(TAG, "기기에 Google 계정이 없어요(설정 → Google 에서 계정을 추가)", e)
            GoogleIdTokenResult.Failed
        } catch (e: Exception) {
            // 사용자 취소(GetCredentialCancellationException)·계정 없음·네트워크·토큰 해석 오류 모두 같은 안내.
            Log.w(TAG, "Google 로그인 창 실패", e)
            GoogleIdTokenResult.Failed
        }
    }

    /**
     * google-services 플러그인이 만드는 웹 클라이언트 id. json 이 없는 빌드에는 이 리소스가 없어서
     * R.string 으로 참조하면 컴파일되지 않는다 → 이름으로 찾는다(D-163).
     */
    @SuppressLint("DiscouragedApi")
    private fun webClientId(): String? {
        val resId = appContext.resources.getIdentifier(WEB_CLIENT_ID_RES, "string", appContext.packageName)
        return if (resId == 0) null else appContext.getString(resId).takeIf { it.isNotBlank() }
    }

    private companion object {
        const val TAG = "GoogleSignIn"
        const val WEB_CLIENT_ID_RES = "default_web_client_id"
    }
}
