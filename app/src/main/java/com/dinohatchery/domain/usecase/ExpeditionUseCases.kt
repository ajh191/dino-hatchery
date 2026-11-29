package com.dinohatchery.domain.usecase

import com.dinohatchery.core.notification.ExpeditionNotificationScheduler
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.ExpeditionRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.domain.logic.ExpeditionRules
import com.dinohatchery.domain.model.CancelExpeditionResult
import com.dinohatchery.domain.model.ClaimExpeditionResult
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Expedition
import com.dinohatchery.domain.model.ExpeditionBoard
import com.dinohatchery.domain.model.StartExpeditionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import kotlin.random.Random

/**
 * 탐험 판 구독 (FN-SHOP-003, 4.2.1). 탐험지별 진행 중인 탐험 + 보낼 수 있는 공룡(보유·탐험 중 여부).
 * 부화로 공룡이 늘거나 탐험을 보내고 받을 때마다 다시 계산한다. 남은 시간은 화면이 1초마다 이 판과 지금 시각으로 계산한다.
 */
class ObserveExpeditionBoardUseCase @Inject constructor(
    private val catalogRepository: DinosaurCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val expeditionRepository: ExpeditionRepository,
) {
    operator fun invoke(): Flow<ExpeditionBoard> = flow {
        val catalog = catalogRepository.getAll()
        emitAll(
            combine(ownedDinosaurRepository.ownedDinosaurs, expeditionRepository.activeExpeditions) { owned, active ->
                ExpeditionRules.board(catalog, owned, active)
            },
        )
    }.distinctUntilChanged()
}

/**
 * 탐험대 출발 (FN-SHOP-003). 한 트랜잭션에서 지금 보유·탐험 상태로 다시 확인([ExpeditionRules.validate]) → 기록.
 * 시작 시각은 기기 시간(명세: "시작 시각 + 지속시간을 저장"). 커밋한 뒤 끝나는 시각에 로컬 알림을 예약한다.
 *
 * 결정(D-153): 알림 설정과 상관없이 예약하고, 띄우기 직전에 설정을 본다 → 나중에 알림을 켜도 이미 보낸 탐험 알림이 온다.
 * 알림 예약이 실패해도 탐험은 그대로 떠난다(알림 때문에 게임을 막지 않는다).
 * 떠나면 미션 이벤트(ExpeditionStarted)를 보낸다(FN-ECON-002).
 */
class StartExpeditionUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val catalogRepository: DinosaurCatalogRepository,
    private val ownedDinosaurRepository: OwnedDinosaurRepository,
    private val expeditionRepository: ExpeditionRepository,
    private val scheduler: ExpeditionNotificationScheduler,
    private val clock: Clock,
    private val gameEventBus: GameEventBus,
) {
    suspend operator fun invoke(destinationId: String, dinoIds: List<String>, durationHours: Int): StartExpeditionResult {
        val catalog = catalogRepository.getAll()
        val result = transactionRunner {
            val error = ExpeditionRules.validate(
                destinationId = destinationId,
                dinoIds = dinoIds,
                durationHours = durationHours,
                catalog = catalog,
                owned = ownedDinosaurRepository.getAll(),
                expeditions = expeditionRepository.getActive(),
            )
            if (error != null) return@transactionRunner StartExpeditionResult.Rejected(error)
            val now = clock.nowMillis()
            val id = expeditionRepository.start(destinationId, dinoIds, startAt = now, durationHours = durationHours)
            StartExpeditionResult.Started(
                Expedition(id, destinationId, dinoIds, startAt = now, durationHours = durationHours, claimed = false),
            )
        }
        if (result is StartExpeditionResult.Started) {
            gameEventBus.send(GameEvent.ExpeditionStarted)
            val expedition = result.expedition
            runCatchingNotCancel {
                scheduler.schedule(expedition.expeditionId, ExpeditionRules.endAt(expedition) - clock.nowMillis())
            }
        }
        return result
    }
}

/**
 * 탐험 보상 받기 (FN-SHOP-003). 기기 시간으로 끝났는지 확인 → 보상을 한 번 뽑기 → 한 트랜잭션에서
 * 수령 표시(조건부 UPDATE, D-030) + 지급. 받으면 공룡들이 집에 돌아온다(탐험 중 = 보상 받기 전, D-144).
 *
 * 결정(D-152): 확률 보상은 트랜잭션 전에 한 번만 뽑는다(운석 D-139 와 같은 이유). 공룡 수 보너스는
 * 떠날 때 기록한 마리 수로 계산한다. 알 보상은 획득 경로 EXPEDITION 으로 기록한다.
 * 받으면 ExpeditionClaimed(함께 간 공룡) 이벤트를 보낸다 → 호감도 마리마다 +2(16절, AffectionTracker).
 */
class ClaimExpeditionRewardUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val expeditionRepository: ExpeditionRepository,
    private val grantReward: GrantRewardUseCase,
    private val scheduler: ExpeditionNotificationScheduler,
    private val clock: Clock,
    private val random: Random,
    private val gameEventBus: GameEventBus,
) {
    suspend operator fun invoke(expeditionId: Long): ClaimExpeditionResult {
        val expedition = expeditionRepository.get(expeditionId) ?: return ClaimExpeditionResult.NotFound
        if (expedition.claimed) return ClaimExpeditionResult.AlreadyClaimed
        val now = clock.nowMillis()
        if (!ExpeditionRules.isFinished(expedition, now)) {
            return ClaimExpeditionResult.NotFinished(ExpeditionRules.remainingMillis(expedition, now))
        }
        val rewards = ExpeditionRules.roll(expedition.durationHours, expedition.dinoIds.size, random)
        val result = transactionRunner {
            if (!expeditionRepository.markClaimed(expeditionId)) return@transactionRunner ClaimExpeditionResult.AlreadyClaimed
            rewards.forEach { grantReward(it, EggSource.EXPEDITION) }
            ClaimExpeditionResult.Claimed(expedition.copy(claimed = true), rewards)
        }
        if (result is ClaimExpeditionResult.Claimed) {
            gameEventBus.send(GameEvent.ExpeditionClaimed(result.expedition.dinoIds))
            runCatchingNotCancel { scheduler.cancel(expeditionId) }
        }
        return result
    }
}

/**
 * 탐험 그만두기 (D-301, 사용자 요청). 탐험 중인 탐험대를 바로 집으로 불러온다.
 * 보상은 주지 않고 ExpeditionClaimed 이벤트도 보내지 않는다 → 함께 간 공룡의 호감도도 오르지 않는다.
 * 탐험 기록은 지운다(그 탐험지는 바로 다시 보낼 수 있다). 예약한 완료 알림은 취소한다.
 * 기기 시간으로 이미 끝났으면 그만두지 않는다 → 아이가 받을 수 있는 선물을 잃지 않는다([보상 받기] 로 바뀐다).
 */
class CancelExpeditionUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val expeditionRepository: ExpeditionRepository,
    private val scheduler: ExpeditionNotificationScheduler,
    private val clock: Clock,
) {
    suspend operator fun invoke(expeditionId: Long): CancelExpeditionResult {
        val result = transactionRunner {
            val expedition = expeditionRepository.get(expeditionId)
            when {
                expedition == null || expedition.claimed -> CancelExpeditionResult.NotFound
                ExpeditionRules.isFinished(expedition, clock.nowMillis()) -> CancelExpeditionResult.AlreadyFinished
                !expeditionRepository.cancel(expeditionId) -> CancelExpeditionResult.NotFound
                else -> CancelExpeditionResult.Cancelled(expedition)
            }
        }
        if (result is CancelExpeditionResult.Cancelled) runCatchingNotCancel { scheduler.cancel(expeditionId) }
        return result
    }
}

/**
 * 예약한 탐험 알림을 지금 띄워도 되는지 (알림 작업이 띄우기 직전에 부른다).
 * 알림 설정이 켜져 있고, 아직 보상을 받지 않았고, 기기 시간으로 끝났으면 그 탐험을 돌려준다. 아니면 null.
 */
class CheckExpeditionDoneUseCase @Inject constructor(
    private val expeditionRepository: ExpeditionRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(expeditionId: Long): Expedition? {
        if (!settingsRepository.settings.first().notificationEnabled) return null
        val expedition = expeditionRepository.get(expeditionId) ?: return null
        if (expedition.claimed || !ExpeditionRules.isFinished(expedition, clock.nowMillis())) return null
        return expedition
    }
}

/**
 * 보상을 받지 않은 탐험의 알림을 지금 기기 시간 기준으로 다시 예약한다.
 *
 * 결정(D-153):
 * - 앱 시작 때([includeFinished] = false): 알림 예약은 기기에만 있고 백업·기록 복원(Auto Backup, 클라우드 저장)으로는
 *   돌아오지 않는다. 앱을 켤 때마다 진행 중인 탐험을 다시 맞춘다. 이미 끝난 탐험은 건드리지 않는다
 *   (그 알림 작업 때문에 앱이 켜졌을 수 있어 바꾸면 실행 중인 작업을 지우게 된다).
 * - 기기 시간이 바뀌었을 때([includeFinished] = true): WorkManager 지연은 기기가 켜진 뒤 흐른 시간으로 세기 때문에
 *   기기 시간을 앞으로 돌려도 원래 지연만큼 기다린다. 끝나는 시각(기기 시간)으로 다시 계산하고, 이미 끝났으면 바로(지연 0) 띄운다.
 */
class RescheduleExpeditionNotificationsUseCase @Inject constructor(
    private val expeditionRepository: ExpeditionRepository,
    private val scheduler: ExpeditionNotificationScheduler,
    private val clock: Clock,
) {
    suspend operator fun invoke(includeFinished: Boolean = false) {
        val now = clock.nowMillis()
        expeditionRepository.getActive()
            .filter { includeFinished || !ExpeditionRules.isFinished(it, now) }
            .forEach { scheduler.schedule(it.expeditionId, (ExpeditionRules.endAt(it) - now).coerceAtLeast(0)) }
    }
}

/** 알림 예약 실패로 게임을 멈추지 않는다. 취소(CancellationException)는 그대로 올린다. */
private inline fun runCatchingNotCancel(block: () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // 무시: 알림은 덤이다.
    }
}
