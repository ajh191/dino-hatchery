package com.dinohatchery.data.remote

import com.dinohatchery.data.sync.SaveSnapshot

/**
 * 클라우드 저장 읽기·쓰기 (FN-SYS-004). 문서 하나: users/{uid}/save/main.
 * 시간 제한·재시도는 부르는 쪽(SyncManager)이 정한다.
 * 결정(D-320): 클라우드 빌드는 Firestore 구현(src/cloud/java), 게스트 빌드는 늘 [CloudUnavailableException] 을 던지는 빈 구현(src/guest/java).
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

/** Firebase 설정(google-services.json)이 없는 빌드나 게스트 빌드(D-320)에서 클라우드를 쓰려고 했다. */
class CloudUnavailableException : IllegalStateException("Firebase 가 설정되지 않았어요")
