package com.dinohatchery.debug

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.SoundKind
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.core.sound.SoundScene
import com.dinohatchery.core.sound.VoiceProfile
import com.dinohatchery.core.sound.VoiceProfileParser
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.SettingsRepository
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.GameSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import javax.inject.Inject

/**
 * 사운드 테스트 (디버그 빌드에만 있다, 명세 14-7 "듣고 고치기"). 설정 화면 맨 아래 [사운드 테스트] 로 들어간다.
 * - 모든 SoundKey 재생 버튼 (변형이 있는 키는 누를 때마다 다음 변형)
 * - BGM 4곡 전환(0.5초 크로스페이드) · 징글로 BGM 줄이기 확인 · 부화 공개 순서 · 코인 연속 피치
 * - 공룡 30종 도트 + 울음소리, 그리고 울음 파일을 못 불러왔을 때 대신 나는 목소리 그룹 소리(공룡별 피치)
 * - res/raw 에 빠진 파일 목록
 * 개발용 화면이라 키 이름(파일 이름)을 그대로 보여 준다. 릴리스 빌드는 src/release 의 빈 구현을 쓴다.
 */
@Serializable
data object SoundTestRoute

fun NavController.navigateToSoundTest() {
    navigate(SoundTestRoute) { launchSingleTop = true }
}

fun NavGraphBuilder.soundTestScreen(onBackClick: () -> Unit) {
    composable<SoundTestRoute> { SoundTestScreen(onBackClick = onBackClick) }
}

/** 설정 화면에 붙는 사운드 테스트 입구. */
@Composable
fun SoundTestEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = DinoDimens.MinTouchTarget).testTag(SOUND_TEST_ENTRY_TAG),
    ) {
        Text(stringResource(R.string.debug_sound_entry))
    }
}

/** 공룡 한 마리 + 목소리 그룹 프로필. */
data class SoundTestDino(val speciesId: String, val name: String, val voice: VoiceProfile?)

@HiltViewModel
class SoundTestViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val soundManager: SoundManager,
    private val gameEventBus: GameEventBus,
    dinosaurCatalog: DinosaurCatalogRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<GameSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val _scene = MutableStateFlow(soundManager.scene)
    val scene: StateFlow<SoundScene> = _scene.asStateFlow()

    val dinos: StateFlow<List<SoundTestDino>> = flow {
        val voices = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(VoiceProfileParser.ASSET_FILE_NAME).bufferedReader().use { VoiceProfileParser.parse(it.readText()) }
            }.getOrDefault(emptyMap())
        }
        emit(dinosaurCatalog.getAll().map { SoundTestDino(it.id, it.nameKo, voices[it.id]) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    /** res/raw 에 없는 파일 이름(SoundKey 기준). 비어 있으면 모두 있다. */
    @SuppressLint("DiscouragedApi")
    val missingFiles: List<String> = SoundKey.allResourceNames.sorted().filter {
        context.resources.getIdentifier(it, "raw", context.packageName) == 0
    }

    fun play(key: SoundKey) = soundManager.play(key)

    fun roar(speciesId: String) = soundManager.playRoar(speciesId)

    /** 울음 파일을 못 불러왔을 때 대신 나는 소리: 목소리 그룹 파일을 그 공룡의 피치로. */
    fun voice(dino: SoundTestDino) {
        val v = dino.voice ?: return
        soundManager.play(v.group, rate = v.rate)
    }

    /** BGM 전환: 장면을 바꾸면 SoundManager 가 0.5초 크로스페이드로 곡을 바꾼다. */
    fun setScene(scene: SoundScene) {
        soundManager.setScene(scene)
        _scene.value = scene
    }

    /** 화면을 떠날 때 원래 장면(메인 곡)으로 돌려놓는다. */
    fun restoreScene() = soundManager.setScene(SoundScene.MAIN)

    /** 부화 공개 순서(깨짐 → 등급 징글 → 울음 → [NEW!] 징글)를 실제 이벤트로 흘려 본다. */
    fun hatchReveal(grade: EggGrade, speciesId: String) =
        gameEventBus.send(GameEvent.HatchRevealed(grade, speciesId, isNew = true))

    /** 코인 연속 줍기: 0.25초 간격으로 8개 → 피치가 조금씩 올라가는지. */
    fun coinStreak() {
        viewModelScope.launch {
            repeat(COIN_STREAK_COUNT) {
                gameEventBus.send(GameEvent.RunnerAction(com.dinohatchery.domain.logic.runner.RunnerEvent.COIN))
                delay(COIN_STREAK_GAP_MILLIS)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val COIN_STREAK_COUNT = 8
        const val COIN_STREAK_GAP_MILLIS = 250L
    }
}

@Composable
private fun SoundTestScreen(onBackClick: () -> Unit, viewModel: SoundTestViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scene by viewModel.scene.collectAsStateWithLifecycle()
    val dinos by viewModel.dinos.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose { viewModel.restoreScene() } }
    SoundTestContent(
        settings = settings,
        scene = scene,
        dinos = dinos,
        missingFiles = viewModel.missingFiles,
        onBackClick = onBackClick,
        onPlay = viewModel::play,
        onRoar = viewModel::roar,
        onVoice = viewModel::voice,
        onScene = viewModel::setScene,
        onHatchReveal = viewModel::hatchReveal,
        onCoinStreak = viewModel::coinStreak,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundTestContent(
    settings: GameSettings?,
    scene: SoundScene,
    dinos: List<SoundTestDino>,
    missingFiles: List<String>,
    onBackClick: () -> Unit,
    onPlay: (SoundKey) -> Unit = {},
    onRoar: (String) -> Unit = {},
    onVoice: (SoundTestDino) -> Unit = {},
    onScene: (SoundScene) -> Unit = {},
    onHatchReveal: (EggGrade, String) -> Unit = { _, _ -> },
    onCoinStreak: () -> Unit = {},
) {
    Scaffold(
        topBar = { DinoBackTopBar(title = stringResource(R.string.debug_sound_title), onBackClick = onBackClick) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(DinoDimens.SpaceL),
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
        ) {
            item {
                val s = settings
                Text(
                    text = if (s == null) {
                        "…"
                    } else {
                        stringResource(
                            R.string.debug_sound_settings,
                            if (s.bgmEnabled) "ON" else "OFF", (s.bgmVolume * PERCENT).toInt(),
                            if (s.sfxEnabled) "ON" else "OFF", (s.sfxVolume * PERCENT).toInt(),
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = if (missingFiles.isEmpty()) {
                        stringResource(R.string.debug_sound_all_files)
                    } else {
                        stringResource(R.string.debug_sound_missing_files, missingFiles.joinToString())
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (missingFiles.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(SOUND_TEST_MISSING_TAG),
                )
            }
            item { Section(R.string.debug_sound_bgm_section, R.string.debug_sound_bgm_hint) }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
                    SoundScene.entries.forEach { s ->
                        val label = "${s.name} · ${s.bgm?.baseName ?: "-"}"
                        if (s == scene) {
                            Button(onClick = { onScene(s) }) { Text(label) }
                        } else {
                            OutlinedButton(onClick = { onScene(s) }, modifier = Modifier.testTag(SOUND_TEST_SCENE_TAG_PREFIX + s.name)) { Text(label) }
                        }
                    }
                }
            }
            item { Section(R.string.debug_sound_sequence_section, R.string.debug_sound_sequence_hint) }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
                    FilledTonalButton(onClick = { onHatchReveal(EggGrade.COMMON, "velociraptor") }) { Text(stringResource(R.string.debug_sound_hatch_common)) }
                    FilledTonalButton(onClick = { onHatchReveal(EggGrade.RARE, "triceratops") }) { Text(stringResource(R.string.debug_sound_hatch_rare)) }
                    FilledTonalButton(onClick = { onHatchReveal(EggGrade.LEGENDARY, "tyrannosaurus") }) { Text(stringResource(R.string.debug_sound_hatch_legendary)) }
                    FilledTonalButton(onClick = onCoinStreak) { Text(stringResource(R.string.debug_sound_coin_streak)) }
                }
            }
            SoundKind.entries.filter { it != SoundKind.BGM && it != SoundKind.ROAR }.forEach { kind ->
                item { Text(kind.name, style = MaterialTheme.typography.titleLarge) }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
                        SoundKey.entries.filter { it.kind == kind }.forEach { key ->
                            OutlinedButton(
                                onClick = { onPlay(key) },
                                contentPadding = PaddingValues(horizontal = DinoDimens.SpaceS),
                                modifier = Modifier.testTag(SOUND_TEST_KEY_TAG_PREFIX + key.name),
                            ) {
                                Text(if (key.variants > 1) "${key.baseName}_1~${key.variants}" else key.baseName)
                            }
                        }
                    }
                }
            }
            item { Section(R.string.debug_sound_roar_section, R.string.debug_sound_roar_hint) }
            items(dinos, key = { it.speciesId }) { dino ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(DinoDimens.SpaceS),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
                    ) {
                        DinoImage(speciesId = dino.speciesId, modifier = Modifier.size(DinoSize), animate = true, name = dino.name)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dino.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                dino.voice?.let { "voice_${it.group.baseName.removePrefix("voice_")} × ${"%.2f".format(it.rate)}" } ?: "-",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = { onRoar(dino.speciesId) }, modifier = Modifier.testTag(SOUND_TEST_ROAR_TAG_PREFIX + dino.speciesId)) {
                            Text(stringResource(R.string.debug_sound_roar))
                        }
                        OutlinedButton(onClick = { onVoice(dino) }, enabled = dino.voice != null) {
                            Text(stringResource(R.string.debug_sound_voice))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(titleRes: Int, hintRes: Int) {
    Column {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(hintRes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

const val SOUND_TEST_ENTRY_TAG = "sound_test_entry"
const val SOUND_TEST_MISSING_TAG = "sound_test_missing"
const val SOUND_TEST_KEY_TAG_PREFIX = "sound_test_key_"
const val SOUND_TEST_ROAR_TAG_PREFIX = "sound_test_roar_"
const val SOUND_TEST_SCENE_TAG_PREFIX = "sound_test_scene_"
private const val PERCENT = 100
private val DinoSize = 56.dp

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun SoundTestPreview() {
    DinoTheme {
        SoundTestContent(
            settings = GameSettings(),
            scene = SoundScene.MAIN,
            dinos = listOf(SoundTestDino("velociraptor", "벨로키랍토르", VoiceProfile(SoundKey.VOICE_CHIRP, GameConfig.Sound.MAX_RATE / 2))),
            missingFiles = emptyList(),
            onBackClick = {},
        )
    }
}
