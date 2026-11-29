package com.dinohatchery.domain.affection

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.AffectionSource
import com.dinohatchery.domain.usecase.GrantPlayAffectionUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 명세 16-2 "함께 놀기": [GameEventBus] 를 듣고 함께 한 공룡의 호감도를 올린다. 앱이 켜질 때 한 번 [start] 한다(DinoHatcheryApp).
 * 러닝·운석·탐험 코드에는 호감도 코드가 없다 — 그쪽은 RunFinished·MeteorFinished·ExpeditionClaimed 만 보낸다(16-6).
 * 저장이 실패해도(저장 공간 부족 등) 게임은 그대로 이어진다.
 */
@Singleton
class AffectionTracker @Inject constructor(
    private val gameEventBus: GameEventBus,
    private val grantPlayAffection: GrantPlayAffectionUseCase,
) {
    private var job: Job? = null

    /** 여러 번 불러도 한 번만 듣는다. UNDISPATCHED 로 바로 구독해 앱 시작 직후의 이벤트도 놓치지 않는다. */
    @Synchronized
    fun start(scope: CoroutineScope) {
        if (job?.isActive == true) return
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            gameEventBus.events.collect { event ->
                val play = playOf(event) ?: return@collect
                try {
                    grantPlayAffection(play.speciesIds, play.points, play.source)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 무시: 호감도는 덤이라 게임을 막지 않는다.
                }
            }
        }
    }

    internal data class Play(val speciesIds: List<String>, val points: Int, val source: AffectionSource)

    internal companion object {
        /** 함께 놀기 이벤트 → 누구에게 몇 점. 상관없는 이벤트면 null. */
        fun playOf(event: GameEvent): Play? = when (event) {
            is GameEvent.RunFinished ->
                event.speciesId?.let { Play(listOf(it), GameConfig.Affection.RUN_POINTS, AffectionSource.RUN) }
            is GameEvent.MeteorFinished ->
                event.speciesId?.let { Play(listOf(it), GameConfig.Affection.METEOR_POINTS, AffectionSource.METEOR) }
            is GameEvent.ExpeditionClaimed ->
                event.dinoIds.takeIf { it.isNotEmpty() }
                    ?.let { Play(it, GameConfig.Affection.EXPEDITION_POINTS, AffectionSource.EXPEDITION) }
            else -> null
        }
    }
}
