package com.dinohatchery.feature.dex

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.designsystem.ability.toSummaryUi
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Snack
import com.dinohatchery.domain.usecase.FeedSnackResult
import com.dinohatchery.domain.usecase.FeedSnackUseCase
import com.dinohatchery.domain.usecase.ObserveDexUseCase
import com.dinohatchery.domain.usecase.ObservePetCountUseCase
import com.dinohatchery.domain.usecase.PetDinosaurUseCase
import com.dinohatchery.domain.usecase.PetResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 2.2 공룡 상세 (FN-DOCK-002) + 16절 호감도(하트 게이지·쓰다듬기·간식 주기·상식 단계 공개).
 * 결정: 공룡 id 는 라우트에서 꺼내 assisted injection 으로 받는다. SavedStateHandle.toRoute 는 Bundle 이 필요해
 * JVM 단위 테스트가 안 되기 때문이다.
 *
 * 쓰다듬기·간식은 UseCase(한 트랜잭션)가 하고, 여기서는 결과를 팝업·짧은 연출로 바꾸기만 한다.
 * 하트 단계가 오르면 축하 팝업은 앱 전체의 AffectionCelebrationHost 가 띄운다(다이아는 UseCase 가 이미 지급).
 */
@HiltViewModel(assistedFactory = DexDetailViewModel.Factory::class)
class DexDetailViewModel @AssistedInject constructor(
    @Assisted private val speciesId: String,
    observeDex: ObserveDexUseCase,
    abilityCatalog: AbilityCatalogRepository,
    affectionRepository: AffectionRepository,
    observePetCount: ObservePetCountUseCase,
    itemRepository: ItemRepository,
    private val petDinosaur: PetDinosaurUseCase,
    private val feedSnack: FeedSnackUseCase,
    private val gameEventBus: GameEventBus,
) : ViewModel() {

    init {
        // FN-ECON-002 "도감에서 공룡 상세 3번 보기": 상세를 열 때마다 한 번(이 화면의 ViewModel 이 만들어질 때).
        gameEventBus.send(GameEvent.DexDetailViewed)
    }

    private data class ScreenState(
        val dialog: DexDetailDialog? = null,
        val reaction: DinoReaction? = null,
        val isBusy: Boolean = false,
    )

    private val screen = MutableStateFlow(ScreenState())
    private var nextReactionId = 0L

    private val _effects = Channel<DexDetailEffect>(Channel.BUFFERED)
    val effects: Flow<DexDetailEffect> = _effects.receiveAsFlow()

    // 상세를 보는 중에 부화해도(예: 자동 망치) 실루엣 → 컬러로 바로 바뀐다.
    // 명세 12-2 "미니게임 능력" 칸: 정적 json 이라 한 번만 읽는다. 못 읽으면 칸 없이 보여 준다.
    private val ability = flow { emit(runCatching { abilityCatalog.get(speciesId) }.getOrNull()?.toSummaryUi()) }

    private data class AffectionData(val affection: Affection?, val petsUsed: Int, val snacks: Map<Snack, Int>)

    /** 호감도를 못 읽어도 상세는 보인다(하트 1·오늘 0번). */
    private val affectionData: Flow<AffectionData> = combine(
        affectionRepository.affections.map { it[speciesId] }.onStart { emit(null) },
        observePetCount().onStart { emit(0) },
        itemRepository.items.map { it.toSnackCounts() }.onStart { emit(emptyMap()) },
    ) { affection, pets, snacks -> AffectionData(affection, pets, snacks) }
        .catch { emit(AffectionData(null, 0, emptyMap())) }

    val uiState: StateFlow<DexDetailUiState> = combine(observeDex(), ability, affectionData, screen) { dex, ability, data, s ->
        when (val state = dex.entry(speciesId).toDetailUiState(ability, data.affection, data.petsUsed, data.snacks)) {
            is DexDetailUiState.Discovered -> state.copy(dialog = s.dialog, reaction = s.reaction, isBusy = s.isBusy)
            else -> state
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DexDetailUiState.Loading,
        )

    fun onEvent(event: DexDetailUiEvent) {
        when (event) {
            DexDetailUiEvent.ImageTapped -> roar()
            DexDetailUiEvent.PetClicked -> pet()
            DexDetailUiEvent.FeedClicked -> openSnackPicker()
            is DexDetailUiEvent.SnackPicked -> feed(event.snack)
            DexDetailUiEvent.BuySnacksClicked -> {
                screen.update { it.copy(dialog = null) }
                viewModelScope.launch { _effects.send(DexDetailEffect.NavigateToShopSnacks) }
            }
            DexDetailUiEvent.DismissDialog -> screen.update { it.copy(dialog = null) }
        }
    }

    /** 울음소리는 SoundEffectsListener 가 낸다(효과음 OFF 면 안 남). 결정: 미획득 공룡은 울음소리도 비밀이다(시대만 공개). */
    private fun roar() {
        val state = uiState.value as? DexDetailUiState.Discovered ?: return
        gameEventBus.send(GameEvent.DinoTouched(state.species.id))
    }

    private fun pet() {
        val state = uiState.value as? DexDetailUiState.Discovered ?: return
        val s = screen.value
        if (s.isBusy || s.dialog != null) return // 연타·문지르기가 겹쳐도 한 번만.
        screen.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = runCatchingNotCancel { petDinosaur(state.species.id) }
            screen.update {
                when (result) {
                    is PetResult.Petted -> it.copy(isBusy = false, reaction = reaction(DinoReactionKind.PET, result.change.gained))
                    PetResult.LimitReached -> it.copy(isBusy = false, dialog = DexDetailDialog.PetLimit)
                    PetResult.NotOwned -> it.copy(isBusy = false)
                    null -> it.copy(isBusy = false, dialog = DexDetailDialog.Failed)
                }
            }
        }
    }

    private fun openSnackPicker() {
        val state = uiState.value as? DexDetailUiState.Discovered ?: return
        if (state.affection.isMaxed || screen.value.isBusy) return
        screen.update { it.copy(dialog = DexDetailDialog.SnackPicker) }
    }

    private fun feed(snack: Snack) {
        val state = uiState.value as? DexDetailUiState.Discovered ?: return
        if (screen.value.isBusy) return
        screen.update { it.copy(isBusy = true, dialog = null) }
        viewModelScope.launch {
            val result = runCatchingNotCancel { feedSnack(state.species.id, snack) }
            screen.update {
                when (result) {
                    is FeedSnackResult.Ate -> it.copy(isBusy = false, reaction = reaction(DinoReactionKind.EAT, result.change.gained))
                    is FeedSnackResult.Refused -> it.copy(
                        isBusy = false,
                        reaction = reaction(DinoReactionKind.REFUSE),
                        dialog = DexDetailDialog.SnackRefused(result.snack, result.favorite),
                    )
                    FeedSnackResult.NoSnack -> it.copy(isBusy = false, dialog = DexDetailDialog.NoSnack(snack))
                    FeedSnackResult.AlreadyMaxed, FeedSnackResult.NotOwned -> it.copy(isBusy = false)
                    null -> it.copy(isBusy = false, dialog = DexDetailDialog.Failed)
                }
            }
        }
    }

    private fun reaction(kind: DinoReactionKind, gained: Int = 0) = DinoReaction(id = ++nextReactionId, kind = kind, gained = gained)

    @AssistedFactory
    interface Factory {
        fun create(speciesId: String): DexDetailViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        fun Map<ItemType, Int>.toSnackCounts(): Map<Snack, Int> = Snack.entries.associateWith { this[it.item] ?: 0 }

        /** 저장 실패는 null(팝업으로 알린다). 취소(CancellationException)는 그대로 올린다. */
        suspend fun <T> runCatchingNotCancel(block: suspend () -> T): T? = try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}
