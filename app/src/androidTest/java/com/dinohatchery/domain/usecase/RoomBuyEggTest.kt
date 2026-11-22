package com.dinohatchery.domain.usecase

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.data.local.db.RoomTransactionRunner
import com.dinohatchery.data.local.seed.InitialDataSeeder
import com.dinohatchery.data.local.seed.RoomInitialSeedStore
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.RoomEggRepository
import com.dinohatchery.data.repository.RoomWalletRepository
import com.dinohatchery.domain.model.BuyEggResult
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import kotlin.random.Random

/**
 * FN-SHOP-001 완료 기준을 실제 Room(파일 DB, 여러 스레드)으로 확인한다.
 * - 동시에 여러 번 사도 재화가 음수가 되지 않는다(조건부 UPDATE + 트랜잭션).
 * - 알 저장이 실패하면 재화 차감도 함께 되돌린다.
 * - 산 알이 보유 알 목록(부화대 알 제외)에 나타난다.
 */
@RunWith(AndroidJUnit4::class)
class RoomBuyEggTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = object : Clock {
        override fun nowMillis(): Long = 5_000L
        override fun zoneId(): ZoneId = ZoneId.of("Asia/Seoul")
        override fun elapsedRealtimeMillis(): Long = 0L
    }
    private lateinit var db: DinoDatabase
    private lateinit var wallet: RoomWalletRepository
    private lateinit var eggs: RoomEggRepository

    @Before
    fun setUp() = runBlocking {
        context.deleteDatabase(TEST_DB)
        db = Room.databaseBuilder(context, DinoDatabase::class.java, TEST_DB).build()
        wallet = RoomWalletRepository(db.walletDao())
        eggs = RoomEggRepository(db.eggDao())
        // 신규 유저: 골드 1,000 / 다이아 50, 부화대에 일반 알 1개, 인벤토리 일반 알 1개.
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

    private fun buyEgg(eggRepository: EggRepository = eggs) = BuyEggUseCase(
        transactionRunner = RoomTransactionRunner(db),
        walletRepository = wallet,
        eggRepository = eggRepository,
        clock = clock,
        random = Random(0),
    )

    @Test
    fun concurrentPurchases_neverGoNegative() = runBlocking {
        val inventoryBefore = eggs.inventoryEggs.first().size

        // 여러 스레드에서 20번 동시에 산다. 골드 1,000 = 일반 알(500) 2개.
        val results = List(20) {
            async(Dispatchers.Default) { buyEgg()(EggGrade.COMMON, Currency.GOLD) }
        }.awaitAll()

        assertEquals(2, results.count { it is BuyEggResult.Purchased })
        assertEquals(Wallet(gold = 0, freeDiamond = 50), wallet.get())
        val inventory = eggs.inventoryEggs.first()
        assertEquals(inventoryBefore + 2, inventory.size)
        assertEquals(2, inventory.count { it.source == EggSource.SHOP })
    }

    @Test
    fun failedEggInsert_rollsBackTheSpend() = runBlocking {
        val inventoryBefore = eggs.inventoryEggs.first()
        // 알 행을 넣은 "뒤에" 실패한다 → 차감과 알 행이 모두 되돌려져야 한다.
        val failingEggs = object : EggRepository by eggs {
            override suspend fun add(grade: EggGrade, colorVariant: Int, source: EggSource, acquiredAt: Long): Long {
                eggs.add(grade, colorVariant, source, acquiredAt)
                error("알 저장 실패(테스트)")
            }
        }

        val error = runCatching { buyEgg(failingEggs)(EggGrade.RARE, Currency.DIAMOND) }.exceptionOrNull()

        assertTrue(error is IllegalStateException)
        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), wallet.get())
        assertEquals(inventoryBefore, eggs.inventoryEggs.first())
    }

    @Test
    fun purchasedEgg_appearsInInventory_notOnIncubator() = runBlocking {
        val result = buyEgg()(EggGrade.RARE, Currency.DIAMOND) as BuyEggResult.Purchased

        assertEquals(Wallet(gold = 1_000, freeDiamond = 20), wallet.get())
        val inventory = eggs.inventoryEggs.first()
        assertEquals(result.egg, inventory.last())
        assertTrue(db.incubatorDao().get()?.eggId != result.egg.eggId)
    }

    private companion object {
        const val TEST_DB = "buy-egg-test.db"
    }
}
