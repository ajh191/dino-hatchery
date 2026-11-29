package com.dinohatchery.data.sync

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.testutil.newUserSnapshot
import com.dinohatchery.testutil.withDinosaurs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SYS-004 로그인 직후 병합 규칙 (순수 Kotlin). */
class SaveMergeRulesTest {

    private val now = 1_700_000_000_000L
    private val fresh = newUserSnapshot(now)
    private val played = fresh.withDinosaurs("triceratops", "koreanosaurus").copy(wallet = WalletSnapshot(gold = 2_500, diamond = 50))

    // ─── 초기 상태(거의 플레이 안 함) 판단 ───

    @Test
    fun `신규 유저 초기 상태는 진행 기록이 없다`() {
        assertFalse(SaveMergeRules.hasProgress(fresh))
    }

    @Test
    fun `처음 받은 재화로 알을 사고 튜토리얼 알을 두드리기만 했으면 아직 초기 상태다`() {
        val shoppedOnly = fresh.copy(
            wallet = WalletSnapshot(gold = GameConfig.NewUser.GOLD - 500, diamond = GameConfig.NewUser.DIAMOND),
            eggs = fresh.eggs + EggSnapshot(eggId = 3, grade = EggGrade.COMMON, colorVariant = 1, source = EggSource.SHOP, acquiredAt = now),
            incubator = fresh.incubator.copy(remainingTaps = 40),
        )

        assertFalse(SaveMergeRules.hasProgress(shoppedOnly))
    }

    @Test
    fun `새 공룡을 깨웠거나 처음 공룡이 늘었으면 진행 기록이다`() {
        assertTrue(SaveMergeRules.hasProgress(fresh.withDinosaurs("eoraptor")))
        val duplicateStarter = fresh.copy(dinosaurs = fresh.dinosaurs.map { it.copy(count = 2) })
        assertTrue(SaveMergeRules.hasProgress(duplicateStarter))
    }

    @Test
    fun `공룡과 친해졌으면 진행 기록이고 하트 1 로 시작한 기록만 있으면 아직 초기 상태다`() {
        assertFalse(SaveMergeRules.hasProgress(fresh.copy(affections = listOf(AffectionSnapshot("velociraptor", 0, 1, 1)))))
        assertTrue(SaveMergeRules.hasProgress(fresh.copy(affections = listOf(AffectionSnapshot("velociraptor", 1, 1, 1)))))
    }

    @Test
    fun `골드나 다이아를 벌었으면 진행 기록이다`() {
        assertTrue(SaveMergeRules.hasProgress(fresh.copy(wallet = WalletSnapshot(GameConfig.NewUser.GOLD + 1, GameConfig.NewUser.DIAMOND))))
        assertTrue(SaveMergeRules.hasProgress(fresh.copy(wallet = WalletSnapshot(GameConfig.NewUser.GOLD, GameConfig.NewUser.DIAMOND + 1))))
    }

    @Test
    fun `보상을 받았거나 탐험을 보냈거나 미니게임 기록이 있으면 진행 기록이다`() {
        assertTrue(SaveMergeRules.hasProgress(fresh.copy(collectionRewards = listOf(CollectionRewardSnapshot("korean_dinosaurs", true, now)))))
        assertFalse(SaveMergeRules.hasProgress(fresh.copy(collectionRewards = listOf(CollectionRewardSnapshot("korean_dinosaurs", false)))))
        assertTrue(
            SaveMergeRules.hasProgress(
                fresh.copy(expeditions = listOf(ExpeditionSnapshot(1, "volcano", listOf("velociraptor"), now, 1, false))),
            ),
        )
        assertTrue(SaveMergeRules.hasProgress(fresh.copy(miniGameRecords = listOf(MiniGameRecordSnapshot(MiniGameType.RUNNER, 120)))))
        assertFalse(SaveMergeRules.hasProgress(fresh.copy(miniGameRecords = listOf(MiniGameRecordSnapshot(MiniGameType.RUNNER, 0)))))
    }

    // ─── 병합 판단 ───

    @Test
    fun `클라우드 기록이 없으면 기기 기록을 올린다`() {
        assertEquals(MergeDecision.UploadDevice, SaveMergeRules.decide(played, deviceLastPlayedAt = now, cloud = null))
        assertEquals(MergeDecision.UploadDevice, SaveMergeRules.decide(fresh, deviceLastPlayedAt = null, cloud = null))
    }

    @Test
    fun `기기 기록이 초기 상태면 클라우드 기록을 내려받는다`() {
        assertEquals(MergeDecision.DownloadCloud, SaveMergeRules.decide(fresh, deviceLastPlayedAt = now, cloud = played))
        // 둘 다 초기 상태여도 계정 쪽을 따른다.
        assertEquals(MergeDecision.DownloadCloud, SaveMergeRules.decide(fresh, deviceLastPlayedAt = now, cloud = fresh))
    }

    @Test
    fun `클라우드가 초기 상태이고 기기에 진행 기록이 있으면 묻지 않고 기기 기록을 올린다`() {
        assertEquals(MergeDecision.UploadDevice, SaveMergeRules.decide(played, deviceLastPlayedAt = now, cloud = fresh))
    }

    @Test
    fun `둘 다 진행 기록이 있으면 두 기록 요약을 나란히 보여 주고 묻는다`() {
        val cloud = fresh.withDinosaurs("tyrannosaurus").copy(updatedAt = now - 86_400_000L, wallet = WalletSnapshot(9_000, 80))

        val decision = SaveMergeRules.decide(played, deviceLastPlayedAt = now - 60_000L, cloud = cloud)

        assertEquals(
            MergeDecision.AskUser(
                device = SaveSummary(dinosaurCount = 3, gold = 2_500, lastPlayedAt = now - 60_000L),
                cloud = SaveSummary(dinosaurCount = 2, gold = 9_000, lastPlayedAt = now - 86_400_000L),
            ),
            decision,
        )
    }

    @Test
    fun `기기에서 논 시각을 모르면 사본을 만든 시각을 쓴다`() {
        val cloud = fresh.withDinosaurs("tyrannosaurus")

        val decision = SaveMergeRules.decide(played.copy(updatedAt = now + 5), deviceLastPlayedAt = null, cloud = cloud)

        assertEquals(now + 5, (decision as MergeDecision.AskUser).device.lastPlayedAt)
    }

    @Test
    fun `모은 공룡 수는 1마리 이상 가진 종의 수다`() {
        val snapshot = fresh.copy(
            dinosaurs = listOf(
                DinosaurSnapshot("velociraptor", count = 3, firstObtainedAt = now),
                DinosaurSnapshot("eoraptor", count = 1, firstObtainedAt = now),
                DinosaurSnapshot("stegosaurus", count = 0, firstObtainedAt = now),
            ),
        )

        assertEquals(2, SaveMergeRules.summarize(snapshot, lastPlayedAt = now).dinosaurCount)
    }
}
