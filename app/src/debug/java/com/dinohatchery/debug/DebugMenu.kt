package com.dinohatchery.debug

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ability.AbilityIcon
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.dino.DinoFrameBoundsSource
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.domain.logic.runner.sim.BalanceReport
import com.dinohatchery.domain.logic.runner.sim.RunnerBalanceSimulator
import com.dinohatchery.feature.minigame.runner.runnerCharacter
import androidx.compose.material3.Button
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusType
import com.dinohatchery.domain.ability.RunnerAbility
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.model.DinosaurSpecies
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import javax.inject.Inject
import com.dinohatchery.data.billing.FakeBillingRepository
import com.dinohatchery.domain.billing.PaidDiamondCoordinator

/**
 * 디버그 메뉴 (디버그 빌드에만 있다, 결정 D-223). 설정 화면 맨 아래 [디버그 메뉴] 로 들어간다.
 * 지금은 "공룡 러닝 능력 시험" 하나: 30종 중 아무 공룡이나 눌러 그 공룡(보유하지 않아도)으로 러닝 게임을 시작한다
 * → 명세 12-5 의 능력이 표대로 동작하는지 공룡을 바꿔 가며 확인한다. 릴리스 빌드는 src/release 의 빈 구현을 쓴다.
 */
object DebugMenu {
    const val ENABLED: Boolean = true
}

@Serializable
data object DebugMenuRoute

fun NavController.navigateToDebugMenu() {
    navigate(DebugMenuRoute) { launchSingleTop = true }
}

/** @param onPlayRunner 고른 공룡 id 로 러닝 게임을 연다. */
fun NavGraphBuilder.debugMenuScreen(
    onBackClick: () -> Unit,
    onPlayRunner: (speciesId: String) -> Unit,
    onPlayMeteor: (speciesId: String) -> Unit,
) {
    composable<DebugMenuRoute> {
        DebugMenuScreen(onBackClick = onBackClick, onPlayRunner = onPlayRunner, onPlayMeteor = onPlayMeteor)
    }
}

/** 설정 화면에 붙는 디버그 메뉴 입구. */
@Composable
fun DebugMenuEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = DinoDimens.MinTouchTarget)) {
        Text(stringResource(R.string.debug_menu_entry))
    }
}

/** 공룡 한 마리 + 그 능력. */
data class DebugDinoRow(val species: DinosaurSpecies, val abilities: DinoAbilities?)

@HiltViewModel
class DebugMenuViewModel @Inject constructor(
    private val dinosaurCatalog: DinosaurCatalogRepository,
    private val abilityCatalog: AbilityCatalogRepository,
    private val frameBounds: DinoFrameBoundsSource,
    private val billingSwitch: DebugBillingSwitch,
    private val paidDiamonds: PaidDiamondCoordinator,
) : ViewModel() {

    /** 결제 시험(결정 D-238): 가짜 결제 켜기 · 다음 결과 고르기 · 보류 완료 · 지급 전에 꺼진 구매 복구. */
    val useFakeBilling: StateFlow<Boolean> = billingSwitch.useFake
    private val _fakeMode = MutableStateFlow(billingSwitch.fake.mode)
    val fakeMode: StateFlow<FakeBillingRepository.Mode> = _fakeMode.asStateFlow()

    fun setUseFakeBilling(enabled: Boolean) {
        billingSwitch.useFake.value = enabled
    }

    fun nextFakeMode() {
        val modes = FakeBillingRepository.Mode.entries
        val next = modes[(modes.indexOf(billingSwitch.fake.mode) + 1) % modes.size]
        billingSwitch.fake.mode = next
        _fakeMode.value = next
    }

    fun completePending() = billingSwitch.fake.completePending()

    /** 결제는 됐는데 앱이 지급 전에 꺼진 것과 같은 구매를 만들고, 앱을 다시 켠 것처럼 복구를 돈다. */
    fun simulateUnnotifiedPurchase() {
        billingSwitch.fake.addUnnotified("dia_small")
        viewModelScope.launch { paidDiamonds.recover() }
    }
    /** 밸런스 시뮬레이터 결과 표(마크다운). null = 아직 안 돌림, "" = 도는 중. */
    private val _simulation = MutableStateFlow<String?>(null)
    val simulation: StateFlow<String?> = _simulation.asStateFlow()

    /** 결정(D-230): 30종 × 여러 판 자동 플레이라 수십 초 걸린다 → 백그라운드에서 돌리고 표만 보여 준다. */
    fun runSimulation() {
        if (_simulation.value == "") return
        _simulation.value = ""
        viewModelScope.launch {
            val names = dinosaurCatalog.getAll().associate { it.id to it.nameKo }
            val abilities = abilityCatalog.getAll()
            val report: BalanceReport = withContext(Dispatchers.Default) {
                RunnerBalanceSimulator(characterOf = { frameBounds.runnerCharacter(it) ?: RunnerCharacter.Fallback })
                    .simulateAll(abilities)
            }
            _simulation.value = report.table(names)
        }
    }

    val rows: StateFlow<List<DebugDinoRow>> = flow {
        val abilities = abilityCatalog.getAll()
        emit(dinosaurCatalog.getAll().map { DebugDinoRow(it, abilities[it.id]) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

@Composable
private fun DebugMenuScreen(
    onBackClick: () -> Unit,
    onPlayRunner: (String) -> Unit,
    onPlayMeteor: (String) -> Unit,
    viewModel: DebugMenuViewModel = hiltViewModel(),
) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    val simulation by viewModel.simulation.collectAsStateWithLifecycle()
    val useFake by viewModel.useFakeBilling.collectAsStateWithLifecycle()
    val fakeMode by viewModel.fakeMode.collectAsStateWithLifecycle()
    DebugMenuContent(
        billing = DebugBillingUi(
            useFake = useFake,
            mode = fakeMode.name,
            onUseFake = viewModel::setUseFakeBilling,
            onNextMode = viewModel::nextFakeMode,
            onCompletePending = viewModel::completePending,
            onUnnotified = viewModel::simulateUnnotifiedPurchase,
        ),
        rows = rows,
        onBackClick = onBackClick,
        onPlayRunner = onPlayRunner,
        onPlayMeteor = onPlayMeteor,
        simulation = simulation,
        onRunSimulation = viewModel::runSimulation,
    )
}

@Composable
private fun DebugMenuContent(
    rows: List<DebugDinoRow>,
    onBackClick: () -> Unit,
    onPlayRunner: (String) -> Unit,
    onPlayMeteor: (String) -> Unit = {},
    simulation: String? = null,
    onRunSimulation: () -> Unit = {},
    billing: DebugBillingUi? = null,
) {
    Scaffold(
        topBar = { DinoBackTopBar(title = stringResource(R.string.debug_menu_title), onBackClick = onBackClick) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            billing?.let { b -> item { DebugBillingCard(b) } }
            item {
                Text(stringResource(R.string.debug_sim_section), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.debug_sim_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onRunSimulation,
                    enabled = simulation != "",
                    modifier = Modifier.fillMaxWidth().heightIn(min = DinoDimens.MinTouchTarget).testTag(DEBUG_SIM_BUTTON_TAG),
                ) {
                    Text(stringResource(if (simulation == "") R.string.debug_sim_running else R.string.debug_sim_run))
                }
                if (!simulation.isNullOrEmpty()) {
                    Text(
                        text = simulation,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag(DEBUG_SIM_RESULT_TAG),
                    )
                }
            }
            item {
                Text(stringResource(R.string.debug_runner_section), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.debug_runner_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(rows, key = { it.species.id }) { row ->
                DebugDinoCard(row, onRunner = { onPlayRunner(row.species.id) }, onMeteor = { onPlayMeteor(row.species.id) })
            }
        }
    }
}

@Composable
private fun DebugDinoCard(row: DebugDinoRow, onRunner: () -> Unit, onMeteor: () -> Unit) {
    val a = row.abilities
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DEBUG_DINO_TAG_PREFIX + row.species.id)
            .clickable(onClick = onRunner),
    ) {
        Row(
            modifier = Modifier.padding(DinoDimens.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            DinoImage(speciesId = row.species.id, modifier = Modifier.size(DinoSize), name = row.species.nameKo)
            Column(modifier = Modifier.weight(1f)) {
                Text(row.species.nameKo, style = MaterialTheme.typography.titleMedium)
                if (a == null) {
                    Text(stringResource(R.string.debug_no_ability), color = MaterialTheme.colorScheme.error)
                } else {
                    Text(a.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        // 개발용 화면이라 능력 종류·수치를 그대로 보여 준다(표와 맞춰 보기 쉽게).
                        a.runnerAbilities.joinToString { it.debugLabel() } + " · " + a.meteorBonus.debugLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            a?.runnerAbilities?.forEach { ability ->
                AbilityIcon(ability.type, Modifier.size(IconSize), bonusItem = ability.params.item)
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = DinoDimens.SpaceS).padding(bottom = DinoDimens.SpaceS),
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            OutlinedButton(onClick = onRunner, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.debug_play_runner)) }
            OutlinedButton(
                onClick = onMeteor,
                modifier = Modifier.weight(1f).testTag(DEBUG_METEOR_TAG_PREFIX + row.species.id),
            ) { Text(stringResource(R.string.debug_play_meteor)) }
        }
    }
}

private fun RunnerAbility.debugLabel(): String {
    val p = params
    val values = listOfNotNull(
        p.percent?.let { "${it}%" },
        p.count?.let { "×$it" },
        p.multiplier?.let { "${it}배" },
        p.durationSeconds?.let { "${it}초" },
        p.speedPercent?.let { "속도 ${it}%" },
        p.coinMultiplier?.let { "코인 ${it}배" },
        p.cooldownSeconds?.let { "쿨 ${it}초" },
        p.obstacle?.name,
        p.item?.name,
        p.target?.name,
    )
    return if (values.isEmpty()) type.name else "${type.name}(${values.joinToString(" ")})"
}

private fun MeteorBonus.debugLabel(): String = if (legendary) "${type.name}★" else type.name

const val DEBUG_DINO_TAG_PREFIX = "debug_dino_"
const val DEBUG_SIM_BUTTON_TAG = "debug_sim_button"
const val DEBUG_METEOR_TAG_PREFIX = "debug_meteor_"
const val DEBUG_SIM_RESULT_TAG = "debug_sim_result"
private val DinoSize = 56.dp
private val IconSize = 28.dp

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DebugMenuPreview() {
    val species = DinosaurSpecies(
        id = "velociraptor", nameKo = "벨로키랍토르", nameEn = "Velociraptor",
        grade = com.dinohatchery.domain.model.EggGrade.COMMON, period = com.dinohatchery.domain.model.Period.CRETACEOUS,
        periodDetail = "후기 백악기", diet = com.dinohatchery.domain.model.Diet.CARNIVORE, lengthM = 2.0,
        region = "몽골, 중국", isKorean = false, facts = listOf("가", "나"),
        imageRes = "dino_velociraptor", soundRes = "roar_velociraptor",
    )
    val abilities = DinoAbilities(
        speciesId = "velociraptor", name = "깃털 2단 점프", description = "공중에서 한 번 더 뛰어요!", trait = "깃털",
        runnerAbilities = listOf(RunnerAbility(RunnerAbilityType.DOUBLE_JUMP)), meteorBonus = MeteorBonus(MeteorBonusType.TIME),
    )
    DinoTheme { DebugMenuContent(listOf(DebugDinoRow(species, abilities)), onBackClick = {}, onPlayRunner = {}) }
}

/** 결제 시험 칸의 상태와 버튼. */
data class DebugBillingUi(
    val useFake: Boolean,
    val mode: String,
    val onUseFake: (Boolean) -> Unit,
    val onNextMode: () -> Unit,
    val onCompletePending: () -> Unit,
    val onUnnotified: () -> Unit,
)

@Composable
private fun DebugBillingCard(b: DebugBillingUi) {
    Column(verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
        Text(stringResource(R.string.debug_billing_section), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.debug_billing_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.debug_billing_use_fake), modifier = Modifier.weight(1f))
            Switch(checked = b.useFake, onCheckedChange = b.onUseFake)
        }
        OutlinedButton(onClick = b.onNextMode, enabled = b.useFake, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.debug_billing_mode, b.mode))
        }
        OutlinedButton(onClick = b.onCompletePending, enabled = b.useFake, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.debug_billing_complete_pending))
        }
        OutlinedButton(onClick = b.onUnnotified, enabled = b.useFake, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.debug_billing_unnotified))
        }
    }
}
