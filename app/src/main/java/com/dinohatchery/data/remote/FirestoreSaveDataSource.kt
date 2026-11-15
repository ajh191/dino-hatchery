package com.dinohatchery.data.remote

import com.dinohatchery.data.auth.FirebaseServices
import com.dinohatchery.data.sync.SaveSnapshot
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * 클라우드 저장 읽기·쓰기 (FN-SYS-004). 문서 하나: users/{uid}/save/main.
 * 시간 제한·재시도는 부르는 쪽(SyncManager)이 정한다.
 */
interface CloudSaveDataSource {
    /**
     * 서버에서 읽는다. 문서가 없으면 null.
     * @throws Exception 연결이 없거나, 권한이 없거나, 이 앱보다 새 형식일 때.
     */
    suspend fun load(uid: String): SaveSnapshot?

    /**
     * 문서를 [snapshot] 으로 통째로 바꾸고, 서버가 받았다고 알려 줄 때까지 기다린다.
     * 쓰기는 부르는 즉시 기기 캐시에 쌓인다 → 기다림을 취소해도(오프라인·시간 초과) 연결되면 자동으로 올라간다.
     * @throws Exception 서버가 거절했을 때(권한 등).
     */
    suspend fun save(uid: String, snapshot: SaveSnapshot)
}

/** Firebase 설정(google-services.json)이 없는 빌드에서 클라우드를 쓰려고 했다. */
class CloudUnavailableException : IllegalStateException("Firebase 가 설정되지 않았어요")

class FirestoreSaveDataSource @Inject constructor(
    private val firebase: FirebaseServices,
) : CloudSaveDataSource {

    /** 결정(D-167): 로그인 직후 병합은 서버 값을 본다(Source.SERVER) → 다른 기기에서 저장한 기록을 오래된 캐시로 착각하지 않는다. */
    override suspend fun load(uid: String): SaveSnapshot? {
        val document = document(uid).get(Source.SERVER).await()
        if (!document.exists()) return null
        return SaveSnapshotFirestoreCodec.decode(document.data.orEmpty())
    }

    override suspend fun save(uid: String, snapshot: SaveSnapshot) {
        document(uid).set(SaveSnapshotFirestoreCodec.encode(snapshot)).await()
    }

    private fun document(uid: String): DocumentReference {
        val firestore = firebase.firestore() ?: throw CloudUnavailableException()
        return firestore.collection(USERS).document(uid).collection(SAVE).document(MAIN)
    }

    private companion object {
        // firestore.rules 의 경로와 맞춘다.
        const val USERS = "users"
        const val SAVE = "save"
        const val MAIN = "main"
    }
}
