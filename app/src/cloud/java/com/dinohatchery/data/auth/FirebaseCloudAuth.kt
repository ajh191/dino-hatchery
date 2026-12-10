package com.dinohatchery.data.auth

import android.util.Log
import com.dinohatchery.domain.model.CloudUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Firebase Auth 로그인 세션 (FN-SYS-003). 클라우드 빌드(D-320)에만 있다. */
class FirebaseCloudAuth @Inject constructor(
    private val firebase: FirebaseServices,
) : CloudAuth {

    override suspend fun signInWithGoogleToken(idToken: String): CloudUser? {
        val auth = firebase.auth() ?: run {
            Log.w(TAG, "Firebase 가 설정되지 않았어요(app/google-services.json 없음). docs/FIREBASE_SETUP.md 참고")
            return null
        }
        return try {
            val user = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
            user?.let { CloudUser(uid = it.uid, displayName = it.displayName) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Firebase 로그인 실패", e)
            null
        }
    }

    override fun currentUid(): String? = firebase.auth()?.currentUser?.uid

    override fun signOut() {
        firebase.auth()?.signOut()
    }

    private companion object {
        const val TAG = "AuthRepository"
    }
}
