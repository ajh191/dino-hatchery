package com.dinohatchery.data.remote

import com.dinohatchery.data.auth.FirebaseServices
import com.dinohatchery.data.sync.SaveSnapshot
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Firestore 로 [CloudSaveDataSource] 를 구현한다. 클라우드 빌드(D-320)에만 있다. */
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
