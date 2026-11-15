package com.dinohatchery.data.sync

import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.local.db.dao.SaveSnapshotDao
import com.dinohatchery.data.local.seed.InitialSeedStore
import com.dinohatchery.data.local.seed.NewUserSeed
import com.dinohatchery.data.repository.TransactionRunner
import javax.inject.Inject

/**
 * 기기 진행 데이터(Room) ↔ 클라우드 저장 한 벌([SaveSnapshot]) (FN-SYS-004 의 기기 쪽 절반).
 * Firestore 읽기·쓰기는 FirestoreSaveDataSource, 업로드 시점과 병합은 [SyncManager] 가 맡는다.
 */
interface SaveSnapshotStore {
    /** 지금 진행 데이터 전부를 한 순간의 값으로 묶는다. */
    suspend fun export(): SaveSnapshot

    /** 진행 데이터를 [snapshot] 으로 통째로 바꾼다(클라우드 기록 내려받기). 실패하면 기기 기록이 그대로 남는다. */
    suspend fun import(snapshot: SaveSnapshot)

    /** 진행 데이터를 지우고 신규 유저 초기 상태로 되돌린다(로그아웃, FN-SYS-003). 한 트랜잭션이라 반쪽 상태가 없다. */
    suspend fun resetToNewUser()
}

class RoomSaveSnapshotStore @Inject constructor(
    private val dao: SaveSnapshotDao,
    private val seedStore: InitialSeedStore,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
) : SaveSnapshotStore {

    override suspend fun export(): SaveSnapshot = dao.readAll().toSnapshot(updatedAt = clock.nowMillis())

    override suspend fun import(snapshot: SaveSnapshot) = dao.replaceAll(snapshot.toRows())

    override suspend fun resetToNewUser() = transactionRunner {
        dao.clearAll()
        seedStore.write(NewUserSeed.fromConfig(clock.nowMillis()))
    }
}
