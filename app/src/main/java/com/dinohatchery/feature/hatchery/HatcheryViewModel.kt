package com.dinohatchery.feature.hatchery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.TutorialHintRepository
import com.dinohatchery.domain.logic.AutoHammerEngine
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.IncubatorProgress
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.PlaceEggResult
import com.dinohatchery.domain.model.SelectProfileResult
import com.dinohatchery.domain.model.TapOutcome
import com.dinohatchery.domain.model.TutorialHint
import com.dinohatchery.domain.usecase.HatchEggUseCase
import com.dinohatchery.domain.usecase.PlaceEggUseCase
import com.dinohatchery.domain.usecase.SaveHatchProgressUseCase
import com.dinohatchery.domain.usecase.SelectProfileUseCase
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.usecase.ScheduleHatchReadyNotificationUseCase
import com.dinohatchery.domain.usecase.ShouldAskNotificationPermissionUseCase
import com.dinohatchery.domain.usecase.TapEggUseCase
import com.dinohatchery.domain.usecase.TapResult
import com.dinohatchery.domain.usecase.TickAutoHammerUseCase
import com.dinohatchery.domain.usecase.UseBoostItemUseCase
import com.dinohatchery.domain.usecase.UseItemResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 1.0 알 부화장.
 *
 * 탭 흐름 (FN-MAIN-001, FN-SYS-001):
 * 탭 → [TapEggUseCase](속도 제한 + 1탭 차감, 메모리) → 화면 갱신·효과음·진동·연출
 *    → 마지막 탭 후 300ms 동안 탭이 없으면 저장 / ON_STOP·ViewModel 정리 시 즉시 저장.
 * 100% 가 되면 → 진행(0)을 저장 → [HatchEggUseCase] → 부화 결과 팝업 (FN-MAIN-002, 003).
 *
 * 가속 아이템 (FN-MAIN-004):
 * - 자동 망치: 화면이 켜져 있는 동안 0.2초마다 [TickAutoHammerUseCase] 로 메모리에 반영하고 망치 연출을 한다.
 *   차감 수는 시작 시각부터 흐른 시간으로 정해지므로, 화면을 떠났다 돌아오면 첫 정산에서 오프라인 경과분이 한 번에 들어간다.
 *   자동 망치 탭만으로는 저장을 미루지 않는다(시각으로 다시 계산되므로 잃을 것이 없다). 끝나면 한 번 저장한다.
 * - 물약·부화 망치·자동 망치 켜기: 확인 팝업 → [UseBoostItemUseCase](메모리 진행과 함께 한 트랜잭션).
 *
 * 비즈니스 규칙은 전부 UseCase 에 있고, 여기서는 순서·타이밍과 화면 상태만 다룬다.
 */
@HiltViewModel
class HatcheryViewModel @Inject constructor(
    incubatorRepository: IncubatorRepository,
    private val eggRepository: EggRepository,
    itemRepository: ItemRepository,
    private val tapEgg: TapEggUseCase,
    private val tickAutoHammer: TickAutoHammerUseCase,
    private val saveHatchProgress: SaveHatchProgressUseCase,
    private val hatchEgg: HatchEggUseCase,
    private val placeEgg: PlaceEggUseCase,
    private val useBoostItem: UseBoostItemUseCase,
    private val selectProfile: SelectProfileUseCase,
    private val scheduleHatchReadyNotification: ScheduleHatchReadyNotificationUseCase,
    private val shouldAskNotificationPermission: ShouldAskNotificationPermissionUseCase,
    private val hapticManager: HapticManager,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
    private val gameEventBus: GameEventBus,
    private val tutorialHints: TutorialHintRepository,
) : ViewModel() {

    /**
     * 손가락 안내(D-322): 알을 한 번도 두드린 적이 없으면 알 위에 손가락을 보여 준다. 처음 두드리면 바로 숨기고 저장한다.
     * 저장한 값이 오기 전(앱을 켠 직후 아주 짧은 순간)에는 "이미 해냄" 으로 본다 → 해 본 아이에게 손가락이 깜빡이지 않는다.
     */
    private val eggHintDone = MutableStateFlow(true)

    /** 이 화면에서 이미 두드렸다 → 저장한 값이 늦게 와도 손가락을 다시 보이지 않는다. */
    private var eggTappedHere = false

    /** 저장된 "해냄" 값. null = 아직 읽는 중. 이미 저장돼 있으면 다시 쓰지 않는다. */
    private var eggHintSaved: Boolean? = null

    /**
     * FN-ECON-002 "알 200번 두드리기": 아이가 직접 두드려 줄어든 탭 수. 탭마다 보내지 않고 디바운스 저장·화면 멈춤·부화 때
     * 모아서 한 번에 보낸다(탭마다 DB 쓰기 금지). 자동 망치·물약·부화 망치는 세지 않는다.
     */
    private var unreportedTaps = 0

    /** 부화대 알 + 메모리 진행(사용자 탭·자동 망치). 디바운스 저장 전이라 DB 보다 앞서 있을 수 있다. */
    private data class EggMemory(
        val eggId: Long,
        val grade: EggGrade,
        val colorVariant: Int,
        val state: IncubatorProgress,
    )

    private val egg = MutableStateFlow<EggMemory?>(null)

    private data class ScreenState(
        val isLoaded: Boolean = false,
        val isEggSheetOpen: Boolean = false,
        val isHatching: Boolean = false,
        val hatchResult: HatchResult.Hatched? = null,
        val isHatchedDinoProfile: Boolean = false,
        /** 부화 처리에 실패한 알. 부화대 알이 이 알일 때만 "다시 두드려 주세요" 를 보여 준다. */
        val hatchFailedEggId: Long? = null,
        val dialog: HatcheryDialog? = null,
        val isUsingItem: Boolean = false,
    )

    private val screen = MutableStateFlow(ScreenState())

    /** 버튼을 눌렀을 때 읽는 최신 보유 수량. uiState 는 화면이 구독할 때만 흐르므로 따로 둔다. */
    private val items: StateFlow<Map<ItemType, Int>> = itemRepository.items
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = emptyMap())

    // 구독자가 없을 때(화면이 멈춤) 생긴 연출은 버린다 → 돌아왔을 때 지난 파티클이 몰아서 나오지 않는다.
    private val _effects = MutableSharedFlow<HatcheryEffect>(
        extraBufferCapacity = EFFECT_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effects: SharedFlow<HatcheryEffect> = _effects.asSharedFlow()

    private val _permissionRequests = Channel<Unit>(Channel.CONFLATED)

    /** 알림 권한 창을 띄워 달라는 요청 (FN-SYS-002). 한 번뿐인 요청이라 화면이 잠깐 멈춰 있어도 잃지 않게 Channel 로 보낸다. */
    val permissionRequests: Flow<Unit> = _permissionRequests.receiveAsFlow()

    val uiState: StateFlow<HatcheryUiState> = combine(
        egg,
        eggRepository.inventoryEggs,
        itemRepository.items,
        screen,
        eggHintDone,
    ) { memory, inventory, itemCounts, s, hintDone ->
        val eggUi = memory?.toUi()
        HatcheryUiState(
            showTapHint = !hintDone && eggUi != null && !eggUi.isAutoHammerActive && !eggUi.progress.isComplete &&
                !s.isHatching && s.hatchResult == null,
            isLoading = !s.isLoaded,
            incubatorEgg = eggUi,
            inventoryEggs = inventory,
            isEggSheetOpen = s.isEggSheetOpen,
            isHatching = s.isHatching,
            hatchResult = s.hatchResult,
            isHatchedDinoProfile = s.isHatchedDinoProfile,
            hatchFailed = eggUi != null && eggUi.eggId == s.hatchFailedEggId,
            items = itemCounts,
            dialog = s.dialog,
            isUsingItem = s.isUsingItem,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HatcheryUiState(),
    )

    private var saveJob: Job? = null
    private var tickerJob: Job? = null
    private var isScreenStarted = false

    init {
        viewModelScope.launch {
            incubatorRepository.incubator.collect(::onIncubatorChanged)
        }
        viewModelScope.launch {
            tutorialHints.done.collect { done ->
                val saved = TutorialHint.EGG_TAP in done
                eggHintSaved = saved
                eggHintDone.value = saved || eggTappedHere
            }
        }
    }

    fun onEvent(event: HatcheryUiEvent) {
        when (event) {
            is HatcheryUiEvent.EggTapped -> onEggTapped(event.x, event.y)
            HatcheryUiEvent.OpenEggSheet -> screen.update { it.copy(isEggSheetOpen = true) }
            HatcheryUiEvent.DismissEggSheet -> screen.update { it.copy(isEggSheetOpen = false) }
            is HatcheryUiEvent.PlaceEgg -> onPlaceEgg(event.eggId)
            HatcheryUiEvent.DismissHatchResult -> {
                if (screen.value.hatchResult != null) gameEventBus.send(GameEvent.HatchRevealClosed)
                screen.update { it.copy(hatchResult = null, isHatchedDinoProfile = false) }
            }
            HatcheryUiEvent.UseHatchedAsProfile -> onUseHatchedAsProfile()
            is HatcheryUiEvent.ItemClicked -> onItemClicked(event.type)
            HatcheryUiEvent.ConfirmUseItem -> onConfirmUseItem()
            HatcheryUiEvent.DismissDialog -> screen.update { it.copy(dialog = null) }
            HatcheryUiEvent.ScreenStarted -> {
                isScreenStarted = true
                updateTicker()
            }
            HatcheryUiEvent.ScreenStopped -> {
                isScreenStarted = false
                updateTicker()
                flushProgress()
                rescheduleHatchNotification()
            }
        }
    }

    private suspend fun onIncubatorChanged(incubator: Incubator) {
        val snapshot = incubator.progressSnapshot()
        val eggId = incubator.eggId
        val grade = incubator.grade
        val current = egg.value
        egg.value = when {
            snapshot == null || eggId == null || grade == null -> null

            // 같은 알: 메모리가 DB 보다 앞서 있을 수 있으니 정산 시각을 맞춰 더 많이 깬 쪽을 따른다.
            current?.eggId == eggId && current.state.progress.totalTaps == snapshot.progress.totalTaps ->
                current.copy(state = AutoHammerEngine.merge(current.state, snapshot))

            else -> {
                // 새로 불러온 알: 앱이 꺼져 있던 동안의 자동 망치 탭을 바로 반영해서 보여 준다(오프라인 정산).
                val settled = tickAutoHammer(snapshot)?.after ?: snapshot
                EggMemory(
                    eggId = eggId,
                    grade = grade,
                    colorVariant = eggRepository.get(eggId)?.colorVariant ?: 0,
                    state = settled,
                ).also { if (settled != snapshot) persistProgress(it) }
            }
        }
        screen.update { it.copy(isLoaded = true) }
        updateTicker()

        // 결정: 100% 인데 부화 처리 전에 앱이 꺼졌던 알은 다시 열었을 때 이어서 부화한다(D-052).
        // 이미 100% 로 보고 있던 같은 알이면 저절로 다시 시작하지 않는다(D-112): 부화 중에 저장한 진행(0)이
        // 실패 뒤에 늦게 흘러와도 재시도가 생기지 않는다. 다시 시도는 아이가 알을 두드릴 때만.
        val now = egg.value ?: return
        val wasComplete = current != null && current.eggId == now.eggId && current.state.progress.isComplete
        if (now.state.progress.isComplete && !wasComplete) startHatch(now.eggId)
    }

    private fun onEggTapped(x: Float, y: Float) {
        val current = egg.value ?: return
        val s = screen.value
        // 결과 팝업이 떠 있는 동안(부화대가 비워지기 직전 포함)과 아이템을 쓰는 동안의 탭은 무시한다.
        if (s.isHatching || s.hatchResult != null || s.isUsingItem) return
        when (val result = tapEgg(current.state.progress)) {
            TapResult.RateLimited -> Unit // 아무 반응도 하지 않는다.
            // 결정(D-112): 다 깬 알을 두드리면 부화를 다시 시도한다 → 부화 처리가 실패해도 100% 에서 멈추지 않는다.
            TapResult.AlreadyComplete -> startHatch(current.eggId)
            is TapResult.Applied -> {
                val outcome = result.outcome
                egg.value = current.copy(state = current.state.copy(progress = outcome.after))
                unreportedTaps += outcome.appliedTaps
                markEggHintDone()
                playTapFeedback(outcome, x, y)
                if (outcome.hatched) startHatch(current.eggId) else scheduleSave()
            }
        }
    }

    /** 손가락 안내(D-322): 처음 두드린 순간 숨기고 한 번만 저장한다. 저장에 실패해도 이번에는 숨긴 채로 둔다. */
    private fun markEggHintDone() {
        if (eggTappedHere) return
        eggTappedHere = true
        eggHintDone.value = true
        if (eggHintSaved == true) return
        applicationScope.launch {
            runCatching { tutorialHints.markDone(TutorialHint.EGG_TAP) }
        }
    }

    private fun playTapFeedback(outcome: TapOutcome, x: Float, y: Float) {
        val strong = outcome.crackStageChanged || outcome.hatched
        gameEventBus.send(GameEvent.EggHit(byAutoHammer = false, newCrackStage = outcome.newCrackStage()))
        hapticManager.perform(if (strong) HapticType.CRACK else HapticType.TAP)
        _effects.tryEmit(HatcheryEffect.TapAccepted(x = x, y = y, strong = strong))
    }

    // ─── 자동 망치 (FN-MAIN-004) ───

    /** 화면이 켜져 있고 자동 망치가 작동 중일 때만 0.2초 박자로 정산한다. 시작하자마자 한 번(오프라인 경과분) 정산한다. */
    private fun updateTicker() {
        val shouldRun = isScreenStarted && egg.value?.state?.autoHammer != null
        if (!shouldRun) {
            tickerJob?.cancel()
            tickerJob = null
            return
        }
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (true) {
                onAutoHammerTick()
                if (egg.value?.state?.autoHammer == null) break
                delay(GameConfig.Accelerator.AUTO_HAMMER_TICK_MILLIS)
            }
        }
    }

    private fun onAutoHammerTick() {
        val current = egg.value ?: return
        val s = screen.value
        // 부화 중·아이템 사용 중에는 건너뛴다. 차감 수는 시각으로 정해지므로 다음 박자에 몰아서 들어간다.
        if (s.isHatching || s.hatchResult != null || s.isUsingItem) return
        val tick = tickAutoHammer(current.state) ?: return
        egg.value = current.copy(state = tick.after)
        val outcome = tick.outcome
        if (outcome.appliedTaps > 0) {
            // 결정: 자동 망치 진동은 균열이 바뀌는 순간만(초당 5번 진동은 시끄럽다). 소리는 SoundEffectsListener 가 작게·간격을 두고 낸다.
            val strong = outcome.crackStageChanged || outcome.hatched
            gameEventBus.send(GameEvent.EggHit(byAutoHammer = true, newCrackStage = outcome.newCrackStage()))
            if (strong) hapticManager.perform(HapticType.CRACK)
            _effects.tryEmit(HatcheryEffect.AutoHammerHit(strong = strong))
        }
        when {
            outcome.hatched -> startHatch(current.eggId)
            tick.finished -> persistProgress()
        }
    }

    // ─── 가속 아이템 (FN-MAIN-004) ───

    private fun onItemClicked(type: ItemType) {
        if (type.isSnack) return // 간식은 부화장 슬롯에 없다(16절).
        val current = egg.value ?: return
        val s = screen.value
        if (s.isHatching || s.hatchResult != null || s.isUsingItem || s.dialog != null) return
        if (current.state.progress.isComplete) return
        // 작동 중인 자동 망치는 다시 쓸 수 없다(버튼에 남은 초가 보인다).
        if (type == ItemType.AUTO_HAMMER && current.state.autoHammer != null) return
        val dialog = if ((items.value[type] ?: 0) > 0) {
            HatcheryDialog.ConfirmUseItem(type)
        } else {
            HatcheryDialog.NoItem(type)
        }
        screen.update { it.copy(dialog = dialog) }
    }

    private fun onConfirmUseItem() {
        val s = screen.value
        val confirm = s.dialog as? HatcheryDialog.ConfirmUseItem ?: return
        if (s.isUsingItem) return // [쓸래요] 연타 → 한 번만 쓴다.
        val current = egg.value
        if (current == null || s.isHatching) {
            screen.update { it.copy(dialog = null) }
            return
        }
        // 메모리 진행은 UseCase 가 같은 트랜잭션에서 함께 저장하므로 디바운스 저장은 필요 없다.
        saveJob?.cancel()
        screen.update { it.copy(dialog = null, isUsingItem = true) }
        viewModelScope.launch {
            val result = runCatching { useBoostItem(confirm.type, current.eggId, current.state) }.getOrNull()
            screen.update { it.copy(isUsingItem = false) }
            when (result) {
                is UseItemResult.Used -> onItemUsed(current.eggId, result)
                UseItemResult.NotEnough -> screen.update { it.copy(dialog = HatcheryDialog.NoItem(confirm.type)) }
                null -> {
                    screen.update { it.copy(dialog = HatcheryDialog.UseFailed) }
                    scheduleSave() // 트랜잭션이 되돌려졌으니 메모리 탭은 다시 저장한다.
                }
                // 이미 작동 중·다 깬 알·알이 바뀜: 합친 진행이 DB 에 저장됐고 부화대 흐름이 화면을 맞춰 준다.
                UseItemResult.AutoHammerAlreadyActive, UseItemResult.AlreadyComplete, UseItemResult.NoEgg -> Unit
            }
        }
    }

    private fun onItemUsed(eggId: Long, result: UseItemResult.Used) {
        val current = egg.value?.takeIf { it.eggId == eggId } ?: return
        val merged = AutoHammerEngine.merge(current.state, result.progress)
        egg.value = current.copy(state = merged)
        gameEventBus.send(GameEvent.BoostItemUsed(result.type))
        when (result.type) {
            ItemType.AUTO_HAMMER -> {
                _effects.tryEmit(HatcheryEffect.AutoHammerHit(strong = false))
                updateTicker()
                scheduleHatchNotification(eggId, merged)
                askNotificationPermissionIfNeeded()
            }
            ItemType.POTION, ItemType.HATCH_HAMMER, ItemType.SNACK_LEAF, ItemType.SNACK_MEAT, ItemType.SNACK_FRUIT -> {
                hapticManager.perform(HapticType.CRACK)
                _effects.tryEmit(HatcheryEffect.BoostApplied)
                // 자동 망치가 작동 중이면 더 일찍 깨지므로 알림 시각을 당긴다.
                if (merged.autoHammer != null) scheduleHatchNotification(eggId, merged)
            }
        }
        // DB 변경이 먼저 흘러와 이미 100% 를 봤다면 거기서 부화를 시작했다.
        if (merged.progress.isComplete && !current.state.progress.isComplete) startHatch(eggId)
    }

    /** FN-SYS-002: 처음 알림이 필요한 순간(자동 망치 사용)에 한 번만 권한을 묻는다. */
    private fun askNotificationPermissionIfNeeded() {
        viewModelScope.launch {
            if (runCatching { shouldAskNotificationPermission() }.getOrDefault(false)) {
                _permissionRequests.send(Unit)
            }
        }
    }

    private fun rescheduleHatchNotification() {
        val current = egg.value ?: return
        if (current.state.autoHammer != null) scheduleHatchNotification(current.eggId, current.state)
    }

    private fun scheduleHatchNotification(eggId: Long, state: IncubatorProgress) {
        // 화면을 떠나도 취소되지 않게 앱 스코프에서 예약한다. 알림 예약 실패로 게임을 멈추지 않는다.
        applicationScope.launch { runCatching { scheduleHatchReadyNotification(eggId, state) } }
    }

    // ─── 저장 ───

    /** 300ms 디바운스: 탭이 이어지는 동안은 미루고, 멈추면 한 번 저장한다. */
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(GameConfig.Save.TAP_DEBOUNCE_MILLIS)
            persistProgress()
            reportTaps()
        }
    }

    private fun flushProgress() {
        saveJob?.cancel()
        saveJob = null
        persistProgress()
        reportTaps()
    }

    private fun reportTaps() {
        val count = unreportedTaps
        if (count <= 0) return
        unreportedTaps = 0
        gameEventBus.send(GameEvent.EggTapped(count))
    }

    /**
     * 결정: 저장은 앱 스코프에서 한다 → 화면을 떠나거나 ViewModel 이 정리돼도 쓰기가 취소되지 않는다.
     * 같은 값을 여러 번 저장해도 SaveHatchProgressUseCase 가 "더 깬 쪽" 만 쓰므로 안전하다.
     */
    private fun persistProgress(memory: EggMemory? = egg.value) {
        val target = memory ?: return
        applicationScope.launch {
            // 저장 실패(저장 공간 부족 등)로 앱을 멈추지 않는다. 다음 디바운스/ON_STOP 에 다시 저장된다.
            runCatching { saveHatchProgress(target.eggId, target.state) }
        }
    }

    // ─── 부화 ───

    /**
     * 부화 처리. 한 번에 하나만 돈다.
     * 결정(D-112): 실패하면(저장·카탈로그 오류 등) 알은 100% 로 남고 "한 번 더 두드려 주세요" 안내를 띄운다.
     * 자동으로 되풀이하지 않는다 → 고장이 계속돼도 끝없이 재시도하지 않고, 아이가 두드릴 때마다 한 번씩만 다시 한다.
     */
    private fun startHatch(eggId: Long) {
        if (screen.value.isHatching) return
        saveJob?.cancel()
        reportTaps()
        screen.update { it.copy(isHatching = true, isEggSheetOpen = false, hatchFailedEggId = null, dialog = null) }
        viewModelScope.launch {
            val result = runCatching {
                // HatchEggUseCase 는 DB 의 남은 탭이 0 일 때만 부화시키므로 메모리 진행을 먼저 저장한다.
                saveHatchProgress(eggId, 0)
                hatchEgg(eggId)
            }.getOrNull()
            val hatched = result as? HatchResult.Hatched
            if (hatched != null) {
                gameEventBus.send(GameEvent.HatchRevealed(hatched.species.grade, hatched.species.id, hatched.isNew))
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

    /** 실패해도(저장 오류) 버튼이 그대로 남아 다시 누를 수 있고, 프로필 화면에서도 고를 수 있다. */
    private fun onUseHatchedAsProfile() {
        val result = screen.value.hatchResult?.takeIf { it.isNew } ?: return
        viewModelScope.launch {
            val selected = runCatching { selectProfile(result.species.id) }.getOrNull() == SelectProfileResult.SELECTED
            // 저장하는 사이 팝업을 닫았거나 다음 알이 부화했으면 표시하지 않는다.
            if (selected) screen.update { if (it.hatchResult === result) it.copy(isHatchedDinoProfile = true) else it }
        }
    }

    private fun onPlaceEgg(eggId: Long) {
        if (egg.value != null || screen.value.isHatching) return
        viewModelScope.launch {
            if (placeEgg(eggId) == PlaceEggResult.PLACED) {
                gameEventBus.send(GameEvent.EggPlaced)
                screen.update { it.copy(isEggSheetOpen = false) }
            }
        }
    }

    override fun onCleared() {
        flushProgress()
    }

    private fun EggMemory.toUi(): IncubatorEggUi = IncubatorEggUi(
        eggId = eggId,
        grade = grade,
        colorVariant = colorVariant,
        progress = state.progress,
        autoHammerSecondsLeft = state.autoHammer?.let { AutoHammerEngine.secondsLeft(it, state.settledAt) },
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val EFFECT_BUFFER = 16
    }
}
