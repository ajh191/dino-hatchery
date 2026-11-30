package com.dinohatchery.data.sync

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.MissionType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * 클라우드 저장 한 벌 (명세 6절 SaveSnapshot, FN-SYS-004: Firestore users/{uid}/save/main 문서 하나).
 * Room 의 진행 데이터 전부를 하나로 묶은 직렬화 모델이다. 기준 데이터는 늘 Room 이고, 이것은 그 사본이다.
 *
 * 결정(D-157):
 * - 명세의 목록(지갑, 아이템, 알, 부화대, 보유 공룡, 컬렉션 보상, 탐험, 미니게임 기록)을 모두 담는다.
 *   설정·계정·고른 캐릭터(DataStore, D-143)는 담지 않는다.
 * - Room Entity 를 그대로 쓰지 않고 따로 둔다 → DB 컬럼을 바꿔도 저장된 클라우드 형식은 [schemaVersion] 으로 따로 관리한다.
 * - enum 은 이름으로 저장한다(DB 와 같은 규칙 D-029: 저장된 enum 상수 이름은 바꾸지 않는다).
 * - 알·탐험 id 를 그대로 담는다 → 부화대가 가리키는 알(D-028)이 복원 뒤에도 같은 알이다.
 *   (D-168: 기기에 넣을 때는 id 를 새로 매기고 부화대가 새 id 를 가리키게 고친다.)
 * - 모르는 키는 무시하고 읽는다(새 버전이 필드를 더해도 이전 앱이 깨지지 않음). 더 새 [schemaVersion] 은 읽지 않는다.
 * - 버전 2(D-235): 13절 다이아 수급 기록(퀴즈 답·일일 미션·보너스·러닝 기록 달성)을 더했다. 버전 1 은 빈 목록으로 읽는다.
 *   이전 앱이 2 를 읽고 다시 올려 새 기록을 지우지 않도록 버전을 올렸다(이전 앱은 2 를 "새 형식" 으로 거절한다).
 * - 버전 3: 유료 다이아(FN-SHOP-004)가 있던 형식(wallet.freeDiamond·paidDiamond, purchases). 그 기능은 없앴다.
 * - 버전 4(D-242): 다시 wallet.diamond 한 칸. 버전 3 은 diamond = freeDiamond + paidDiamond 로 읽고(합계 유지) purchases 는 버린다.
 *   버전 3 을 쓰던 앱이 4 를 덮어쓰지 않도록 3 을 다시 쓰지 않고 올렸다.
 * - 버전 5(D-291): 16절 호감도(affections)·오늘 쓰다듬기 횟수(dailyPets)·간식 아이템(SNACK_*)을 더했다.
 *   버전 4 이하는 빈 목록으로 읽는다(보유 공룡은 하트 1). 이전 앱이 간식 아이템 이름을 읽지 못하고, 다시 올려 호감도를 지우지 않도록 올렸다.
 * - 버전 6(D-309): 프로필 공룡(profileSpeciesId, FN-SYS-006)을 더했다. 버전 5 이하는 벨로키랍토르로 읽는다.
 *   이전 앱이 다시 올려 고른 프로필을 지우지 않도록 올렸다.
 * - 버전 7(D-314): 닉네임(nickname)을 더했다. 버전 6 이하는 닉네임 없음으로 읽는다. 이전 앱이 다시 올려 지우지 않도록 올렸다.
 *   닉네임은 게임 기록이 아니라 계정에 딸린 값이라 Room 이 아닌 계정 DataStore 에 있고, SyncManager 가 올리고 내려받을 때 붙이고 꺼낸다.
 */
@Serializable
data class SaveSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    /** 이 사본을 만든 시각(기기 시간). 로그인 직후 병합 때 "마지막 플레이 시각" 으로 보여 준다. */
    val updatedAt: Long,
    val wallet: WalletSnapshot,
    val items: List<ItemSnapshot> = emptyList(),
    val eggs: List<EggSnapshot> = emptyList(),
    val incubator: IncubatorSnapshot = IncubatorSnapshot.EMPTY,
    val dinosaurs: List<DinosaurSnapshot> = emptyList(),
    val collectionRewards: List<CollectionRewardSnapshot> = emptyList(),
    val expeditions: List<ExpeditionSnapshot> = emptyList(),
    val miniGameRecords: List<MiniGameRecordSnapshot> = emptyList(),
    val quizDays: List<QuizDaySnapshot> = emptyList(),
    val dailyMissions: List<DailyMissionSnapshot> = emptyList(),
    val dailyBonuses: List<DailyBonusSnapshot> = emptyList(),
    val milestones: List<MilestoneSnapshot> = emptyList(),
    val affections: List<AffectionSnapshot> = emptyList(),
    val dailyPets: List<DailyPetSnapshot> = emptyList(),
    val profileSpeciesId: String = GameConfig.Profile.DEFAULT_SPECIES_ID,
    val nickname: String? = null,
) {
    fun toJson(): String = json.encodeToString(serializer(), this)

    /** Firestore 문서로 바꾸기 전 단계(SaveSnapshotFirestoreCodec). */
    fun toJsonElement(): JsonElement = json.encodeToJsonElement(serializer(), this)

    companion object {
        const val CURRENT_SCHEMA_VERSION = 7

        /** 유료 다이아가 있던 형식(지갑이 두 칸). */
        private const val PAID_DIAMOND_SCHEMA_VERSION = 3

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        /** @throws IllegalArgumentException 이 앱보다 새 형식이거나 형식이 틀렸을 때. */
        fun fromJson(text: String): SaveSnapshot = fromJsonElement(json.parseToJsonElement(text))

        /**
         * @throws IllegalArgumentException 이 앱보다 새 형식이거나 형식이 틀렸을 때.
         * 결정: schemaVersion 을 먼저 본다 → 더 새 형식은 구조가 달라 해석이 깨지기 전에 "새 형식" 으로 거절된다.
         */
        fun fromJsonElement(element: JsonElement): SaveSnapshot {
            val version = (element as? JsonObject)?.get("schemaVersion")?.jsonPrimitive?.intOrNull
            require(version != null && version in 1..CURRENT_SCHEMA_VERSION) { "읽을 수 없는 저장 형식이에요: $version" }
            val readable = if (version == PAID_DIAMOND_SCHEMA_VERSION) mergeSplitDiamonds(element as JsonObject) else element
            return json.decodeFromJsonElement(serializer(), readable)
        }

        /** 버전 3 의 지갑(freeDiamond·paidDiamond)을 diamond 한 칸으로 합친다(D-242). purchases 는 모르는 키라 무시된다. */
        private fun mergeSplitDiamonds(root: JsonObject): JsonObject {
            val wallet = root["wallet"] as? JsonObject ?: return root
            val free = wallet["freeDiamond"]?.jsonPrimitive?.longOrNull ?: 0L
            val paid = wallet["paidDiamond"]?.jsonPrimitive?.longOrNull ?: 0L
            val merged = JsonObject(wallet - "freeDiamond" - "paidDiamond" + ("diamond" to JsonPrimitive(free + paid)))
            return JsonObject(root + ("wallet" to merged))
        }
    }
}

@Serializable
data class WalletSnapshot(val gold: Long, val diamond: Long)

@Serializable
data class ItemSnapshot(val type: ItemType, val count: Int)

@Serializable
data class EggSnapshot(
    val eggId: Long,
    val grade: EggGrade,
    val colorVariant: Int,
    val source: EggSource,
    val acquiredAt: Long,
)

@Serializable
data class IncubatorSnapshot(
    val eggId: Long? = null,
    val grade: EggGrade? = null,
    val totalTaps: Int = 0,
    val remainingTaps: Int = 0,
    val autoHammerStartAt: Long? = null,
    val autoHammerEndAt: Long? = null,
    val lastSettledAt: Long = 0,
) {
    companion object {
        val EMPTY = IncubatorSnapshot()
    }
}

@Serializable
data class DinosaurSnapshot(val speciesId: String, val count: Int, val firstObtainedAt: Long)

/** FN-DOCK-004 컬렉션 보상 수령 기록. 행이 없는 보상 = 아직 받지 않음. */
@Serializable
data class CollectionRewardSnapshot(val rewardId: String, val claimed: Boolean, val claimedAt: Long? = null)

/** FN-SHOP-003 탐험 기록. 진행 중(claimed = false)인 탐험도 시작 시각 그대로 담아 이어서 진행된다. */
@Serializable
data class ExpeditionSnapshot(
    val expeditionId: Long,
    val destinationId: String,
    val dinoIds: List<String>,
    val startAt: Long,
    val durationHours: Int,
    val claimed: Boolean,
)

@Serializable
data class MiniGameRecordSnapshot(val gameType: MiniGameType, val bestScore: Long)

/** FN-ECON-001 오늘의 퀴즈 푼 기록(그날 것만 남아 있다). */
@Serializable
data class QuizDaySnapshot(val dateKey: String, val questionIndex: Int, val answered: Boolean, val correct: Boolean)

/** FN-ECON-002 일일 미션 한 칸(그날 것만 남아 있다). */
@Serializable
data class DailyMissionSnapshot(
    val dateKey: String,
    val slot: Int,
    val missionType: MissionType,
    val target: Int,
    val progress: Int,
    val claimed: Boolean,
)

/** FN-ECON-002 미션 모두 받기 보너스 수령 기록. */
@Serializable
data class DailyBonusSnapshot(val dateKey: String, val claimed: Boolean)

/** FN-ECON-003 러닝 기록 달성 단계. */
@Serializable
data class MilestoneSnapshot(val milestoneId: String, val achievedAt: Long, val claimed: Boolean)

/** 16절 공룡 호감도. */
@Serializable
data class AffectionSnapshot(val speciesId: String, val points: Int, val level: Int, val rewardedLevel: Int)

/** 16-2 오늘 쓰다듬은 횟수(그날 것만 남아 있다). */
@Serializable
data class DailyPetSnapshot(val dateKey: String, val count: Int)
