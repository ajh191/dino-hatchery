package com.dinohatchery.domain.mission

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [FN-ECON-002] 게임에서 일어난 일. 기능 코드(부화·러닝·운석·퀴즈·탐험·도감·능력)는 이것만 보내고,
 * 미션 진행은 [MissionProgressTracker] 가 이벤트로 센다(기능 코드 안에 미션 로직을 넣지 않는다).
 */
sealed interface GameEvent {
    /** 알이 부화했다. */
    data object EggHatched : GameEvent

    /** 아이가 알을 [count] 번 두드렸다(디바운스 저장 때 모아서 보낸다 — 탭마다 DB 쓰기 금지). */
    data class EggTapped(val count: Int) : GameEvent

    /** 러닝 한 판이 끝났다. [distanceMeters] 는 실제로 달린 거리(보상 배율 없음). */
    data class RunFinished(val distanceMeters: Int, val coins: Int) : GameEvent

    /** 운석 부수기 한 판이 끝났다. */
    data class MeteorFinished(val success: Boolean) : GameEvent

    /** 오늘의 퀴즈 한 문제를 풀었다. */
    data class QuizAnswered(val correct: Boolean) : GameEvent

    /** 탐험대를 보냈다. */
    data object ExpeditionStarted : GameEvent

    /** 도감에서 공룡 상세를 열었다. */
    data object DexDetailViewed : GameEvent

    /** 러닝에서 액티브 능력을 썼다. */
    data object AbilityUsed : GameEvent
}

/**
 * 게임 이벤트 통로 (앱 전체에 하나). 보내는 쪽은 기다리지 않는다(버퍼에 넣고 바로 돌아간다).
 *
 * 결정(D-234): 받는 쪽(MissionEventCollector)은 앱이 켜질 때(DinoHatcheryApp) 구독을 시작한다.
 * 구독자가 없을 때 보낸 이벤트는 버린다(SharedFlow) — 미션 진행은 덤이라 게임을 막지 않는다.
 */
@Singleton
class GameEventBus @Inject constructor() {
    private val _events = MutableSharedFlow<GameEvent>(
        extraBufferCapacity = BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    fun send(event: GameEvent) {
        _events.tryEmit(event)
    }

    private companion object {
        const val BUFFER = 64
    }
}
