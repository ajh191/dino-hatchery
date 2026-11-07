package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.domain.logic.HatchingEngine
import com.dinohatchery.domain.logic.TapRateLimiter
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.TapOutcome
import javax.inject.Inject

/** 알 탭 한 번의 결과. */
sealed interface TapResult {
    /** 1초 10회 제한에 걸려 무시됨. 화면은 아무 반응도 하지 않는다. */
    data object RateLimited : TapResult

    /** 이미 100% 라 무시됨(부화 진행 중). */
    data object AlreadyComplete : TapResult

    data class Applied(val outcome: TapOutcome) : TapResult
}

/**
 * 알 탭 1회 처리 (FN-MAIN-001): 속도 제한 확인 → 1탭 차감.
 *
 * 결정: DB 에 쓰지 않는 메모리 계산이다. 저장은 화면이 300ms 디바운스·ON_STOP 에
 * [SaveHatchProgressUseCase] 로 한다(FN-SYS-001: 탭마다 DB 쓰기 금지).
 *
 * 결정: 속도 제한 창(최근 탭 시각)을 들고 있는 상태 있는 UseCase 라 @Singleton 이 아니다.
 * Hilt 가 주입할 때마다 새로 만들어지므로 ViewModel 하나가 인스턴스 하나를 가진다.
 */
class TapEggUseCase @Inject constructor(
    private val clock: Clock,
) {
    private val rateLimiter = TapRateLimiter()

    operator fun invoke(progress: HatchProgress): TapResult {
        // 다 깬 알을 두드린 것은 제한 횟수를 쓰지 않는다.
        if (progress.isComplete) return TapResult.AlreadyComplete
        if (!rateLimiter.tryAcquire(clock.elapsedRealtimeMillis())) return TapResult.RateLimited
        return TapResult.Applied(HatchingEngine.applyTaps(progress, GameConfig.Egg.TAPS_PER_TOUCH))
    }
}
