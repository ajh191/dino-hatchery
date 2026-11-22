package com.dinohatchery.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.dinohatchery.data.local.db.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

/**
 * 재화 DAO. 차감은 "잔액 >= 차감액" 조건부 UPDATE 한 문장이라 그 자체로 원자적이고 음수가 될 수 없다.
 * 반환값(바뀐 행 수)이 0 이면 잔액이 모자라서 차감하지 않은 것이다.
 */
@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet WHERE id = 0")
    fun observe(): Flow<WalletEntity?>

    @Query("SELECT * FROM wallet WHERE id = 0")
    suspend fun get(): WalletEntity?

    @Query("SELECT COUNT(*) FROM wallet")
    suspend fun count(): Int

    /** 같은 id 가 이미 있으면 예외(ABORT) → 트랜잭션 롤백. 시드가 두 번 들어가는 것을 막는 안전망. */
    @Insert
    suspend fun insert(entity: WalletEntity)

    @Query("UPDATE wallet SET gold = gold + :amount WHERE id = 0")
    suspend fun addGold(amount: Long): Int

    /** 게임에서 받은 다이아(신규 지급·퀴즈·미션·보상)는 무료 다이아다. */
    @Query("UPDATE wallet SET freeDiamond = freeDiamond + :amount WHERE id = 0")
    suspend fun addFreeDiamond(amount: Long): Int

    /** Google Play 결제로 산 다이아(FN-SHOP-004). */
    @Query("UPDATE wallet SET paidDiamond = paidDiamond + :amount WHERE id = 0")
    suspend fun addPaidDiamond(amount: Long): Int

    @Query("UPDATE wallet SET gold = gold - :amount WHERE id = 0 AND gold >= :amount")
    suspend fun spendGold(amount: Long): Int

    /**
     * 무료 다이아부터 쓰고 모자란 만큼만 유료 다이아에서 뺀다(DiamondSpending 과 같은 규칙, FN-SHOP-004).
     * SQLite 는 SET 의 식을 모두 바꾸기 전 값으로 계산하므로 두 칸이 같은 freeDiamond 를 본다.
     */
    @Query(
        "UPDATE wallet SET " +
            "paidDiamond = paidDiamond - MAX(0, :amount - freeDiamond), " +
            "freeDiamond = MAX(0, freeDiamond - :amount) " +
            "WHERE id = 0 AND freeDiamond + paidDiamond >= :amount",
    )
    suspend fun spendDiamond(amount: Long): Int
}
