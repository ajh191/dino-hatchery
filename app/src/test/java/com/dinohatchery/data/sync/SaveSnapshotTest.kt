package com.dinohatchery.data.sync

import com.dinohatchery.data.local.db.dao.SaveSnapshotRows
import com.dinohatchery.data.local.db.entity.CollectionRewardEntity
import com.dinohatchery.data.local.db.entity.DailyBonusEntity
import com.dinohatchery.data.local.db.entity.DailyMissionEntity
import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import com.dinohatchery.data.local.db.entity.ItemInventoryEntity
import com.dinohatchery.data.local.db.entity.MilestoneEntity
import com.dinohatchery.data.local.db.entity.MiniGameRecordEntity
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import com.dinohatchery.data.local.db.entity.QuizDayEntity
import com.dinohatchery.data.local.db.entity.WalletEntity
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.MissionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SYS-004 기기 쪽: Room 행 → SaveSnapshot → JSON → SaveSnapshot → Room 행이 그대로 돌아온다(컬렉션 보상·탐험 포함). */
class SaveSnapshotTest {

    private val rows = SaveSnapshotRows(
        wallet = WalletEntity(gold = 12_345, freeDiamond = 67),
        items = listOf(
            ItemInventoryEntity(ItemType.AUTO_HAMMER, 1),
            ItemInventoryEntity(ItemType.POTION, 2),
            ItemInventoryEntity(ItemType.HATCH_HAMMER, 3),
        ),
        eggs = listOf(
            EggEntity(eggId = 7, grade = EggGrade.RARE, colorVariant = 2, source = EggSource.EXPEDITION, acquiredAt = 100),
            EggEntity(eggId = 9, grade = EggGrade.COMMON, colorVariant = 0, source = EggSource.REWARD, acquiredAt = 200),
        ),
        incubator = IncubatorEntity(
            eggId = 7,
            grade = EggGrade.RARE,
            totalTaps = 500,
            remainingTaps = 321,
            autoHammerStartAt = 1_000,
            autoHammerEndAt = 61_000,
            lastSettledAt = 30_000,
        ),
        dinosaurs = listOf(
            OwnedDinosaurEntity("velociraptor", count = 2, firstObtainedAt = 10),
            OwnedDinosaurEntity("koreanosaurus", count = 1, firstObtainedAt = 20),
        ),
        collectionRewards = listOf(
            CollectionRewardEntity("korean_dinosaurs", claimed = true, claimedAt = 5_000),
        ),
        expeditions = listOf(
            ExpeditionEntity(3, "volcano", listOf("velociraptor", "koreanosaurus"), startAt = 4_000, durationHours = 8, claimed = false),
            ExpeditionEntity(1, "coastal_cliff", listOf("velociraptor"), startAt = 1_000, durationHours = 1, claimed = true),
        ),
        miniGameRecords = listOf(
            MiniGameRecordEntity(MiniGameType.RUNNER, 812),
            MiniGameRecordEntity(MiniGameType.METEOR, 11_900),
        ),
        quizDays = listOf(
            QuizDayEntity("2026-11-22", 0, answered = true, correct = true),
            QuizDayEntity("2026-11-22", 2, answered = true, correct = false),
        ),
        dailyMissions = listOf(
            DailyMissionEntity("2026-11-22", 0, MissionType.TAP_EGG, target = 200, progress = 200, claimed = true),
            DailyMissionEntity("2026-11-22", 1, MissionType.RUN_DISTANCE, target = 300, progress = 120, claimed = false),
            DailyMissionEntity("2026-11-22", 2, MissionType.DEX_DETAIL, target = 3, progress = 3, claimed = false),
        ),
        dailyBonuses = listOf(DailyBonusEntity("2026-11-21", claimed = true)),
        milestones = listOf(MilestoneEntity("run_500", achievedAt = 9_000, claimed = true)),
    )

    @Test
    fun `모든 진행 데이터가 JSON 을 거쳐 그대로 돌아온다`() {
        val snapshot = rows.toSnapshot(updatedAt = 99_000)
        val restored = SaveSnapshot.fromJson(snapshot.toJson())

        assertEquals(snapshot, restored)
        assertEquals(rows, restored.toRows())
        assertEquals(SaveSnapshot.CURRENT_SCHEMA_VERSION, restored.schemaVersion)
        assertEquals(99_000L, restored.updatedAt)
    }

    @Test
    fun `컬렉션 보상과 진행 중인 탐험도 담긴다`() {
        val snapshot = rows.toSnapshot(updatedAt = 0)

        assertEquals(listOf(CollectionRewardSnapshot("korean_dinosaurs", claimed = true, claimedAt = 5_000)), snapshot.collectionRewards)
        val volcano = snapshot.expeditions.single { it.destinationId == "volcano" }
        assertEquals(ExpeditionSnapshot(3, "volcano", listOf("velociraptor", "koreanosaurus"), 4_000, 8, claimed = false), volcano)
        val json = snapshot.toJson()
        assertTrue(json.contains("\"collectionRewards\""))
        assertTrue(json.contains("\"expeditions\""))
    }

    @Test
    fun `시드 전이라 지갑·부화대가 없으면 0 과 빈 부화대로 담고 복원하면 행이 생긴다`() {
        val empty = SaveSnapshotRows(null, emptyList(), emptyList(), null, emptyList(), emptyList(), emptyList(), emptyList())

        val snapshot = empty.toSnapshot(updatedAt = 1)

        assertEquals(WalletSnapshot(0, 0), snapshot.wallet)
        assertEquals(IncubatorSnapshot.EMPTY, snapshot.incubator)
        val back = snapshot.toRows()
        assertEquals(WalletEntity(gold = 0, freeDiamond = 0), back.wallet)
        assertEquals(null, back.incubator?.eggId)
    }

    @Test
    fun `모르는 키는 무시하고 더 새 형식은 읽지 않는다`() {
        val json = rows.toSnapshot(updatedAt = 1).toJson()
        val withExtra = json.replaceFirst("{", "{\"futureField\":123,")
        assertEquals(rows, SaveSnapshot.fromJson(withExtra).toRows())

        val current = SaveSnapshot.CURRENT_SCHEMA_VERSION
        val newer = json.replace("\"schemaVersion\":$current", "\"schemaVersion\":${current + 1}")
        assertThrows(IllegalArgumentException::class.java) { SaveSnapshot.fromJson(newer) }
    }

    @Test
    fun `13절 다이아 수급 기록(퀴즈·미션·보너스·기록 달성)도 담긴다`() {
        val restored = SaveSnapshot.fromJson(rows.toSnapshot(updatedAt = 1).toJson())
        assertEquals(2, restored.quizDays.size)
        assertEquals(3, restored.dailyMissions.size)
        assertEquals(listOf("2026-11-21"), restored.dailyBonuses.map { it.dateKey })
        assertEquals(listOf("run_500"), restored.milestones.map { it.milestoneId })
        assertEquals(rows, restored.toRows())
    }

    @Test
    fun `이전 형식(버전 1) 기록은 13절 기록 없이 읽는다`() {
        val v1 = rows.copy(quizDays = emptyList(), dailyMissions = emptyList(), dailyBonuses = emptyList(), milestones = emptyList())
            .toSnapshot(updatedAt = 1)
            .toJson()
            .replace("\"schemaVersion\":${SaveSnapshot.CURRENT_SCHEMA_VERSION}", "\"schemaVersion\":1")
            .replace(Regex(""","\"(quizDays|dailyMissions|dailyBonuses|milestones)\":\[\]"""), "")
        val restored = SaveSnapshot.fromJson(v1)
        assertEquals(1, restored.schemaVersion)
        assertTrue(restored.quizDays.isEmpty() && restored.dailyMissions.isEmpty() && restored.milestones.isEmpty())
    }

    @Test
    fun `버전 2 의 지갑 다이아는 무료 다이아로 읽어 합계가 그대로다`() {
        val v2 = rows.toSnapshot(updatedAt = 1).toJson()
            .replace("\"schemaVersion\":${SaveSnapshot.CURRENT_SCHEMA_VERSION}", "\"schemaVersion\":2")
            .replace("\"freeDiamond\":67,\"paidDiamond\":0", "\"diamond\":67")
        assertTrue("옛 형식 글자를 만들었다", "\"diamond\":67" in v2)
        val wallet = SaveSnapshot.fromJson(v2).wallet
        assertEquals(WalletSnapshot(gold = 12_345, freeDiamond = 67, paidDiamond = 0), wallet)
        assertEquals(67L, wallet.freeDiamond + wallet.paidDiamond)
    }

    @Test
    fun `유료 다이아와 구매 기록도 담긴다`() {
        val paid = rows.copy(
            wallet = WalletEntity(gold = 10, freeDiamond = 5, paidDiamond = 330),
            purchases = listOf(
                com.dinohatchery.data.local.db.entity.PurchaseEntity(
                    "token-1", "dia_medium", 330, purchasedAt = 7_000, state = com.dinohatchery.domain.model.PurchaseRecordState.CONSUMED,
                ),
            ),
        )
        assertEquals(paid, SaveSnapshot.fromJson(paid.toSnapshot(updatedAt = 1).toJson()).toRows())
    }
}
