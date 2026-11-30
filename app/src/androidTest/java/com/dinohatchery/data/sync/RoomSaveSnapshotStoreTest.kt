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
import com.dinohatchery.data.repository.RoomIncubatorRepository
import com.dinohatchery.data.repository.RoomItemRepository
import com.dinohatchery.data.repository.RoomOwnedDinosaurRepository
import com.dinohatchery.data.repository.RoomProfileRepository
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
import com.dinohatchery.domain.usecase.SaveHatchProgressUseCase
import com.dinohatchery.domain.usecase.StartExpeditionUseCase
import kotlinx.coroutines.Dispatchers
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
 * 실제 Room(파일 DB)으로 확인한다.
 * - FN-SHOP-003: 출발 → 기기 시간을 앞으로 돌림 → 보상 받기가 지갑·알·탐험 테이블에 정확히 한 번 들어간다.
 * - FN-DOCK-004: 컬렉션 보상 수령이 조건부 UPDATE 로 한 번만 된다.
 * - FN-SYS-004(기기 쪽): 이 진행 데이터 전부가 SaveSnapshot 으로 나가고, 다른 DB 에 그대로 들어간다(알·탐험 id 는 새로 매김, D-168).
 * - FN-SYS-003 로그아웃: 진행 데이터를 지우고 신규 유저 상태로 되돌린다.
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
            com.dinohatchery.domain.mission.GameEventBus(),
        )
        val claim = ClaimExpeditionRewardUseCase(
            RoomTransactionRunner(db), expeditions, grant(FixedRoll(99)), NoopScheduler, clock, FixedRoll(99),
            com.dinohatchery.domain.mission.GameEventBus(),
        )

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

        val exported = newStore(db).export()

        assertEquals(clock.now, exported.updatedAt)
        assertEquals(listOf(CollectionRewardSnapshot("korean_dinosaurs", true, clock.now)), exported.collectionRewards)
        assertEquals(expeditionId, exported.expeditions.single().expeditionId)
        assertEquals(3, exported.eggs.size) // 시드 2개 + 희귀 알
        // 부화대가 가리키는 알(시드: 인벤토리 알 다음에 넣은 부화대 알)도 사본 안에 있다.
        assertTrue(exported.eggs.any { it.eggId == exported.incubator.eggId })

        // JSON 을 거쳐 빈 DB 에 넣으면 같은 사본이 다시 나온다(빈 DB 라 id 도 1부터 같은 순서로 매겨진다).
        val restoredStore = newStore(restoreDb)
        restoredStore.import(SaveSnapshot.fromJson(exported.toJson()))
        assertEquals(exported, restoredStore.export())

        // 복원한 DB 에서도 진행 중인 탐험이 이어지고, 공룡은 탐험 중이다.
        assertEquals(listOf("koreanosaurus"), restoreDb.expeditionDao().getActive().single().dinoIds)
        // 다시 넣어도(덮어쓰기) 두 벌이 되지 않는다. 알·탐험 id 는 새로 매기고 부화대는 같은 알을 가리킨다(D-168).
        restoredStore.import(exported)
        val again = restoredStore.export()
        assertEquals(exported.withoutIds(), again.withoutIds())
        assertTrue(again.eggs.none { egg -> exported.eggs.any { it.eggId == egg.eggId } })
        assertTrue(again.expeditions.none { it.expeditionId == expeditionId })
        assertEquals(exported.incubatorEgg().copy(eggId = 0), again.incubatorEgg().copy(eggId = 0))
    }

    @Test
    fun 기록을_넣은_뒤에는_옛_알_id_로_늦게_도착한_탭_저장이_무시된다() = runBlocking {
        val store = newStore(db)
        val before = store.export()
        val oldEggId = checkNotNull(before.incubator.eggId)
        // 다른 기기의 클라우드 기록: 시드가 같아 알 id(1, 2)가 이 기기와 같고, 튜토리얼 알을 30번 두드렸다.
        val cloud = before.copy(incubator = before.incubator.copy(remainingTaps = before.incubator.totalTaps - 30))

        store.import(cloud)
        // 부화장 화면이 메모리에 들고 있던 옛 진행(10탭 남음)이 기록을 바꾼 뒤에 저장되려 한다.
        val saved = SaveHatchProgressUseCase(RoomTransactionRunner(db), RoomIncubatorRepository(db.incubatorDao()))(oldEggId, 10)

        assertEquals(false, saved)
        assertEquals(cloud.incubator.remainingTaps, store.export().incubator.remainingTaps)
    }

    @Test
    fun 고른_프로필_공룡이_다른_DB_에서도_유지되고_보유하지_않으면_기본값으로_저장된다() = runBlocking {
        db.ownedDinosaurDao().addOne("koreanosaurus", clock.now)
        RoomProfileRepository(db.profileDao()).save("koreanosaurus")

        val exported = newStore(db).export()
        assertEquals("koreanosaurus", exported.profileSpeciesId)
        val restored = newStore(restoreDb)
        restored.import(SaveSnapshot.fromJson(exported.toJson()))
        assertEquals("koreanosaurus", restoreDb.profileDao().observeSpeciesId().first())

        // 사본에 그 공룡이 없으면(병합·복원) 저장된 값 자체가 벨로키랍토르로 바뀐다 → 나중에 부화시켜도 저절로 바뀌지 않는다.
        restored.import(exported.copy(dinosaurs = exported.dinosaurs.filterNot { it.speciesId == "koreanosaurus" }))
        assertEquals(GameConfig.Profile.DEFAULT_SPECIES_ID, restoreDb.profileDao().observeSpeciesId().first())

        // 로그아웃하면 고른 것도 지워진다.
        newStore(db).resetToNewUser()
        assertEquals(null, db.profileDao().observeSpeciesId().first())
    }

    @Test
    fun 로그아웃_초기화는_진행_데이터를_지우고_신규_유저_상태로_되돌린다() = runBlocking {
        db.ownedDinosaurDao().addOne("koreanosaurus", clock.now)
        db.collectionRewardDao().claim("korean_dinosaurs", clock.now)
        RoomExpeditionRepository(db.expeditionDao()).start("volcano", listOf("koreanosaurus"), clock.now, 1)
        db.miniGameRecordDao().submit(com.dinohatchery.domain.model.MiniGameType.RUNNER, 640)
        val store = newStore(db)
        val oldEggIds = store.export().eggs.map { it.eggId }.toSet()

        store.resetToNewUser()

        val after = store.export()
        assertEquals(listOf(GameConfig.NewUser.STARTER_SPECIES_ID), after.dinosaurs.map { it.speciesId })
        assertEquals(WalletSnapshot(GameConfig.NewUser.GOLD, GameConfig.NewUser.DIAMOND), after.wallet)
        assertTrue(after.collectionRewards.isEmpty())
        assertTrue(after.expeditions.isEmpty())
        assertTrue(after.miniGameRecords.isEmpty())
        assertEquals(2, after.eggs.size)
        assertTrue(after.eggs.none { it.eggId in oldEggIds })
        assertTrue(after.eggs.any { it.eggId == after.incubator.eggId })
        assertTrue(!SaveMergeRules.hasProgress(after))
    }

    private fun newStore(database: DinoDatabase) = RoomSaveSnapshotStore(
        dao = database.saveSnapshotDao(),
        seedStore = RoomInitialSeedStore(
            database.walletDao(),
            database.ownedDinosaurDao(),
            database.itemInventoryDao(),
            database.eggDao(),
            database.incubatorDao(),
        ),
        transactionRunner = RoomTransactionRunner(database),
        clock = clock,
    )

    /** id 를 뺀 내용(새로 매긴 id 와 비교할 때). */
    private fun SaveSnapshot.withoutIds() = copy(
        eggs = eggs.map { it.copy(eggId = 0) },
        incubator = incubator.copy(eggId = null),
        expeditions = expeditions.map { it.copy(expeditionId = 0) },
    )

    private fun SaveSnapshot.incubatorEgg() = eggs.single { it.eggId == incubator.eggId }

    private companion object {
        const val TEST_DB = "snapshot-test.db"
        const val RESTORE_DB = "snapshot-restore-test.db"
    }
}
