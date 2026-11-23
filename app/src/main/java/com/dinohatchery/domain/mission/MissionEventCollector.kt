package com.dinohatchery.domain.mission

import com.dinohatchery.domain.usecase.RecordGameEventUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [FN-ECON-002] [GameEventBus] 를 듣고 미션 진행을 저장한다. 앱이 켜질 때 한 번 [start] 한다(DinoHatcheryApp).
 * 이벤트는 받은 순서대로 하나씩 반영한다. 저장이 실패해도(저장 공간 부족 등) 게임은 그대로 이어진다.
 */
@Singleton
class MissionEventCollector @Inject constructor(
    private val gameEventBus: GameEventBus,
    private val recordGameEvent: RecordGameEventUseCase,
) {
    private var job: Job? = null

    /** 여러 번 불러도 한 번만 듣는다. 결정: UNDISPATCHED 로 바로 구독해 앱 시작 직후의 이벤트도 놓치지 않는다. */
    @Synchronized
    fun start(scope: CoroutineScope) {
        if (job?.isActive == true) return
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            gameEventBus.events.collect { event ->
                if (!MissionProgressTracker.counts(event)) return@collect
                try {
                    // 막 다 한 미션 → 미션 완료 소리(SoundEffectsListener).
                    repeat(recordGameEvent(event).size) { gameEventBus.send(GameEvent.MissionCompleted) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 무시: 미션 진행은 덤이다.
                }
            }
        }
    }
}
