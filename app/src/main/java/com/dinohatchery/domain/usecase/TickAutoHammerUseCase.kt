package com.dinohatchery.domain.usecase

import com.dinohatchery.core.time.Clock
import com.dinohatchery.domain.logic.AutoHammerEngine
import com.dinohatchery.domain.model.IncubatorProgress
import com.dinohatchery.domain.model.TapOutcome
import javax.inject.Inject

/** 자동 망치 정산 한 번의 결과. [outcome] 으로 균열·부화 연출을 판단한다. */
data class AutoHammerTick(
    val after: IncubatorProgress,
    val outcome: TapOutcome,
    /** 이번 정산에서 자동 망치가 끝났다(지속시간이 지남). */
    val finished: Boolean,
)

/**
 * 화면 메모리의 진행에 지금까지의 자동 망치 탭을 반영한다 (FN-MAIN-004).
 * 화면이 켜져 있는 동안 0.2초마다(초당 5탭 연출), 그리고 다시 들어왔을 때(오프라인 경과분) 부른다.
 * 계산은 [AutoHammerEngine] 이 시각만으로 하므로 부르는 간격과 상관없이 결과가 같다.
 * DB 에 쓰지 않는 메모리 계산이다(저장은 [SaveHatchProgressUseCase]).
 */
class TickAutoHammerUseCase @Inject constructor(
    private val clock: Clock,
) {
    /** 바뀐 것이 없으면(자동 망치가 꺼져 있음) null. */
    operator fun invoke(state: IncubatorProgress): AutoHammerTick? {
        if (state.autoHammer == null) return null
        val after = AutoHammerEngine.settle(state, clock.nowMillis())
        if (after == state) return null
        return AutoHammerTick(
            after = after,
            outcome = TapOutcome(before = state.progress, after = after.progress),
            finished = after.autoHammer == null,
        )
    }
}
