package com.dinohatchery.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 재화 (단일 행, id = 0). 음수 방지는 WalletDao 의 조건부 UPDATE 가 맡는다.
 * 결정: 이 행이 있으면 "신규 유저 초기 상태 시드 완료" 로 본다 (RoomInitialSeedStore.isSeeded).
 *
 * FN-SHOP-004(DB 4): 다이아를 무료([freeDiamond])·유료([paidDiamond])로 나눴다. 예전 diamond 칸은 이름만 바꿔 freeDiamond 가 됐다
 * (그때까지의 다이아는 모두 게임에서 받은 무료 다이아였다). 화면에는 합계만 보인다.
 */
@Entity(tableName = "wallet")
data class WalletEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val gold: Long,
    val freeDiamond: Long,
    @ColumnInfo(defaultValue = "0") val paidDiamond: Long = 0,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}
