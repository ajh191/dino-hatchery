package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 재화 (단일 행, id = 0). 음수 방지는 WalletDao 의 조건부 UPDATE 가 맡는다.
 * 결정: 이 행이 있으면 "신규 유저 초기 상태 시드 완료" 로 본다 (RoomInitialSeedStore.isSeeded).
 */
@Entity(tableName = "wallet")
data class WalletEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val gold: Long,
    val diamond: Long,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}
