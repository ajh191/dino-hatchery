package com.dinohatchery.domain.usecase

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.data.local.db.RoomTransactionRunner
import com.dinohatchery.data.local.seed.InitialDataSeeder
import com.dinohatchery.data.local.seed.RoomInitialSeedStore
import com.dinohatchery.data.repository.RoomEggRepository
import com.dinohatchery.data.repository.RoomItemRepository
import com.dinohatchery.data.repository.RoomMiniGameRecordRepository
import com.dinohatchery.data.repository.RoomWalletRepository
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.MiniGameType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import kotlin.random.Random

/**
 * FN-GAME-002 완료 기준을 실제 Room(파일 DB)으로 확인한다.
 * - 성공: 골드 200 + (당첨 시) 부화 망치 1개, 실패: 골드 30 이 지갑·아이템 테이블에 정확히 들어간다.
 * - 최고 기록은 "가장 빨리 부순 시간" 이라 작은 값이 이긴다(MiniGameRecordDao.updateIfLower). 러너 기록은 여전히 큰 값이 이긴다.
 */
@RunWith(AndroidJUnit4::class)
class RoomSettleMeteorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = object : Clock {
        override fun nowMillis(): Long = 5_000L
        override fun zoneId(): ZoneId = ZoneId.of("Asia/Seoul")
        override fun elapsedRealtimeMillis(): Long = 0L
    }
    private lateinit var db: DinoDatabase

    @Before
    fun setUp() = runBlocking {
        context.deleteDatabase(TEST_DB)
        db = Room.databaseBuilder(context, DinoDatabase::class.java, TEST_DB).build()
        InitialDataSeeder(
            store = RoomInitialSeedStore(
                walletDao = db.walletDao(),
                ownedDinosaurDao = db.ownedDinosaurDao(),
                itemInventoryDao = db.itemInventoryDao(),
                eggDao = db.eggDao(),
                incubatorDao = db.incubatorDao(),
            ),
            transactionRunner = RoomTransactionRunner(db),
            clock = clock,
        ).seedIfNeeded()
        Unit
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(TEST_DB)
    }

    /** nextInt(until) 이 늘 [roll] 인 Random: 0~29 = 보너스 당첨, 30~99 = 꽝. */
    private class FixedRoll(private val roll: Int) : Random() {
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextInt(until: Int): Int = roll % until
    }

    private fun settle(roll: Int) = SettleMeteorGameUseCase(
        transactionRunner = RoomTransactionRunner(db),
        grantReward = GrantRewardUseCase(
            walletRepository = RoomWalletRepository(db.walletDao()),
            eggRepository = RoomEggRepository(db.eggDao()),
            itemRepository = RoomItemRepository(db.itemInventoryDao()),
            clock = clock,
            random = Random(0),
        ),
        miniGameRecordRepository = RoomMiniGameRecordRepository(db.miniGameRecordDao()),
        random = FixedRoll(roll),
        gameEventBus = com.dinohatchery.domain.mission.GameEventBus(),
    )

    private fun broken(clearMillis: Long) =
        MeteorRunResult(broken = true, durability = 120, remainingDurability = 0, playedMillis = clearMillis)

    private val timeUp = MeteorRunResult(broken = false, durability = 120, remainingDurability = 40, playedMillis = 15_000)

    private fun gold() = runBlocking { db.walletDao().get()!!.gold }
    private fun hammers() = runBlocking { db.itemInventoryDao().get(ItemType.HATCH_HAMMER)?.count ?: 0 }
    private fun best(type: MiniGameType) = runBlocking { db.miniGameRecordDao().getBestScore(type) }

    @Test
    fun 성공하고_보너스에_당첨되면_골드_200과_부화_망치_1개가_저장된다() = runBlocking {
        settle(roll = 0)(broken(12_345))

        assertEquals(GameConfig.NewUser.GOLD + 200, gold())
        assertEquals(1, hammers())
        assertEquals(12_345L, best(MiniGameType.METEOR))
    }

    @Test
    fun 성공했지만_보너스가_꽝이면_골드_200만_저장된다() = runBlocking {
        settle(roll = 30)(broken(12_345))

        assertEquals(GameConfig.NewUser.GOLD + 200, gold())
        assertEquals(0, hammers())
    }

    @Test
    fun 실패하면_골드_30만_저장되고_기록은_남지_않는다() = runBlocking {
        val settlement = settle(roll = 0)(timeUp)

        assertEquals(GameConfig.NewUser.GOLD + 30, gold())
        assertEquals(0, hammers())
        assertNull(settlement.bestClearMillis)
        assertNull(best(MiniGameType.METEOR))
    }

    @Test
    fun 운석_기록은_더_빠른_시간이_이기고_러너_기록은_더_먼_거리가_이긴다() = runBlocking {
        val use = settle(roll = 99)
        assertTrue(use(broken(13_000)).isNewBest)
        assertTrue(use(broken(12_000)).isNewBest)
        assertFalse(use(broken(12_500)).isNewBest)
        assertEquals(12_000L, best(MiniGameType.METEOR))

        val records = RoomMiniGameRecordRepository(db.miniGameRecordDao())
        assertTrue(records.submit(MiniGameType.RUNNER, 300))
        assertFalse(records.submit(MiniGameType.RUNNER, 200))
        assertEquals(300L, best(MiniGameType.RUNNER))
        assertEquals(12_000L, best(MiniGameType.METEOR))
    }

    private companion object {
        const val TEST_DB = "settle-meteor-test.db"
    }
}
