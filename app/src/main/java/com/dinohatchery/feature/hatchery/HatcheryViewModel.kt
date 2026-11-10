package com.dinohatchery.feature.hatchery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundEffect
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.PlaceEggResult
import com.dinohatchery.domain.model.TapOutcome
import com.dinohatchery.domain.usecase.HatchEggUseCase
import com.dinohatchery.domain.usecase.PlaceEggUseCase
import com.dinohatchery.domain.usecase.SaveHatchProgressUseCase
import com.dinohatchery.domain.usecase.TapEggUseCase
import com.dinohatchery.domain.usecase.TapResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.min

/**
 * 1.0 알 부화장.
 *
 * 탭 흐름 (FN-MAIN-001, FN-SYS-001):
 * 탭 → [TapEggUseCase](속도 제한 + 1탭 차감, 메모리) → 화면 갱신·효과음·진동·연출
 *    → 마지막 탭 후 300ms 동안 탭이 없으면 저장 / ON_STOP·ViewModel 정리 시 즉시 저장.
 * 100% 가 되면 → 진행(0)을 저장 → [HatchEggUseCase] → 부화 결과 팝업 (FN-MAIN-002, 003).
 *
 * 비즈니스 규칙은 전부 UseCase 에 있고, 여기서는 순서·타이밍과 화면 상태만 다룬다.
 */
@HiltViewModel
class HatcheryViewModel @Inject constructor(
    incubatorRepository: IncubatorRepository,
    private val eggRepository: EggRepository,
    private val tapEgg: TapEggUseCase,
    private val saveHatchProgress: SaveHatchProgressUseCase,
    private val hatchEgg: HatchEggUseCase,
    private val placeEgg: PlaceEggUseCase,
    private val soundManager: SoundManager,
    private val hapticManager: HapticManager,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    /** 부화대 알 + 메모리 탭 진행. 디바운스 저장 전이라 DB 보다 앞서 있을 수 있다. */
    private val incubatorEgg = MutableStateFlow<IncubatorEggUi?>(null)

    private data class ScreenState(
        val isLoaded: Boolean = false,
        val isEggSheetOpen: Boolean = false,
        val isHatching: Boolean = false,
        val hatchResult: HatchResult.Hatched? = null,
        /** 부화 처리에 실패한 알. 부화대 알이 이 알일 때만 "다시 두드려 주세요" 를 보여 준다. */
        val hatchFailedEggId: Long? = null,
    )

    private val screen = MutableStateFlow(ScreenState())

    // 구독자가 없을 때(화면이 멈춤) 생긴 연출은 버린다 → 돌아왔을 때 지난 파티클이 몰아서 나오지 않는다.
    private val _effects = MutableSharedFlow<HatcheryEffect>(
        extraBufferCapacity = EFFECT_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effects: SharedFlow<HatcheryEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<HatcheryUiState> = combine(
        incubatorEgg,
        eggRepository.inventoryEggs,
        screen,
    ) { egg, inventory, s ->
        HatcheryUiState(
            isLoading = !s.isLoaded,
            incubatorEgg = egg,
            inventoryEggs = inventory,
            isEggSheetOpen = s.isEggSheetOpen,
            isHatching = s.isHatching,
            hatchResult = s.hatchResult,
            hatchFailed = egg != null && egg.eggId == s.hatchFailedEggId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HatcheryUiState(),
    )

    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            incubatorRepository.incubator.collect(::onIncubatorChanged)
        }
    }

    fun onEvent(event: HatcheryUiEvent) {
        when (event) {
            is HatcheryUiEvent.EggTapped -> onEggTapped(event.x, event.y)
            HatcheryUiEvent.OpenEggSheet -> screen.update { it.copy(isEggSheetOpen = true) }
            HatcheryUiEvent.DismissEggSheet -> screen.update { it.copy(isEggSheetOpen = false) }
            is HatcheryUiEvent.PlaceEgg -> onPlaceEgg(event.eggId)
            HatcheryUiEvent.DismissHatchResult -> screen.update { it.copy(hatchResult = null) }
            HatcheryUiEvent.ScreenStopped -> flushProgress()
        }
    }

    private suspend fun onIncubatorChanged(incubator: Incubator) {
        val eggId = incubator.eggId
        val grade = incubator.grade
        val current = incubatorEgg.value
        incubatorEgg.value = if (eggId == null || grade == null || incubator.totalTaps <= 0) {
            null
        } else {
            val dbRemaining = incubator.remainingTaps.coerceIn(0, incubator.totalTaps)
            if (current?.eggId == eggId) {
                // 같은 알: 메모리가 DB 보다 앞서 있을 수 있으니 더 많이 깬 쪽을 따른다.
                current.copy(progress = current.progress.copy(remainingTaps = min(current.remainingTaps, dbRemaining)))
            } else {
                IncubatorEggUi(
                    eggId = eggId,
                    grade = grade,
                    colorVariant = eggRepository.get(eggId)?.colorVariant ?: 0,
                    progress = HatchProgress(totalTaps = incubator.totalTaps, remainingTaps = dbRemaining),
                )
            }
        }
        screen.update { it.copy(isLoaded = true) }

        // 결정: 100% 인데 부화 처리 전에 앱이 꺼졌던 알은 다시 열었을 때 이어서 부화한다(D-052).
        // 이미 100% 로 보고 있던 같은 알이면 저절로 다시 시작하지 않는다(D-112): 부화 중에 저장한 진행(0)이
        // 실패 뒤에 늦게 흘러와도 재시도가 생기지 않는다. 다시 시도는 아이가 알을 두드릴 때만.
        val egg = incubatorEgg.value ?: return
        val wasComplete = current != null && current.eggId == egg.eggId && current.progress.isComplete
        if (egg.progress.isComplete && !wasComplete) startHatch(egg.eggId)
    }

    private fun onEggTapped(x: Float, y: Float) {
        val egg = incubatorEgg.value ?: return
        val s = screen.value
        // 결과 팝업이 떠 있는 동안(부화대가 비워지기 직전 포함)의 탭은 무시한다.
        if (s.isHatching || s.hatchResult != null) return
        when (val result = tapEgg(egg.progress)) {
            TapResult.RateLimited -> Unit // 아무 반응도 하지 않는다.
            // 결정(D-112): 다 깬 알을 두드리면 부화를 다시 시도한다 → 부화 처리가 실패해도 100% 에서 멈추지 않는다.
            TapResult.AlreadyComplete -> startHatch(egg.eggId)
            is TapResult.Applied -> {
                val outcome = result.outcome
                incubatorEgg.value = egg.copy(progress = outcome.after)
                playTapFeedback(outcome, x, y)
                if (outcome.hatched) startHatch(egg.eggId) else scheduleSave()
            }
        }
    }

    private fun playTapFeedback(outcome: TapOutcome, x: Float, y: Float) {
        val strong = outcome.crackStageChanged || outcome.hatched
        soundManager.play(if (strong) SoundEffect.Crack else SoundEffect.Tap)
        hapticManager.perform(if (strong) HapticType.CRACK else HapticType.TAP)
        _effects.tryEmit(HatcheryEffect.TapAccepted(x = x, y = y, strong = strong))
    }

    /** 300ms 디바운스: 탭이 이어지는 동안은 미루고, 멈추면 한 번 저장한다. */
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(GameConfig.Save.TAP_DEBOUNCE_MILLIS)
            persistProgress()
        }
    }

    private fun flushProgress() {
        saveJob?.cancel()
        saveJob = null
        persistProgress()
    }

    /**
     * 결정: 저장은 앱 스코프에서 한다 → 화면을 떠나거나 ViewModel 이 정리돼도 쓰기가 취소되지 않는다.
     * 같은 값을 여러 번 저장해도 SaveHatchProgressUseCase 가 "줄어들 때만" 쓰므로 안전하다.
     */
    private fun persistProgress() {
        val egg = incubatorEgg.value ?: return
        applicationScope.launch {
            // 저장 실패(저장 공간 부족 등)로 앱을 멈추지 않는다. 다음 디바운스/ON_STOP 에 다시 저장된다.
            runCatching { saveHatchProgress(egg.eggId, egg.remainingTaps) }
        }
    }

    /**
     * 부화 처리. 한 번에 하나만 돈다.
     * 결정(D-112): 실패하면(저장·카탈로그 오류 등) 알은 100% 로 남고 "한 번 더 두드려 주세요" 안내를 띄운다.
     * 자동으로 되풀이하지 않는다 → 고장이 계속돼도 끝없이 재시도하지 않고, 아이가 두드릴 때마다 한 번씩만 다시 한다.
     */
    private fun startHatch(eggId: Long) {
        if (screen.value.isHatching) return
        saveJob?.cancel()
        screen.update { it.copy(isHatching = true, isEggSheetOpen = false, hatchFailedEggId = null) }
        viewModelScope.launch {
            val result = runCatching {
                // HatchEggUseCase 는 DB 의 남은 탭이 0 일 때만 부화시키므로 메모리 진행을 먼저 저장한다.
                saveHatchProgress(eggId, 0)
                hatchEgg(eggId)
            }.getOrNull()
            val hatched = result as? HatchResult.Hatched
            if (hatched != null) {
                soundManager.play(SoundEffect.Hatch)
                hapticManager.perform(HapticType.HATCH)
            }
            screen.update {
                it.copy(
                    isHatching = false,
                    // 늦게 끝난 시도가 이미 떠 있는 결과 팝업을 지우지 않는다.
                    hatchResult = hatched ?: it.hatchResult,
                    // NoEgg(이미 부화했거나 다른 알로 바뀜)는 부화대 흐름이 곧 바른 상태로 바꿔 주므로 실패로 보지 않는다.
                    hatchFailedEggId = if (hatched == null && result != HatchResult.NoEgg) eggId else null,
                )
            }
        }
    }

    private fun onPlaceEgg(eggId: Long) {
        if (incubatorEgg.value != null || screen.value.isHatching) return
        viewModelScope.launch {
            if (placeEgg(eggId) == PlaceEggResult.PLACED) {
                screen.update { it.copy(isEggSheetOpen = false) }
            }
        }
    }

    override fun onCleared() {
        flushProgress()
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val EFFECT_BUFFER = 16
    }
}
