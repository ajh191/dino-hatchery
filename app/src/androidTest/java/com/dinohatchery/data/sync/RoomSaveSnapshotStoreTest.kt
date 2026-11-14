package com.dinohatchery.data.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.notification.ExpeditionNotificationScheduler
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.asset.DinosaurCatalogLoader
import com.dinohatchery.data.local.db.DinoDatabase
import com.dinohatchery.data.local.db.RoomTransactionRunner
import com.dinohatchery.data.local.seed.InitialDataSeeder
import com.dinohatchery.data.local.seed.RoomInitialSeedStore
import com.dinohatchery.data.repository.AssetDinosaurCatalogRepository
import com.dinohatchery.data.repository.RoomCollectionRewardRepository
import com.dinohatchery.data.repository.RoomEggRepository
import com.dinohatchery.data.repository.RoomExpeditionRepository
import com.dinohatchery.data.repository.RoomItemRepository
import com.dinohatchery.data.repository.RoomOwnedDinosaurRepository
import com.dinohatchery.data.repository.RoomWalletRepository
import com.dinohatchery.domain.model.ClaimCollectionResult
import com.dinohatchery.domain.model.ClaimExpeditionResult
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.StartExpeditionResult
import com.dinohatchery.domain.usecase.ClaimCollectionRewardUseCase
import com.dinohatchery.domain.usecase.ClaimExpeditionRewardUseCase
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.StartExpeditionUseCase
import kotlinx.coroutines.Dispatchers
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
 * 실제 Room(파일 DB)으로 확인한다.
 * - FN-SHOP-003: 출발 → 기기 시간을 앞으로 돌림 → 보상 받기가 지갑·알·탐험 테이블에 정확히 한 번 들어간다.
 * - FN-DOCK-004: 컬렉션 보상 수령이 조건부 UPDATE 로 한 번만 된다.
 * - FN-SYS-004(기기 쪽): 이 진행 데이터 전부가 SaveSnapshot 으로 나가고, 다른 DB 에 그대로 들어간다(알·탐험 id 포함).
 */
@RunWith(AndroidJUnit4::class)
class RoomSaveSnapshotStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val hour = GameConfig.Expedition.HOUR_MILLIS

    private class MovableClock(var now: Long) : Clock {
        override fun nowMillis(): Long = now
        override fun zoneId(): ZoneId = ZoneId.of("Asia/Seoul")
        override fun elapsedRealtimeMillis(): Long = 0L
    }

    /** nextInt(until) 이 늘 [roll] % until 인 Random: 99 = 확률 보상 꽝. */
    private class FixedRoll(private val roll: Int) : Random() {
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextInt(until: Int): Int = roll % until
    }

    private object NoopScheduler : ExpeditionNotificationScheduler {
        override fun schedule(expeditionId: Long, delayMillis: Long) = Unit
        override fun cancel(expeditionId: Long) = Unit
    }

    private val clock = MovableClock(1_700_000_000_000L)
    private lateinit var db: DinoDatabase
    private lateinit var restoreDb: DinoDatabase

    @Before
    fun setUp() = runBlocking {
        context.deleteDatabase(TEST_DB)
        context.deleteDatabase(RESTORE_DB)
        db = Room.databaseBuilder(context, DinoDatabase::class.java, TEST_DB).build()
        restoreDb = Room.databaseBuilder(context, DinoDatabase::class.java, RESTORE_DB).build()
        InitialDataSeeder(
            store = RoomInitialSeedStore(db.walletDao(), db.ownedDinosaurDao(), db.itemInventoryDao(), db.eggDao(), db.incubatorDao()),
            transactionRunner = RoomTransactionRunner(db),
            clock = clock,
        ).seedIfNeeded()
        Unit
    }

    @After
    fun tearDown() {
        db.close()
        restoreDb.close()
        context.deleteDatabase(TEST_DB)
        context.deleteDatabase(RESTORE_DB)
    }

    private val catalog by lazy { AssetDinosaurCatalogRepository(DinosaurCatalogLoader(context, Dispatchers.IO)) }

    private fun grant(random: Random) = GrantRewardUseCase(
        RoomWalletRepository(db.walletDao()),
        RoomEggRepository(db.eggDao()),
        RoomItemRepository(db.itemInventoryDao()),
        clock,
        random,
    )

    @Test
    fun 탐험을_보내고_시간을_앞으로_돌려_보상을_한_번만_받는다() = runBlocking {
        db.ownedDinosaurDao().addOne("eoraptor", clock.now)
        val expeditions = RoomExpeditionRepository(db.expeditionDao())
        val start = StartExpeditionUseCase(
            RoomTransactionRunner(db), catalog, RoomOwnedDinosaurRepository(db.ownedDinosaurDao()), expeditions, NoopScheduler, clock,
        )
        val claim = ClaimExpeditionRewardUseCase(RoomTransactionRunner(db), expeditions, grant(FixedRoll(99)), NoopScheduler, clock, FixedRoll(99))

        val started = start("volcano", listOf("eoraptor"), 8) as StartExpeditionResult.Started
        val id = started.expedition.expeditionId
        assertTrue(claim(id) is ClaimExpeditionResult.NotFinished)

        clock.now += 8 * hour // 기기 시간을 앞으로 돌린다
        val claimed = claim(id) as ClaimExpeditionResult.Claimed

        assertEquals(listOf(Reward.Gold(2_000), Reward.Egg(EggGrade.COMMON)), claimed.rewards)
        assertEquals(GameConfig.NewUser.GOLD + 2_000, db.walletDao().get()!!.gold)
        assertEquals(ClaimExpeditionResult.AlreadyClaimed, claim(id))
        assertEquals(GameConfig.NewUser.GOLD + 2_000, db.walletDao().get()!!.gold)
        assertTrue(db.expeditionDao().getActive().isEmpty())
    }

    @Test
    fun 컬렉션_보상은_한_번만_받는다() = runBlocking {
        db.ownedDinosaurDao().addOne("koreanosaurus", clock.now)
        db.ownedDinosaurDao().addOne("koreaceratops", clock.now)
        val claim = ClaimCollectionRewardUseCase(
            RoomTransactionRunner(db),
            catalog,
            RoomOwnedDinosaurRepository(db.ownedDinosaurDao()),
            RoomCollectionRewardRepository(db.collectionRewardDao()),
            grant(FixedRoll(0)),
            clock,
        )

        assertEquals(ClaimCollectionResult.Claimed(Reward.Diamond(30)), claim("korean_dinosaurs"))
        assertEquals(ClaimCollectionResult.AlreadyClaimed, claim("korean_dinosaurs"))
        assertEquals(GameConfig.NewUser.DIAMOND + 30, db.walletDao().get()!!.diamond)
    }

    @Test
    fun 진행_데이터_전부가_스냅샷으로_나가고_다른_DB_에_그대로_들어간다() = runBlocking {
        db.ownedDinosaurDao().addOne("koreanosaurus", clock.now)
        db.collectionRewardDao().claim("korean_dinosaurs", clock.now)
        val expeditionId = RoomExpeditionRepository(db.expeditionDao())
            .start("ancient_forest", listOf("koreanosaurus"), clock.now, 4)
        db.eggDao().insert(
            com.dinohatchery.data.local.db.entity.EggEntity(
                grade = EggGrade.RARE, colorVariant = 1, source = EggSource.EXPEDITION, acquiredAt = clock.now,
            ),
        )
        db.miniGameRecordDao().submit(com.dinohatchery.domain.model.MiniGameType.RUNNER, 640)

        val exported = RoomSaveSnapshotStore(db.saveSnapshotDao(), clock).export()

        assertEquals(clock.now, exported.updatedAt)
        assertEquals(listOf(CollectionRewardSnapshot("korean_dinosaurs", true, clock.now)), exported.collectionRewards)
        assertEquals(expeditionId, exported.expeditions.single().expeditionId)
        assertEquals(3, exported.eggs.size) // 시드 2개 + 희귀 알
        // 부화대가 가리키는 알(시드: 인벤토리 알 다음에 넣은 부화대 알)도 사본 안에 있다.
        assertTrue(exported.eggs.any { it.eggId == exported.incubator.eggId })

        // JSON 을 거쳐 빈 DB 에 넣으면 같은 사본이 다시 나온다.
        val restoredStore = RoomSaveSnapshotStore(restoreDb.saveSnapshotDao(), clock)
        restoredStore.import(SaveSnapshot.fromJson(exported.toJson()))
        assertEquals(exported, restoredStore.export())

        // 복원한 DB 에서도 진행 중인 탐험이 이어지고, 공룡은 탐험 중이다.
        assertEquals(listOf("koreanosaurus"), restoreDb.expeditionDao().getActive().single().dinoIds)
        // 다시 넣어도(덮어쓰기) 두 벌이 되지 않는다.
        restoredStore.import(exported)
        assertEquals(exported, restoredStore.export())
    }

    private companion object {
        const val TEST_DB = "snapshot-test.db"
        const val RESTORE_DB = "snapshot-restore-test.db"
    }
}
