package com.dinohatchery.data.sync

import com.dinohatchery.core.config.GameConfig

/** 기록 고르기 팝업에 나란히 보여 줄 요약 (FN-SYS-004: 모은 공룡 수, 골드, 마지막 플레이 시각). */
data class SaveSummary(
    /** 모은 공룡 종 수(도감의 "12 / 30마리" 와 같은 기준: 1마리 이상 가진 종). */
    val dinosaurCount: Int,
    val gold: Long,
    /** 마지막으로 논 시각(기기 시간, epoch ms). */
    val lastPlayedAt: Long,
)

/** 로그인 직후 어느 기록으로 이어 갈지. */
sealed interface MergeDecision {
    /** 기기 기록을 계정에 올린다(클라우드 기록 없음 / 클라우드가 초기 상태). */
    data object UploadDevice : MergeDecision

    /** 클라우드 기록을 내려받아 기기 기록을 바꾼다(기기가 초기 상태). */
    data object DownloadCloud : MergeDecision

    /** 둘 다 진행 기록이 있다 → "어떤 기록으로 이어서 할까요?" */
    data class AskUser(val device: SaveSummary, val cloud: SaveSummary) : MergeDecision
}

/**
 * 로그인 직후 병합 판단 (FN-SYS-004). Android 의존성이 없는 순수 Kotlin 이라 단위 테스트한다.
 *
 * 명세 규칙 순서대로 본다:
 * 1. 클라우드 기록 없음 → 기기 기록 업로드
 * 2. 기기 기록이 초기 상태 → 클라우드 기록 내려받기
 * 3. 둘 다 진행 기록 있음 → 사용자에게 묻기
 * 결정(D-169): 클라우드 문서는 있지만 초기 상태(다른 기기에서 로그인만 하고 거의 안 놀았음)이고 기기에는 진행 기록이 있으면,
 * 명세의 "둘 다 진행 기록 있음" 이 아니므로 묻지 않고 기기 기록을 올린다.
 */
object SaveMergeRules {

    fun decide(device: SaveSnapshot, deviceLastPlayedAt: Long?, cloud: SaveSnapshot?): MergeDecision = when {
        cloud == null -> MergeDecision.UploadDevice
        !hasProgress(device) -> MergeDecision.DownloadCloud
        !hasProgress(cloud) -> MergeDecision.UploadDevice
        else -> MergeDecision.AskUser(
            device = summarize(device, lastPlayedAt = deviceLastPlayedAt ?: device.updatedAt),
            cloud = summarize(cloud, lastPlayedAt = cloud.updatedAt),
        )
    }

    /**
     * 진행 기록이 있는지. 없으면 "초기 상태(게스트로 거의 플레이 안 함)" 다.
     *
     * 결정(D-169): 다음 중 하나라도 있으면 진행 기록이다.
     * - 처음 받은 공룡(벨로키랍토르 1마리) 말고 다른 공룡을 깨웠다(새 종이거나 같은 종이 늘었다)
     * - 골드·다이아를 처음보다 많이 가지고 있다(미니게임·탐험·보상·중복 환급으로만 늘어난다)
     * - 컬렉션 보상을 받았다 / 탐험을 보냈다 / 미니게임 기록이 있다
     * - 퀴즈를 풀었다 / 미션 보상을 받았다 / 러닝 기록 달성을 했다(13절, D-235). 오늘의 미션이 만들어지기만 한 것은 진행이 아니다.
     * - 유료 다이아를 산 적이 있다(D-239: 산 다이아가 있는 기록을 "거의 안 함" 으로 보고 덮어쓰지 않게).
     * 처음 받은 재화로 알·아이템을 사기만 했거나 튜토리얼 알을 조금 두드린 것은 "거의 안 함" 으로 본다.
     */
    fun hasProgress(snapshot: SaveSnapshot): Boolean {
        val starterCounts = STARTER_SPECIES.groupingBy { it }.eachCount()
        val hatchedNew = snapshot.dinosaurs.any { it.count > (starterCounts[it.speciesId] ?: 0) }
        val diamonds = snapshot.wallet.freeDiamond + snapshot.wallet.paidDiamond
        val earned = snapshot.wallet.gold > GameConfig.NewUser.GOLD || diamonds > GameConfig.NewUser.DIAMOND
        return hatchedNew ||
            earned ||
            snapshot.collectionRewards.any { it.claimed } ||
            snapshot.expeditions.isNotEmpty() ||
            snapshot.miniGameRecords.any { it.bestScore > 0 } ||
            snapshot.quizDays.isNotEmpty() ||
            snapshot.dailyMissions.any { it.claimed } ||
            snapshot.milestones.isNotEmpty() ||
            snapshot.purchases.isNotEmpty()
    }

    fun summarize(snapshot: SaveSnapshot, lastPlayedAt: Long): SaveSummary = SaveSummary(
        dinosaurCount = snapshot.dinosaurs.count { it.count > 0 },
        gold = snapshot.wallet.gold,
        lastPlayedAt = lastPlayedAt,
    )

    /** 신규 유저가 처음 받는 공룡(명세 6절). */
    private val STARTER_SPECIES: List<String> = listOf(GameConfig.NewUser.STARTER_SPECIES_ID)
}
