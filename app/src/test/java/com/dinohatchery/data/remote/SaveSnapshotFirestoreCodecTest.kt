package com.dinohatchery.data.remote

import com.dinohatchery.data.sync.CollectionRewardSnapshot
import com.dinohatchery.data.sync.ExpeditionSnapshot
import com.dinohatchery.data.sync.MiniGameRecordSnapshot
import com.dinohatchery.data.sync.SaveSnapshot
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.testutil.newUserSnapshot
import com.dinohatchery.testutil.withDinosaurs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SYS-004: SaveSnapshot ↔ Firestore 문서 필드. Firestore 가 돌려주는 형식(정수 = Long)으로도 그대로 읽힌다. */
class SaveSnapshotFirestoreCodecTest {

    private val snapshot = newUserSnapshot(1_700_000_000_000L)
        .withDinosaurs("koreanosaurus", "triceratops")
        .copy(
            collectionRewards = listOf(
                CollectionRewardSnapshot("korean_dinosaurs", claimed = true, claimedAt = 1_700_000_100_000L),
                CollectionRewardSnapshot("jurassic_explorer", claimed = false, claimedAt = null),
            ),
            expeditions = listOf(ExpeditionSnapshot(4, "volcano", listOf("velociraptor", "koreanosaurus"), 1_700_000_200_000L, 8, false)),
            miniGameRecords = listOf(MiniGameRecordSnapshot(MiniGameType.RUNNER, 812)),
        )

    @Test
    fun `문서 필드로 바꿨다가 다시 읽으면 같은 사본이다`() {
        val fields = SaveSnapshotFirestoreCodec.encode(snapshot)

        assertEquals(snapshot, SaveSnapshotFirestoreCodec.decode(fields))
    }

    @Test
    fun `최상위 필드는 명세 목록과 schemaVersion·updatedAt 이고 숫자는 정수로 저장된다`() {
        val fields = SaveSnapshotFirestoreCodec.encode(snapshot)

        assertEquals(
            setOf(
                "schemaVersion", "updatedAt", "wallet", "items", "eggs", "incubator",
                "dinosaurs", "collectionRewards", "expeditions", "miniGameRecords",
                // 13절(D-235): 퀴즈 답·일일 미션·보너스·러닝 기록 달성.
                "quizDays", "dailyMissions", "dailyBonuses", "milestones",
                // FN-SHOP-004(D-239): 유료 다이아 구매 기록.
                "purchases",
            ),
            fields.keys,
        )
        assertEquals(SaveSnapshot.CURRENT_SCHEMA_VERSION.toLong(), fields["schemaVersion"])
        assertEquals(snapshot.updatedAt, fields["updatedAt"])
        assertEquals(mapOf("gold" to 1_000L, "freeDiamond" to 50L, "paidDiamond" to 0L), fields["wallet"])
        // 비어 있는 값은 null 로 남는다(Firestore null).
        val rewards = fields["collectionRewards"] as List<*>
        assertTrue((rewards[1] as Map<*, *>).containsKey("claimedAt"))
        assertEquals(null, (rewards[1] as Map<*, *>)["claimedAt"])
    }

    @Test
    fun `Firestore 가 돌려준 Long·Double 섞인 값과 모르는 필드도 읽는다`() {
        val fromServer = SaveSnapshotFirestoreCodec.encode(snapshot).toMutableMap()
        // Firestore 는 정수를 Long 으로 준다. 다른 버전 앱이 더한 필드(서버 시각 등)는 무시한다.
        fromServer["serverNote"] = mapOf("by" to "future-app", "ratio" to 0.5)
        fromServer["schemaVersion"] = SaveSnapshot.CURRENT_SCHEMA_VERSION // Int 로 와도 읽는다

        assertEquals(snapshot, SaveSnapshotFirestoreCodec.decode(fromServer))
    }

    @Test
    fun `이 앱보다 새 형식이거나 형식이 없으면 읽지 않는다`() {
        val newer = SaveSnapshotFirestoreCodec.encode(snapshot) + ("schemaVersion" to (SaveSnapshot.CURRENT_SCHEMA_VERSION + 1L))
        val missing = SaveSnapshotFirestoreCodec.encode(snapshot) - "schemaVersion"

        assertThrows(IllegalArgumentException::class.java) { SaveSnapshotFirestoreCodec.decode(newer) }
        assertThrows(IllegalArgumentException::class.java) { SaveSnapshotFirestoreCodec.decode(missing) }
    }
}
