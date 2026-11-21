package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ability.AbilityIcon
import com.dinohatchery.core.designsystem.ability.AbilityIcons
import com.dinohatchery.core.designsystem.ability.PixelIconImage
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.feature.minigame.runner.RunnerAbilityHud

/** 테스트에서 능력 버튼·패시브 아이콘을 찾을 때 쓰는 태그. */
const val RUNNER_ABILITY_BUTTON_TAG = "runner_ability_button"
const val RUNNER_ABILITY_PASSIVE_TAG = "runner_ability_passive"
const val RUNNER_ABILITY_STATUS_TAG = "runner_ability_status"

/**
 * 능력 칸 (명세 12-2, 화면 오른쪽 끝·세로 가운데). 액티브가 있으면 큰 능력 버튼, 패시브만 있으면 작은 능력 아이콘만.
 * 전설(액티브 + 패시브)은 버튼 왼쪽 위에 패시브 아이콘을 작게 붙인다.
 */
@Composable
fun RunnerAbilitySlot(
    hud: RunnerAbilityHud,
    ready: Boolean,
    running: Boolean,
    enabled: Boolean,
    cooldownProgress: () -> Float,
    runningProgress: () -> Float,
    frameTick: () -> Long,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = hud.activeType
    if (active == null) {
        RunnerPassiveBadge(hud, modifier)
        return
    }
    Box(modifier) {
        RunnerAbilityButton(
            name = hud.name,
            type = active,
            ready = ready,
            running = running,
            enabled = enabled,
            cooldownProgress = cooldownProgress,
            runningProgress = runningProgress,
            frameTick = frameTick,
            onPress = onPress,
        )
        hud.passiveTypes.firstOrNull()?.let { passive ->
            AbilityIcon(
                type = passive,
                bonusItem = hud.bonusItem,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(PassiveCornerSize)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(DinoDimens.SpaceXS),
            )
        }
    }
}

/**
 * 큰 능력 버튼(지름 [ButtonSize] ≥ 72dp). 누르는 순간 바로 쓰고, 터치는 이 버튼에서 끝난다(점프 버튼과 겹치지 않음).
 * - 쿨타임 중: 흐린 색 + 둘레가 시계 방향으로 채워진다(그리기 단계에서만 읽어 프레임마다 화면을 다시 구성하지 않음).
 * - 다 차면: 한 번 반짝(커졌다 돌아오며 흰 빛). 효과음 ability_ready 는 ViewModel 이 낸다.
 * - 켜져 있는 동안(돌진 등): 둘레가 남은 시간만큼 줄어든다.
 */
@Composable
private fun RunnerAbilityButton(
    name: String,
    type: RunnerAbilityType,
    ready: Boolean,
    running: Boolean,
    enabled: Boolean,
    cooldownProgress: () -> Float,
    runningProgress: () -> Float,
    frameTick: () -> Long,
    onPress: () -> Unit,
) {
    val press by rememberUpdatedState(onPress)
    val flash = remember { Animatable(0f) }
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        flash.snapTo(1f)
        flash.animateTo(0f, tween(FLASH_MILLIS))
    }
    val description = stringResource(R.string.cd_runner_ability_button, name)
    val state = stringResource(
        when {
            running -> R.string.runner_ability_state_running
            ready -> R.string.runner_ability_state_ready
            else -> R.string.runner_ability_state_waiting
        },
    )
    val canPress = enabled && ready
    val ringTrack = MaterialTheme.colorScheme.outlineVariant
    val ringFill = MaterialTheme.colorScheme.primary
    val ringRunning = MaterialTheme.colorScheme.tertiary
    val face = if (ready || running) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier
            .size(ButtonSize)
            .testTag(RUNNER_ABILITY_BUTTON_TAG)
            .graphicsLayer {
                val s = 1f + flash.value * FLASH_SCALE
                scaleX = s
                scaleY = s
            }
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = description
                stateDescription = state
                onClick(label = description) {
                    if (canPress) press()
                    canPress
                }
                if (!canPress) disabled()
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    // 이 버튼에서 시작한 터치는 여기서 다 소비한다 → 점프·슬라이딩으로 처리되지 않는다.
                    val down = awaitFirstDown()
                    down.consume()
                    press()
                    waitForUpOrCancellation()?.consume()
                }
            }
            .drawBehind {
                frameTick() // 프레임마다 둘레만 다시 그린다.
                val stroke = RingWidth.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawCircle(face, radius = size.minDimension / 2 - stroke)
                drawArc(ringTrack, 0f, FULL_CIRCLE, false, topLeft, arcSize, style = Stroke(stroke))
                val (sweep, color) = if (running) {
                    runningProgress() * FULL_CIRCLE to ringRunning
                } else {
                    cooldownProgress() * FULL_CIRCLE to ringFill
                }
                drawArc(color, START_ANGLE, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
            }
            .drawWithContent {
                drawContent()
                if (flash.value > 0f) drawCircle(Color.White.copy(alpha = flash.value * FLASH_ALPHA))
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AbilityIcon(type = type, modifier = Modifier.size(IconSize), alpha = if (ready || running) 1f else DIM_ALPHA)
            Text(
                text = stringResource(R.string.action_ability),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (ready || running) 1f else DIM_ALPHA),
            )
        }
    }
}

/** 패시브만 있는 공룡: 버튼 대신 능력 아이콘만 작게(누를 수 없는 표시). */
@Composable
private fun RunnerPassiveBadge(hud: RunnerAbilityHud, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_runner_ability_passive, hud.name)
    Row(
        modifier = modifier
            .testTag(RUNNER_ABILITY_PASSIVE_TAG)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = BADGE_ALPHA))
            .padding(DinoDimens.SpaceS)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        hud.passiveTypes.forEach { AbilityIcon(type = it, bonusItem = hud.bonusItem, modifier = Modifier.size(PassiveSize)) }
    }
}

/**
 * 왼쪽 위 남은 보호막·부활 개수 (명세 12-2): 숫자 대신 아이콘을 그 개수만큼 늘어놓는다.
 * 둘 다 0 이면 아무것도 그리지 않는다.
 */
@Composable
fun RunnerAbilityStatus(shields: Int, revives: Int, modifier: Modifier = Modifier) {
    if (shields <= 0 && revives <= 0) return
    val shieldText = stringResource(R.string.cd_runner_shields, shields)
    val reviveText = stringResource(R.string.cd_runner_revives, revives)
    val description = listOfNotNull(shieldText.takeIf { shields > 0 }, reviveText.takeIf { revives > 0 }).joinToString()
    Row(
        modifier = modifier
            .testTag(RUNNER_ABILITY_STATUS_TAG)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = BADGE_ALPHA))
            .padding(horizontal = DinoDimens.SpaceS, vertical = DinoDimens.SpaceXS)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(shields) { PixelIconImage(AbilityIcons.Shield, Modifier.size(StatusIconSize)) }
        repeat(revives) { PixelIconImage(AbilityIcons.Bubble, Modifier.size(StatusIconSize)) }
    }
}

/** 명세 12-2: 지름 72dp 이상. 결정(D-225): 처음 84dp 의 1.5배 — 화면 가운데 오른쪽에서 엄지로 크게 누른다. 안의 둘레·아이콘·글자도 1.5배. */
private val ButtonSize = 126.dp
private val RingWidth = 9.dp
private val IconSize = 54.dp
private val PassiveSize = 36.dp
private val PassiveCornerSize = 45.dp
private val StatusIconSize = 24.dp
private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f
private const val FLASH_MILLIS = 500
private const val FLASH_SCALE = 0.15f
private const val FLASH_ALPHA = 0.8f
private const val DIM_ALPHA = 0.5f
private const val BADGE_ALPHA = 0.9f

// ─── 미리보기 ───

private val PreviewActiveHud = RunnerAbilityHud(name = "꼬리 가시", activeType = RunnerAbilityType.SMASH_FRONT, passiveTypes = emptyList())
private val PreviewLegendHud = RunnerAbilityHud(
    name = "왕의 포효",
    activeType = RunnerAbilityType.CLEAR_SCREEN,
    passiveTypes = listOf(RunnerAbilityType.COIN_BONUS),
)
private val PreviewPassiveHud = RunnerAbilityHud(name = "깃털 2단 점프", activeType = null, passiveTypes = listOf(RunnerAbilityType.DOUBLE_JUMP))

@Preview(showBackground = true, backgroundColor = 0xFFEBCB91)
@Composable
private fun RunnerAbilityReadyPreview() {
    DinoTheme {
        RunnerAbilitySlot(PreviewActiveHud, ready = true, running = false, enabled = true, { 1f }, { 0f }, { 0L }, {}, Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEBCB91)
@Composable
private fun RunnerAbilityCoolingPreview() {
    DinoTheme {
        RunnerAbilitySlot(PreviewLegendHud, ready = false, running = false, enabled = true, { 0.4f }, { 0f }, { 0L }, {}, Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEBCB91)
@Composable
private fun RunnerAbilityPassivePreview() {
    DinoTheme {
        RunnerAbilitySlot(PreviewPassiveHud, ready = false, running = false, enabled = true, { 1f }, { 0f }, { 0L }, {}, Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFBDE6FF)
@Composable
private fun RunnerAbilityStatusPreview() {
    DinoTheme {
        RunnerAbilityStatus(shields = 2, revives = 1, modifier = Modifier.padding(DinoDimens.SpaceL))
    }
}
