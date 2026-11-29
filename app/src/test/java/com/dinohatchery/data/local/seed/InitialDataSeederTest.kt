package com.dinohatchery.data.local.seed

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Wallet
import com.dinohatchery.testutil.FakeClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * 초기 데이터 시드가 정확히 한 번만 들어가는지 검증한다.
 * Room 대신 "트랜잭션 롤백"까지 흉내 내는 메모리 DB 를 쓴다. (실제 Room 검증: androidTest 의 RoomInitialSeedTest)
 */
class InitialDataSeederTest {

    /** 디스크에 남는 상태라고 생각하면 된다. 앱을 "재시작"해도 같은 인스턴스를 쓴다. */
    private class FakeDatabase {
        var wallet: Wallet? = null
        val ownedSpecies = mutableListOf<String>()
        val eggs = mutableListOf<EggGrade>()
        var incubatorEgg: EggGrade? = null
        var incubatorTotalTaps: Int = 0
        val items = mutableMapOf<ItemType, Int>()
        var seededAt: Long? = null

        /** 커밋된 write 횟수(롤백된 것 제외). */
        var committedWrites = 0

        data class Snapshot(
            val wallet: Wallet?, val owned: List<String>, val eggs: List<EggGrade>, val incubatorEgg: EggGrade?,
            val incubatorTotalTaps: Int, val items: Map<ItemType, Int>, val seededAt: Long?, val committedWrites: Int,
        )

        fun snapshot() = Snapshot(
            wallet, ownedSpecies.toList(), eggs.toList(), incubatorEgg, incubatorTotalTaps, items.toMap(), seededAt,
            committedWrites,
        )

        fun restore(s: Snapshot) {
            wallet = s.wallet
            ownedSpecies.apply { clear(); addAll(s.owned) }
            eggs.apply { clear(); addAll(s.eggs) }
            incubatorEgg = s.incubatorEgg
            incubatorTotalTaps = s.incubatorTotalTaps
            items.apply { clear(); putAll(s.items) }
            seededAt = s.seededAt
            committedWrites = s.committedWrites
        }
    }

    /** RoomInitialSeedStore 와 같은 규칙: 지갑이 있으면 시드 완료. */
    private class FakeSeedStore(private val db: FakeDatabase) : InitialSeedStore {
        /** true 면 절반쯤 쓰다가 예외를 던진다(저장 공간 부족 등 흉내). */
        var failMidWrite = false

        override suspend fun isSeeded(): Boolean = db.wallet != null

        override suspend fun write(seed: NewUserSeed) {
            db.committedWrites++
            db.ownedSpecies += seed.starterSpeciesIds
            db.eggs += seed.inventoryEggs.map { it.grade }
            yield() // 동시 호출이 끼어들 틈을 만든다.
            if (failMidWrite) throw IOException("디스크가 가득 찼어요")
            seed.incubatorEgg?.let {
                db.eggs += it.grade
                db.incubatorEgg = it.grade
                db.incubatorTotalTaps = GameConfig.Egg.requiredTaps(it.grade)
            }
            db.items.putAll(seed.items)
            db.seededAt = seed.createdAt
            db.wallet = seed.wallet
        }
    }

    /** SQLite 처럼 쓰기 트랜잭션을 한 번에 하나만 돌리고, 예외가 나면 롤백한다. */
    private class FakeTransactionRunner(private val db: FakeDatabase) : TransactionRunner {
        private val writeLock = Mutex()
        var transactionCount = 0

        override suspend fun <R> invoke(block: suspend () -> R): R = writeLock.withLock {
            transactionCount++
            val before = db.snapshot()
            try {
                block()
            } catch (e: Throwable) {
                db.restore(before)
                throw e
            }
        }
    }

    private val db = FakeDatabase()
    private val store = FakeSeedStore(db)
    private val tx = FakeTransactionRunner(db)
    private val clock = FakeClock(now = 1_000L)

    private fun newSeeder() = InitialDataSeeder(store, tx, clock)

    @Test
    fun `최초 실행이면 명세 6절 신규 유저 초기 상태를 넣는다`() = runTest {
        val seeded = newSeeder().seedIfNeeded()

        assertTrue(seeded)
        assertEquals(Wallet(gold = 1_000, diamond = 50), db.wallet)
        assertEquals(listOf("velociraptor"), db.ownedSpecies)
        assertEquals(EggGrade.COMMON, db.incubatorEgg)
        assertEquals(GameConfig.Egg.REQUIRED_TAPS_COMMON, db.incubatorTotalTaps)
        // 부화대 알 1 + 인벤토리 알 1
        assertEquals(listOf(EggGrade.COMMON, EggGrade.COMMON), db.eggs)
        assertEquals(ItemType.entries.associateWith { if (it == ItemType.POTION) 1 else 0 }, db.items) // 간식 3종(16절)도 0개로 시작
        assertEquals(1_000L, db.seededAt)
    }

    @Test
    fun `같은 실행에서 두 번 불러도 한 번만 시드한다`() = runTest {
        val seeder = newSeeder()

        assertTrue(seeder.seedIfNeeded())
        assertFalse(seeder.seedIfNeeded())

        assertEquals(1, db.committedWrites)
        assertEquals(1, db.ownedSpecies.size)
        assertEquals(2, db.eggs.size)
    }

    @Test
    fun `앱을 다시 실행해도 초기 데이터가 중복 생성되지 않는다`() = runTest {
        assertTrue(newSeeder().seedIfNeeded())
        val afterFirstLaunch = db.snapshot()

        // 재실행 = 새 프로세스의 새 시더 인스턴스, 디스크(db)는 그대로. 시간도 흘렀다.
        repeat(3) {
            clock.now += 86_400_000L
            assertFalse(newSeeder().seedIfNeeded())
        }

        assertEquals(afterFirstLaunch, db.snapshot())
        assertEquals(1_000L, db.seededAt) // 시드 시각도 처음 그대로
    }

    @Test
    fun `동시에 여러 번 불려도 정확히 한 번만 시드한다`() = runTest {
        val seeder = newSeeder()

        val results = List(20) { async(Dispatchers.Default) { seeder.seedIfNeeded() } }.awaitAll()

        assertEquals(1, results.count { it })
        assertEquals(1, db.committedWrites)
        assertEquals(1, db.ownedSpecies.size)
        assertEquals(2, db.eggs.size)
    }

    @Test
    fun `서로 다른 시더 인스턴스가 동시에 불려도 한 번만 시드한다`() = runTest {
        // 예: 앱 프로세스와 WorkManager 프로세스. 시더 Mutex 는 공유되지 않고 DB 트랜잭션만 공유된다.
        val results = List(10) { async(Dispatchers.Default) { newSeeder().seedIfNeeded() } }.awaitAll()

        assertEquals(1, results.count { it })
        assertEquals(1, db.committedWrites)
    }

    @Test
    fun `시드 도중 실패하면 반쪽 데이터 없이 롤백되고 다음 실행에서 다시 시드한다`() = runTest {
        store.failMidWrite = true
        val error = runCatching { newSeeder().seedIfNeeded() }.exceptionOrNull()
        assertTrue("IOException 이어야 해요: $error", error is IOException)

        assertNull(db.wallet)
        assertTrue(db.ownedSpecies.isEmpty())
        assertTrue(db.eggs.isEmpty())
        assertEquals(0, db.committedWrites)

        store.failMidWrite = false
        assertTrue(newSeeder().seedIfNeeded())
        assertEquals(1, db.ownedSpecies.size)
        assertEquals(2, db.eggs.size)
        assertFalse(newSeeder().seedIfNeeded())
    }

    @Test
    fun `시드 확인과 쓰기는 하나의 트랜잭션 안에서 일어난다`() = runTest {
        newSeeder().seedIfNeeded()
        newSeeder().seedIfNeeded()

        assertEquals(2, tx.transactionCount)
        assertEquals(1, db.committedWrites)
    }
}
