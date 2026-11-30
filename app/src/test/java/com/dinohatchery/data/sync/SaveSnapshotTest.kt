package com.dinohatchery.data.sync

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.local.db.dao.SaveSnapshotRows
import com.dinohatchery.data.local.db.entity.AffectionEntity
import com.dinohatchery.data.local.db.entity.CollectionRewardEntity
import com.dinohatchery.data.local.db.entity.DailyPetEntity
import com.dinohatchery.data.local.db.entity.DailyBonusEntity
import com.dinohatchery.data.local.db.entity.DailyMissionEntity
import com.dinohatchery.data.local.db.entity.EggEntity
import com.dinohatchery.data.local.db.entity.ExpeditionEntity
import com.dinohatchery.data.local.db.entity.IncubatorEntity
import com.dinohatchery.data.local.db.entity.ItemInventoryEntity
import com.dinohatchery.data.local.db.entity.MilestoneEntity
import com.dinohatchery.data.local.db.entity.MiniGameRecordEntity
import com.dinohatchery.data.local.db.entity.OwnedDinosaurEntity
import com.dinohatchery.data.local.db.entity.ProfileEntity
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
        wallet = WalletEntity(gold = 12_345, diamond = 67),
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
        affections = listOf(
            AffectionEntity("koreanosaurus", points = 0, level = 1, rewardedLevel = 1),
            AffectionEntity("velociraptor", points = 27, level = 3, rewardedLevel = 3),
        ),
        dailyPets = listOf(DailyPetEntity("2026-11-22", count = 2)),
        profile = ProfileEntity(profileSpeciesId = "koreanosaurus"),
    )

    private val currentVersion = "\"schemaVersion\":${SaveSnapshot.CURRENT_SCHEMA_VERSION}"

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
        assertEquals(WalletEntity(gold = 0, diamond = 0), back.wallet)
        assertEquals(null, back.incubator?.eggId)
    }

    @Test
    fun `모르는 키는 무시하고 더 새 형식은 읽지 않는다`() {
        val json = rows.toSnapshot(updatedAt = 1).toJson()
        val withExtra = json.replaceFirst("{", "{\"futureField\":123,")
        assertEquals(rows, SaveSnapshot.fromJson(withExtra).toRows())

        val newer = json.replace(currentVersion, "\"schemaVersion\":${SaveSnapshot.CURRENT_SCHEMA_VERSION + 1}")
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
            .replace(currentVersion, "\"schemaVersion\":1")
            .replace(Regex(""","\"(quizDays|dailyMissions|dailyBonuses|milestones)\":\[\]"""), "")
        val restored = SaveSnapshot.fromJson(v1)
        assertEquals(1, restored.schemaVersion)
        assertTrue(restored.quizDays.isEmpty() && restored.dailyMissions.isEmpty() && restored.milestones.isEmpty())
    }

    @Test
    fun `16절 호감도와 오늘 쓰다듬기 횟수도 담긴다`() {
        val restored = SaveSnapshot.fromJson(rows.toSnapshot(updatedAt = 1).toJson())
        assertEquals(
            listOf(AffectionSnapshot("koreanosaurus", 0, 1, 1), AffectionSnapshot("velociraptor", 27, 3, 3)),
            restored.affections,
        )
        assertEquals(listOf(DailyPetSnapshot("2026-11-22", 2)), restored.dailyPets)
        assertEquals(rows, restored.toRows())
    }

    @Test
    fun `호감도가 없던 형식(버전 4)은 호감도 없이 읽는다 - 보유 공룡은 하트 1 로 본다`() {
        val v4 = rows.copy(affections = emptyList(), dailyPets = emptyList())
            .toSnapshot(updatedAt = 1)
            .toJson()
            .replace(currentVersion, "\"schemaVersion\":4")
            .replace(Regex(""",\"(affections|dailyPets)\":\[\]"""), "")
        val restored = SaveSnapshot.fromJson(v4)
        assertEquals(4, restored.schemaVersion)
        assertTrue(restored.affections.isEmpty() && restored.dailyPets.isEmpty())
        assertEquals(2, restored.dinosaurs.size)
    }

    @Test
    fun `고른 프로필 공룡이 저장·복원 뒤에도 그대로다`() {
        val restored = SaveSnapshot.fromJson(rows.toSnapshot(updatedAt = 1).toJson())
        assertEquals("koreanosaurus", restored.profileSpeciesId)
        assertEquals(ProfileEntity(profileSpeciesId = "koreanosaurus"), restored.toRows().profile)
    }

    @Test
    fun `보유하지 않은 프로필 공룡은 올릴 때도 내려받을 때도 벨로키랍토르로 바뀐다`() {
        val default = GameConfig.Profile.DEFAULT_SPECIES_ID
        val notOwned = rows.copy(profile = ProfileEntity(profileSpeciesId = "tyrannosaurus"))
        assertEquals(default, notOwned.toSnapshot(updatedAt = 1).profileSpeciesId)

        val cloud = rows.toSnapshot(updatedAt = 1).copy(profileSpeciesId = "tyrannosaurus")
        assertEquals(default, cloud.toRows().profile?.profileSpeciesId)

        // 보유 기록은 있지만 0마리인 공룡도 보유하지 않은 것이다.
        val zero = rows.copy(dinosaurs = rows.dinosaurs.map { if (it.speciesId == "koreanosaurus") it.copy(count = 0) else it })
        assertEquals(default, zero.toSnapshot(updatedAt = 1).profileSpeciesId)
    }

    @Test
    fun `닉네임이 저장·복원 뒤에도 그대로고, 없던 형식(버전 6)은 닉네임 없음으로 읽는다`() {
        val snapshot = rows.toSnapshot(updatedAt = 1).copy(nickname = "티라노대장")
        assertEquals("티라노대장", SaveSnapshot.fromJson(snapshot.toJson()).nickname)

        val v6 = snapshot.toJson()
            .replace(currentVersion, "\"schemaVersion\":6")
            .replace(",\"nickname\":\"티라노대장\"", "")
        assertTrue("nickname" !in v6)
        assertEquals(null, SaveSnapshot.fromJson(v6).nickname)
    }

    @Test
    fun `프로필이 없던 형식(버전 5)과 고른 적 없는 기록은 벨로키랍토르로 읽는다`() {
        val default = GameConfig.Profile.DEFAULT_SPECIES_ID
        val v5 = rows.toSnapshot(updatedAt = 1)
            .toJson()
            .replace(currentVersion, "\"schemaVersion\":5")
            .replace(",\"profileSpeciesId\":\"koreanosaurus\"", "")
        assertTrue("profileSpeciesId" !in v5)
        assertEquals(default, SaveSnapshot.fromJson(v5).profileSpeciesId)
        assertEquals(default, rows.copy(profile = null).toSnapshot(updatedAt = 1).profileSpeciesId)
    }

    @Test
    fun `유료 다이아가 있던 형식(버전 3)은 다이아 합계를 한 칸으로 읽고 구매 기록은 버린다`() {
        val v3 = rows.toSnapshot(updatedAt = 1)
            .toJson()
            .replace(currentVersion, "\"schemaVersion\":3")
            .replace("\"diamond\":67", "\"freeDiamond\":40,\"paidDiamond\":27")
            .replaceFirst("{", "{\"purchases\":[{\"purchaseToken\":\"t\",\"productId\":\"dia_small\",\"diamonds\":60,\"purchasedAt\":1,\"state\":\"CONSUMED\"}],")
        val restored = SaveSnapshot.fromJson(v3)
        assertEquals(WalletSnapshot(gold = 12_345, diamond = 67), restored.wallet)
        assertEquals(rows, restored.toRows())
    }
}
