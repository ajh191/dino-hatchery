package com.dinohatchery.data.remote

import com.dinohatchery.data.sync.SaveSnapshot
import javax.inject.Inject

/**
 * 게스트 빌드(D-320)의 클라우드 저장: 클라우드가 없다. Google 계정 상태가 아니면 SyncManager 가 부르지 않고,
 * 불려도 google-services.json 이 없는 빌드(D-163)와 똑같이 [CloudUnavailableException] 으로 끝난다.
 */
class NoCloudSaveDataSource @Inject constructor() : CloudSaveDataSource {

    override suspend fun load(uid: String): SaveSnapshot? = throw CloudUnavailableException()

    override suspend fun save(uid: String, snapshot: SaveSnapshot) = throw CloudUnavailableException()
}
