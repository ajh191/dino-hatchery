package com.dinohatchery.feature.affection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.AffectionChange
import com.dinohatchery.domain.model.DinosaurSpecies
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 하트 단계 상승 축하 한 번(16-3). 한 번에 여러 단계가 오르면 한 팝업에 모은다.
 * @param level 새 하트 단계(가장 높은 단계).
 * @param diamonds 받은 다이아(이미 지급됨).
 * @param newFacts 새로 열린 이야기(하트 3 → 상식 2, 하트 5 → 상식 3).
 */
data class AffectionCelebration(
    val id: Long,
    val speciesId: String,
    val name: String,
    val level: Int,
    val diamonds: Long,
    val newFacts: List<String>,
)

/**
 * 16-3 단계 상승 축하 팝업. 앱 어디서 오르든(쓰다듬기·간식·러닝·운석·탐험) [GameEvent.AffectionGained] 를 보고 줄을 세운다.
 * 다이아는 UseCase 가 이미 지급했다(자동 지급) → 여기서는 보여 주기만 한다.
 *
 * 결정(D-295):
 * - 미니게임 화면(러닝·운석)에 있는 동안에는 줄만 세우고([setHeld]) 나오면 띄운다 → 결과 팝업을 가리지 않는다.
 *   결과 팝업에는 "하트 3개가 됐어요!" 한 줄이 먼저 보인다.
 * - 쓰다듬기·간식은 공룡 반응 연출을 먼저 보도록 [GameConfig.Affection.CELEBRATION_DELAY_MILLIS] 뒤에 띄운다.
 * - 하나씩 띄우고 [확인] 을 누르면 다음 것을 띄운다. 앱을 다시 켜면 줄은 비어 있다(보상은 이미 받았다).
 */
@HiltViewModel
class AffectionCelebrationViewModel @Inject constructor(
    gameEventBus: GameEventBus,
    private val catalogRepository: DinosaurCatalogRepository,
) : ViewModel() {

    private val queue = MutableStateFlow<List<AffectionCelebration>>(emptyList())
    private val held = MutableStateFlow(false)
    private var nextId = 0L

    /** 지금 보여 줄 축하. 줄이 비었거나 미니게임 중이면 null. */
    val current: StateFlow<AffectionCelebration?> = combine(queue, held) { q, h -> if (h) null else q.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    init {
        viewModelScope.launch {
            gameEventBus.events.filterIsInstance<GameEvent.AffectionGained>().collect { event ->
                val celebrations = event.changes.filter { it.levelUps.isNotEmpty() }
                if (celebrations.isEmpty()) return@collect
                // 반응 연출(하트가 떠오름)을 먼저 보고 나서 팝업.
                launch {
                    delay(GameConfig.Affection.CELEBRATION_DELAY_MILLIS)
                    val catalog = loadCatalog()
                    val added = celebrations.map { it.toCelebration(catalog[it.speciesId]) }
                    queue.update { it + added }
                }
            }
        }
    }

    /** 미니게임 화면에 있는 동안 true. */
    fun setHeld(value: Boolean) {
        held.value = value
    }

    fun dismiss() {
        queue.update { it.drop(1) }
    }

    private suspend fun loadCatalog(): Map<String, DinosaurSpecies> = try {
        catalogRepository.getAll().associateBy { it.id }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyMap()
    }

    private fun AffectionChange.toCelebration(species: DinosaurSpecies?) = AffectionCelebration(
        id = ++nextId,
        speciesId = speciesId,
        name = species?.nameKo ?: speciesId,
        level = levelUps.maxOf { it.level },
        diamonds = diamonds,
        newFacts = levelUps.mapNotNull { up -> up.unlockedFactIndex?.let { species?.facts?.getOrNull(it) } },
    )
}
