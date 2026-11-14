package com.dinohatchery.data.sync

import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.local.db.dao.SaveSnapshotDao
import javax.inject.Inject

/**
 * 기기 진행 데이터(Room) ↔ 클라우드 저장 한 벌([SaveSnapshot]) (FN-SYS-004 의 기기 쪽 절반).
 * Firestore 읽기·쓰기(FirestoreSaveDataSource)와 업로드 시점(SyncManager)은 FN-SYS-003·004 단계에서 이 위에 붙인다.
 */
interface SaveSnapshotStore {
    /** 지금 진행 데이터 전부를 한 순간의 값으로 묶는다. */
    suspend fun export(): SaveSnapshot

    /** 진행 데이터를 [snapshot] 으로 통째로 바꾼다(클라우드 기록 내려받기). 실패하면 기기 기록이 그대로 남는다. */
    suspend fun import(snapshot: SaveSnapshot)
}

class RoomSaveSnapshotStore @Inject constructor(
    private val dao: SaveSnapshotDao,
    private val clock: Clock,
) : SaveSnapshotStore {

    override suspend fun export(): SaveSnapshot = dao.readAll().toSnapshot(updatedAt = clock.nowMillis())

    override suspend fun import(snapshot: SaveSnapshot) = dao.replaceAll(snapshot.toRows())
}
