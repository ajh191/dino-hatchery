package com.dinohatchery.testutil

import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.notification.ExpeditionNotificationScheduler
import com.dinohatchery.core.notification.HatchReadyNotificationScheduler
import com.dinohatchery.core.notification.NotificationPermissionChecker
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.usecase.AffectionGranter
import com.dinohatchery.domain.usecase.AnswerQuizUseCase
import com.dinohatchery.domain.usecase.CancelExpeditionUseCase
import com.dinohatchery.domain.usecase.FeedSnackUseCase
import com.dinohatchery.domain.usecase.GrantPlayAffectionUseCase
import com.dinohatchery.domain.usecase.ObservePetCountUseCase
import com.dinohatchery.domain.usecase.PetDinosaurUseCase
import com.dinohatchery.domain.usecase.ClaimDailyBonusUseCase
import com.dinohatchery.domain.usecase.ClaimMissionUseCase
import com.dinohatchery.domain.usecase.EnsureDailyMissionsUseCase
import com.dinohatchery.domain.usecase.LoadDailyQuizUseCase
import com.dinohatchery.domain.usecase.ObserveDailyMissionsUseCase
import com.dinohatchery.domain.usecase.ObserveRunGoalUseCase
import com.dinohatchery.domain.usecase.ObserveTodayQuizUseCase
import com.dinohatchery.domain.usecase.RecordGameEventUseCase
import com.dinohatchery.domain.usecase.SettleRunnerGameUseCase
import com.dinohatchery.domain.usecase.ClaimCollectionRewardUseCase
import com.dinohatchery.domain.usecase.ClaimExpeditionRewardUseCase
import com.dinohatchery.domain.usecase.GrantRewardUseCase
import com.dinohatchery.domain.usecase.HatchEggUseCase
import com.dinohatchery.domain.usecase.ObserveCharacterRosterUseCase
import com.dinohatchery.domain.usecase.ObserveCollectionRewardsUseCase
import com.dinohatchery.domain.usecase.ObserveExpeditionBoardUseCase
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import com.dinohatchery.domain.usecase.ObservePlayCharacterUseCase
import com.dinohatchery.domain.usecase.ObserveProfileUseCase
import com.dinohatchery.domain.usecase.PlaceEggUseCase
import com.dinohatchery.domain.usecase.SaveHatchProgressUseCase
import com.dinohatchery.domain.usecase.SelectProfileUseCase
import com.dinohatchery.domain.usecase.ScheduleHatchReadyNotificationUseCase
import com.dinohatchery.domain.usecase.ShouldAskNotificationPermissionUseCase
import com.dinohatchery.domain.usecase.StartExpeditionUseCase
import com.dinohatchery.domain.usecase.TapEggUseCase
import com.dinohatchery.domain.usecase.TickAutoHammerUseCase
import com.dinohatchery.domain.usecase.UseBoostItemUseCase
import com.dinohatchery.feature.hatchery.HatcheryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlin.random.Random

/** 메모리 게임 데이터의 보유 공룡·탐험 + [playCharacter] 선택으로 캐릭터 목록 UseCase 를 만든다. */
fun newCharacterRoster(
    data: FakeGameData,
    playCharacter: FakePlayCharacterRepository = FakePlayCharacterRepository(),
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): ObserveCharacterRosterUseCase = ObserveCharacterRosterUseCase(
    catalogRepository = catalog,
    ownedDinosaurRepository = data.ownedDinosaurRepository,
    expeditionRepository = data.expeditionRepository,
    playCharacterRepository = playCharacter,
)

/** 로비·러너가 쓰는 플레이 캐릭터 UseCase. */
fun newObservePlayCharacter(
    data: FakeGameData,
    playCharacter: FakePlayCharacterRepository = FakePlayCharacterRepository(),
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): ObservePlayCharacterUseCase = ObservePlayCharacterUseCase(newCharacterRoster(data, playCharacter, catalog))

/** 메모리 게임 데이터([data])와 가짜 시스템 서비스로 부화장 ViewModel 을 만든다. */
fun newHatcheryViewModel(
    data: FakeGameData,
    applicationScope: CoroutineScope,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
    random: Random = FixedRandom(0),
    haptic: HapticManager = FakeHapticManager(),
    settings: FakeSettingsRepository = FakeSettingsRepository(),
    scheduler: HatchReadyNotificationScheduler = FakeHatchReadyScheduler(),
    permissionChecker: NotificationPermissionChecker = FakeNotificationPermissionChecker(),
    gameEventBus: GameEventBus = GameEventBus(),
    tutorialHints: FakeTutorialHintRepository = FakeTutorialHintRepository(),
): HatcheryViewModel {
    val clock = data.clock
    return HatcheryViewModel(
        incubatorRepository = data.incubatorRepository,
        eggRepository = data.eggRepository,
        itemRepository = data.itemRepository,
        tapEgg = TapEggUseCase(clock),
        tickAutoHammer = TickAutoHammerUseCase(clock),
        saveHatchProgress = SaveHatchProgressUseCase(data.transactionRunner, data.incubatorRepository),
        hatchEgg = HatchEggUseCase(
            transactionRunner = data.transactionRunner,
            incubatorRepository = data.incubatorRepository,
            eggRepository = data.eggRepository,
            ownedDinosaurRepository = data.ownedDinosaurRepository,
            affectionRepository = data.affectionRepository,
            catalogRepository = catalog,
            grantReward = GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, clock, random),
            clock = clock,
            random = random,
            gameEventBus = gameEventBus,
        ),
        placeEgg = PlaceEggUseCase(data.transactionRunner, data.incubatorRepository, data.eggRepository, clock),
        useBoostItem = UseBoostItemUseCase(data.transactionRunner, data.incubatorRepository, data.itemRepository, clock),
        selectProfile = newSelectProfile(data),
        scheduleHatchReadyNotification = ScheduleHatchReadyNotificationUseCase(scheduler, settings, clock),
        shouldAskNotificationPermission = ShouldAskNotificationPermissionUseCase(permissionChecker, settings),
        hapticManager = haptic,
        applicationScope = applicationScope,
        gameEventBus = gameEventBus,
        tutorialHints = tutorialHints,
    )
}

/** 프로필 공룡 구독·고르기 (FN-SYS-006). */
fun newObserveProfile(
    data: FakeGameData,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): ObserveProfileUseCase = ObserveProfileUseCase(
    observeDex = ObserveDexUseCase(catalog, data.ownedDinosaurRepository),
    profileRepository = data.profileRepository,
    affectionRepository = data.affectionRepository,
)

fun newSelectProfile(
    data: FakeGameData,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): SelectProfileUseCase =
    SelectProfileUseCase(data.transactionRunner, catalog, data.ownedDinosaurRepository, data.profileRepository)

/** 보상 지급 UseCase (알 색 변형은 [random]). */
fun newGrantReward(data: FakeGameData, random: Random = FixedRandom(0)): GrantRewardUseCase =
    GrantRewardUseCase(data.walletRepository, data.eggRepository, data.itemRepository, data.clock, random)

fun newObserveCollectionRewards(
    data: FakeGameData,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): ObserveCollectionRewardsUseCase =
    ObserveCollectionRewardsUseCase(catalog, data.ownedDinosaurRepository, data.collectionRewardRepository)

fun newClaimCollectionReward(
    data: FakeGameData,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
    random: Random = FixedRandom(0),
): ClaimCollectionRewardUseCase = ClaimCollectionRewardUseCase(
    transactionRunner = data.transactionRunner,
    catalogRepository = catalog,
    ownedDinosaurRepository = data.ownedDinosaurRepository,
    collectionRewardRepository = data.collectionRewardRepository,
    grantReward = newGrantReward(data, random),
    clock = data.clock,
)

fun newObserveExpeditionBoard(
    data: FakeGameData,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): ObserveExpeditionBoardUseCase =
    ObserveExpeditionBoardUseCase(catalog, data.ownedDinosaurRepository, data.expeditionRepository)

fun newStartExpedition(
    data: FakeGameData,
    scheduler: ExpeditionNotificationScheduler = FakeExpeditionScheduler(),
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
    gameEventBus: GameEventBus = GameEventBus(),
): StartExpeditionUseCase = StartExpeditionUseCase(
    transactionRunner = data.transactionRunner,
    catalogRepository = catalog,
    ownedDinosaurRepository = data.ownedDinosaurRepository,
    expeditionRepository = data.expeditionRepository,
    scheduler = scheduler,
    clock = data.clock,
    gameEventBus = gameEventBus,
)

/** [random] 은 확률 보상(0~99 중 뽑은 수)과 알 색 변형에 함께 쓴다. */
fun newClaimExpeditionReward(
    data: FakeGameData,
    scheduler: ExpeditionNotificationScheduler = FakeExpeditionScheduler(),
    random: Random = FixedRandom(99),
    gameEventBus: GameEventBus = GameEventBus(),
): ClaimExpeditionRewardUseCase = ClaimExpeditionRewardUseCase(
    transactionRunner = data.transactionRunner,
    gameEventBus = gameEventBus,
    expeditionRepository = data.expeditionRepository,
    grantReward = newGrantReward(data, random),
    scheduler = scheduler,
    clock = data.clock,
    random = random,
)

/** 탐험 그만두기 (D-301). */
fun newCancelExpedition(
    data: FakeGameData,
    scheduler: ExpeditionNotificationScheduler = FakeExpeditionScheduler(),
): CancelExpeditionUseCase = CancelExpeditionUseCase(data.transactionRunner, data.expeditionRepository, scheduler, data.clock)

// ─── 13절 다이아 수급 (퀴즈·미션·기록 달성) ───

fun newLoadDailyQuiz(
    data: FakeGameData,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
    abilities: AbilityCatalogRepository = FakeAbilityCatalogRepository(),
): LoadDailyQuizUseCase = LoadDailyQuizUseCase(catalog, abilities, data.ownedDinosaurRepository, data.clock)

fun newObserveTodayQuiz(
    data: FakeGameData,
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): ObserveTodayQuizUseCase = ObserveTodayQuizUseCase(newLoadDailyQuiz(data, catalog), data.quizRepository, data.clock)

fun newAnswerQuiz(
    data: FakeGameData,
    gameEventBus: GameEventBus = GameEventBus(),
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): AnswerQuizUseCase = AnswerQuizUseCase(
    transactionRunner = data.transactionRunner,
    loadDailyQuiz = newLoadDailyQuiz(data, catalog),
    quizRepository = data.quizRepository,
    grantReward = newGrantReward(data),
    gameEventBus = gameEventBus,
    clock = data.clock,
)

fun newEnsureDailyMissions(
    data: FakeGameData,
    abilities: AbilityCatalogRepository = FakeAbilityCatalogRepository(),
): EnsureDailyMissionsUseCase =
    EnsureDailyMissionsUseCase(data.transactionRunner, data.dailyMissionRepository, data.ownedDinosaurRepository, abilities)

fun newObserveDailyMissions(data: FakeGameData): ObserveDailyMissionsUseCase =
    ObserveDailyMissionsUseCase(newEnsureDailyMissions(data), data.dailyMissionRepository, data.clock)

fun newRecordGameEvent(data: FakeGameData): RecordGameEventUseCase =
    RecordGameEventUseCase(data.transactionRunner, newEnsureDailyMissions(data), data.dailyMissionRepository, data.clock)

fun newClaimMission(data: FakeGameData): ClaimMissionUseCase =
    ClaimMissionUseCase(data.transactionRunner, data.dailyMissionRepository, newGrantReward(data), data.clock)

fun newClaimDailyBonus(data: FakeGameData): ClaimDailyBonusUseCase =
    ClaimDailyBonusUseCase(data.transactionRunner, data.dailyMissionRepository, newGrantReward(data), data.clock)

fun newObserveRunGoal(data: FakeGameData): ObserveRunGoalUseCase =
    ObserveRunGoalUseCase(data.miniGameRecordRepository, data.milestoneRepository)

fun newSettleRunnerGame(data: FakeGameData, gameEventBus: GameEventBus = GameEventBus()): SettleRunnerGameUseCase =
    SettleRunnerGameUseCase(
        transactionRunner = data.transactionRunner,
        grantReward = newGrantReward(data),
        miniGameRecordRepository = data.miniGameRecordRepository,
        milestoneRepository = data.milestoneRepository,
        gameEventBus = gameEventBus,
        clock = data.clock,
    )

// ─── 16절 호감도 ───

fun newAffectionGranter(data: FakeGameData): AffectionGranter =
    AffectionGranter(data.affectionRepository, data.ownedDinosaurRepository, data.walletRepository)

fun newPetDinosaur(data: FakeGameData, gameEventBus: GameEventBus = GameEventBus()): PetDinosaurUseCase =
    PetDinosaurUseCase(data.transactionRunner, data.affectionRepository, newAffectionGranter(data), gameEventBus, data.clock)

fun newFeedSnack(
    data: FakeGameData,
    gameEventBus: GameEventBus = GameEventBus(),
    catalog: DinosaurCatalogRepository = FakeCatalogRepository(),
): FeedSnackUseCase = FeedSnackUseCase(data.transactionRunner, catalog, data.itemRepository, newAffectionGranter(data), gameEventBus)

fun newGrantPlayAffection(data: FakeGameData, gameEventBus: GameEventBus = GameEventBus()): GrantPlayAffectionUseCase =
    GrantPlayAffectionUseCase(data.transactionRunner, newAffectionGranter(data), gameEventBus)

fun newObservePetCount(data: FakeGameData): ObservePetCountUseCase = ObservePetCountUseCase(data.affectionRepository, data.clock)
