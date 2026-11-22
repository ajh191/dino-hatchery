package com.dinohatchery.data.local.seed

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.data.local.db.RoomTransactionRunner
import com.dinohatchery.data.repository.RoomEggRepository
import com.dinohatchery.data.repository.RoomIncubatorRepository
import com.dinohatchery.data.repository.RoomItemRepository
import com.dinohatchery.data.repository.RoomOwnedDinosaurRepository
import com.dinohatchery.data.repository.RoomWalletRepository
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId

/**
 * 실제 Room(파일 DB)으로 "앱 재실행해도 초기 데이터가 중복 생성되지 않음" 을 확인한다.
 * DB 를 닫았다가 같은 파일로 다시 여는 것으로 앱 재실행을 흉내 낸다.
 */
@RunWith(AndroidJUnit4::class)
class RoomInitialSeedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = object : Clock {
        override fun nowMillis(): Long = 1_000L
        override fun zoneId(): ZoneId = ZoneId.of("Asia/Seoul")
        override fun elapsedRealtimeMillis(): Long = 0L
    }
    private lateinit var db: DinoDatabase

    private fun open(): DinoDatabase =
        Room.databaseBuilder(context, DinoDatabase::class.java, TEST_DB).build()

    private fun seederFor(database: DinoDatabase) = InitialDataSeeder(
        store = RoomInitialSeedStore(
            walletDao = database.walletDao(),
            ownedDinosaurDao = database.ownedDinosaurDao(),
            itemInventoryDao = database.itemInventoryDao(),
            eggDao = database.eggDao(),
            incubatorDao = database.incubatorDao(),
        ),
        transactionRunner = RoomTransactionRunner(database),
        clock = clock,
    )

    @Before
    fun setUp() {
        context.deleteDatabase(TEST_DB)
        db = open()
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(TEST_DB)
    }

    @Test
    fun seedsNewUserStateOnce_andNotAgainAfterRestart() = runBlocking {
        assertTrue(seederFor(db).seedIfNeeded())
        assertFalse(seederFor(db).seedIfNeeded())

        // 앱 재실행 흉내: DB 를 닫고 같은 파일을 다시 연다.
        repeat(2) {
            db.close()
            db = open()
            assertFalse(seederFor(db).seedIfNeeded())
        }

        assertEquals(1, db.walletDao().count())
        assertEquals(1, db.ownedDinosaurDao().count())
        assertEquals(2, db.eggDao().count())

        assertEquals(Wallet(gold = 1_000, freeDiamond = 50), RoomWalletRepository(db.walletDao()).wallet.first())
        assertEquals(1, RoomOwnedDinosaurRepository(db.ownedDinosaurDao()).ownedDinosaurs.first().single().count)
        assertEquals(
            mapOf(ItemType.AUTO_HAMMER to 0, ItemType.POTION to 1, ItemType.HATCH_HAMMER to 0),
            RoomItemRepository(db.itemInventoryDao()).items.first(),
        )

        val incubator = RoomIncubatorRepository(db.incubatorDao()).incubator.first()
        assertNotNull(incubator.eggId)
        assertEquals(EggGrade.COMMON, incubator.grade)
        assertEquals(100, incubator.totalTaps)
        assertEquals(100, incubator.remainingTaps)

        // 부화대에 올린 알은 인벤토리 목록에서 빠진다.
        val inventory = RoomEggRepository(db.eggDao()).inventoryEggs.first()
        assertEquals(1, inventory.size)
        assertTrue(inventory.none { it.eggId == incubator.eggId })
    }

    @Test
    fun walletNeverGoesNegative() = runBlocking {
        seederFor(db).seedIfNeeded()
        val wallet = RoomWalletRepository(db.walletDao())

        assertFalse(wallet.spend(CurrencyAmount(Currency.GOLD, 1_001)))
        assertTrue(wallet.spend(CurrencyAmount(Currency.GOLD, 1_000)))
        assertFalse(wallet.spend(CurrencyAmount(Currency.GOLD, 1)))
        assertEquals(Wallet(gold = 0, freeDiamond = 50), wallet.wallet.first())
    }

    private companion object {
        const val TEST_DB = "seed-test.db"
    }
}
