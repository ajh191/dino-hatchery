package com.dinohatchery.debug

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.dino.DinoAnimation
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.DinoSpriteSpec
import com.dinohatchery.core.designsystem.dino.DinoSprites
import com.dinohatchery.core.designsystem.dino.rememberAnimatedDinoPose
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 미리보기 배율: 1× = 실제 64×64 픽셀, 4× = 256px, 8× = 512px (화면 픽셀 기준, dp 아님). */
private val PreviewScales = listOf(1, 4, 8)
private const val DEFAULT_SCALE = 4

/** 프레임 칸 배경(투명 영역이 보이게)과 바닥줄 색. 디버그 화면 전용이라 테마 색과 따로 둔다. */
private val CellBackground = Color(0xFFEDEFF2)
private val BaselineColor = Color(0x66E5533D)

/**
 * 공룡 도트 미리보기: 크기(1× / 4× / 8×), 컬러 / 실루엣, 공룡마다 IDLE·RUN 애니메이션과 6프레임 격자,
 * [스프라이트 시트 PNG 내보내기](30종 dino_{id}.png, [DinoSpriteSheetExporter]).
 * 화면 상태는 이 화면 안에서만 쓰는 보기 옵션이라 ViewModel 없이 rememberSaveable 로 둔다.
 * @param exportOnStart true 면 화면을 열자마자 한 번 내보낸다(adb: --ez export_sheets true).
 */
@Composable
fun DinoSpritePreviewScreen(exportOnStart: Boolean = false) {
    var scale by rememberSaveable { mutableIntStateOf(DEFAULT_SCALE) }
    var silhouette by rememberSaveable { mutableStateOf(false) }
    var baseline by rememberSaveable { mutableStateOf(false) }
    val export = rememberSheetExport()
    LaunchedEffect(exportOnStart) { if (exportOnStart) export.start() }
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
        ) {
            item {
                PreviewOptions(
                    scale = scale,
                    onScaleChange = { scale = it },
                    silhouette = silhouette,
                    onSilhouetteChange = { silhouette = it },
                    baseline = baseline,
                    onBaselineChange = { baseline = it },
                )
                SheetExportRow(export)
            }
            item {
                SectionTitle(stringResource(R.string.debug_dino_preview_lineup))
                FlowRow(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DinoSprites.all.forEach { sprite ->
                        SpriteCell(sprite, DinoPose.IDLE_A, scale, silhouette, baseline, label = null)
                    }
                }
            }
            items(DinoSprites.all, key = { it.speciesId }) { sprite ->
                SpeciesSection(sprite, scale, silhouette, baseline)
            }
        }
    }
}

@Composable
private fun PreviewOptions(
    scale: Int,
    onScaleChange: (Int) -> Unit,
    silhouette: Boolean,
    onSilhouetteChange: (Boolean) -> Unit,
    baseline: Boolean,
    onBaselineChange: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = stringResource(R.string.debug_dino_preview_title), style = MaterialTheme.typography.headlineSmall)
        OptionRow(R.string.debug_dino_preview_size) {
            PreviewScales.forEach { s ->
                FilterChip(
                    selected = scale == s,
                    onClick = { onScaleChange(s) },
                    label = { Text(stringResource(R.string.debug_dino_preview_scale, s)) },
                )
            }
        }
        OptionRow(R.string.debug_dino_preview_mode) {
            FilterChip(
                selected = !silhouette,
                onClick = { onSilhouetteChange(false) },
                label = { Text(stringResource(R.string.debug_dino_preview_color)) },
            )
            FilterChip(
                selected = silhouette,
                onClick = { onSilhouetteChange(true) },
                label = { Text(stringResource(R.string.debug_dino_preview_silhouette)) },
            )
            FilterChip(
                selected = baseline,
                onClick = { onBaselineChange(!baseline) },
                label = { Text(stringResource(R.string.debug_dino_preview_baseline)) },
            )
        }
    }
}

/** 내보내기 상태: 진행 중 여부 + 마지막 결과 문구. */
private class SheetExportState(private val scope: CoroutineScope, private val context: Context) {
    var running by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun start() {
        if (running) return
        running = true
        scope.launch {
            message = runCatching { withContext(Dispatchers.IO) { DinoSpriteSheetExporter.exportAll(context) } }
                .fold(
                    onSuccess = { context.getString(R.string.debug_dino_export_done, it.fileCount, it.directory.absolutePath) },
                    onFailure = { context.getString(R.string.debug_dino_export_failed, it.message.orEmpty()) },
                )
            running = false
        }
    }
}

@Composable
private fun rememberSheetExport(): SheetExportState {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current.applicationContext
    return remember { SheetExportState(scope, context) }
}

@Composable
private fun SheetExportRow(state: SheetExportState) {
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(onClick = state::start, enabled = !state.running) {
            Text(stringResource(R.string.debug_dino_export))
        }
        Text(
            text = state.message ?: stringResource(R.string.debug_dino_export_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OptionRow(@StringRes label: Int, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(label), style = MaterialTheme.typography.labelLarge)
        content()
    }
}

@Composable
private fun SpeciesSection(sprite: DinoSprite, scale: Int, silhouette: Boolean, baseline: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(
            text = stringResource(R.string.debug_dino_preview_species, stringResource(nameRes(sprite.speciesId)), sprite.speciesId),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SectionTitle(stringResource(R.string.debug_dino_preview_animation))
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedCell(sprite, DinoAnimation.IDLE, scale, silhouette, baseline, stringResource(R.string.debug_dino_preview_idle))
            AnimatedCell(sprite, DinoAnimation.RUN, scale, silhouette, baseline, stringResource(R.string.debug_dino_preview_run))
        }
        SectionTitle(stringResource(R.string.debug_dino_preview_frames))
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DinoPose.entries.forEach { pose ->
                SpriteCell(sprite, pose, scale, silhouette, baseline, label = pose.name)
            }
        }
    }
}

@Composable
private fun AnimatedCell(sprite: DinoSprite, animation: DinoAnimation, scale: Int, silhouette: Boolean, baseline: Boolean, label: String) {
    val pose = rememberAnimatedDinoPose(animation)
    SpriteCell(sprite, pose, scale, silhouette, baseline, label)
}

/** 정확히 (64 × 배율) 화면 픽셀 크기의 칸 → DinoImage 가 그 배율 그대로 그린다. */
@Composable
private fun SpriteCell(sprite: DinoSprite, pose: DinoPose, scale: Int, silhouette: Boolean, baseline: Boolean, label: String?) {
    val cellSize: Dp = with(LocalDensity.current) { (DinoSpriteSpec.SIZE * scale).toDp() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(cellSize)
                .background(CellBackground)
                .drawBehind {
                    if (baseline) {
                        val px = size.height / DinoSpriteSpec.SIZE
                        drawRect(BaselineColor, topLeft = Offset(0f, DinoSpriteSpec.BASELINE_Y * px), size = Size(size.width, px))
                    }
                },
        ) {
            DinoImage(
                speciesId = sprite.speciesId,
                modifier = Modifier.size(cellSize),
                pose = pose,
                silhouette = silhouette,
                name = stringResource(nameRes(sprite.speciesId)),
            )
        }
        if (label != null) Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@StringRes
private fun nameRes(speciesId: String): Int = when (speciesId) {
    "eoraptor" -> R.string.debug_dino_name_eoraptor
    "coelophysis" -> R.string.debug_dino_name_coelophysis
    "plateosaurus" -> R.string.debug_dino_name_plateosaurus
    "herrerasaurus" -> R.string.debug_dino_name_herrerasaurus
    "stegosaurus" -> R.string.debug_dino_name_stegosaurus
    "archaeopteryx" -> R.string.debug_dino_name_archaeopteryx
    "compsognathus" -> R.string.debug_dino_name_compsognathus
    "kentrosaurus" -> R.string.debug_dino_name_kentrosaurus
    "dilophosaurus" -> R.string.debug_dino_name_dilophosaurus
    "allosaurus" -> R.string.debug_dino_name_allosaurus
    "diplodocus" -> R.string.debug_dino_name_diplodocus
    "mamenchisaurus" -> R.string.debug_dino_name_mamenchisaurus
    "velociraptor" -> R.string.debug_dino_name_velociraptor
    "iguanodon" -> R.string.debug_dino_name_iguanodon
    "protoceratops" -> R.string.debug_dino_name_protoceratops
    "oviraptor" -> R.string.debug_dino_name_oviraptor
    "gallimimus" -> R.string.debug_dino_name_gallimimus
    "pachycephalosaurus" -> R.string.debug_dino_name_pachycephalosaurus
    "koreanosaurus" -> R.string.debug_dino_name_koreanosaurus
    "ankylosaurus" -> R.string.debug_dino_name_ankylosaurus
    "parasaurolophus" -> R.string.debug_dino_name_parasaurolophus
    "therizinosaurus" -> R.string.debug_dino_name_therizinosaurus
    "deinonychus" -> R.string.debug_dino_name_deinonychus
    "koreaceratops" -> R.string.debug_dino_name_koreaceratops
    "tyrannosaurus" -> R.string.debug_dino_name_tyrannosaurus
    "spinosaurus" -> R.string.debug_dino_name_spinosaurus
    "giganotosaurus" -> R.string.debug_dino_name_giganotosaurus
    "argentinosaurus" -> R.string.debug_dino_name_argentinosaurus
    "triceratops" -> R.string.debug_dino_name_triceratops
    "brachiosaurus" -> R.string.debug_dino_name_brachiosaurus
    else -> R.string.debug_dino_preview_title
}

@Preview(showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun DinoSpritePreviewScreenPreview() {
    DinoTheme {
        DinoSpritePreviewScreen()
    }
}
