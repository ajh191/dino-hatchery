package com.dinohatchery.feature.minigame.meteor.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.ability.meteorBonusText
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 테스트에서 공룡·보너스 줄과 함께 두드리는 공룡을 찾을 때 쓰는 태그. */
const val METEOR_BONUS_BAR_TAG = "meteor_bonus_bar"
const val METEOR_HELPER_TAG = "meteor_helper"

/**
 * 운석 부수기 위쪽의 "함께하는 공룡 + 운석 보너스" 줄 (명세 12-2·12-4).
 * 보너스 정보가 없으면 공룡 이름만.
 */
@Composable
fun MeteorBonusBar(
    speciesId: String,
    name: String,
    bonus: MeteorBonus?,
    modifier: Modifier = Modifier,
) {
    val bonusText = bonus?.let { meteorBonusText(it) }
    val description = stringResource(R.string.cd_meteor_bonus_bar, name, bonusText.orEmpty())
    Row(
        modifier = modifier
            .testTag(METEOR_BONUS_BAR_TAG)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = BAR_ALPHA))
            .padding(horizontal = DinoDimens.SpaceM, vertical = DinoDimens.SpaceXS)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        DinoImage(speciesId = speciesId, animate = true, modifier = Modifier.size(BarDinoSize))
        Column {
            Text(text = name, style = MaterialTheme.typography.labelLarge)
            if (bonusText != null) {
                Text(text = bonusText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * HELPER 연출 상태: 공룡이 한 번 두드릴 때마다 폴짝 뛰고 운석 아래쪽(공룡 쪽)이 맞는다.
 * 운석 크기는 화면이 알려 준다([meteorSize]) → 맞는 자리를 운석 안 비율로 정한다.
 */
@Stable
class MeteorHelperState internal constructor(private val scope: CoroutineScope) {
    var meteorSize by mutableStateOf(IntSize.Zero)

    internal val hop = Animatable(0f)

    fun onHelperHit(feedback: MeteorFeedbackState, strong: Boolean) {
        val size = meteorSize
        if (size != IntSize.Zero) feedback.onHit(size.width * HIT_X, size.height * HIT_Y, strong)
        scope.launch {
            hop.snapTo(1f)
            hop.animateTo(0f, tween(HOP_MILLIS, easing = FastOutSlowInEasing))
        }
    }
}

@Composable
fun rememberMeteorHelperState(key: Any?): MeteorHelperState {
    val scope = rememberCoroutineScope()
    return remember(scope, key) { MeteorHelperState(scope) }
}

/** 운석 왼쪽 아래에서 함께 두드리는 공룡(HELPER). 두드리는 순간 JUMP 프레임으로 폴짝(정수 픽셀만 움직여 도트가 흐려지지 않음). */
@Composable
fun MeteorHelperDino(speciesId: String, name: String, state: MeteorHelperState, modifier: Modifier = Modifier) {
    val hopping = state.hop.value > HOP_POSE_THRESHOLD
    DinoImage(
        speciesId = speciesId,
        pose = if (hopping) DinoPose.JUMP else DinoPose.IDLE_A,
        animate = !hopping,
        name = stringResource(R.string.cd_meteor_helper, name),
        modifier = modifier
            .testTag(METEOR_HELPER_TAG)
            .size(HelperSize)
            .graphicsLayer { translationY = -(state.hop.value * HopHeight.toPx()).roundToInt().toFloat() },
    )
}

private const val BAR_ALPHA = 0.92f
/** 도트를 2배 정수 배율로 그릴 수 있는 크기(64 × 2 = 128px, 보통 기기에서 약 49dp 이상). */
private val BarDinoSize = 56.dp
private val HelperSize = 96.dp
private val HopHeight = 28.dp
private const val HOP_MILLIS = 300
private const val HOP_POSE_THRESHOLD = 0.2f

/** 공룡이 두드리는 자리: 운석 안 왼쪽 아래(공룡이 있는 쪽). */
private const val HIT_X = 0.28f
private const val HIT_Y = 0.72f

@Preview(showBackground = true, backgroundColor = 0xFF1F2A5A)
@Composable
private fun MeteorBonusBarPreview() {
    DinoTheme {
        MeteorBonusBar("oviraptor", "오비랍토르", MeteorBonus(MeteorBonusType.HELPER), Modifier.padding(DinoDimens.SpaceL))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1F2A5A)
@Composable
private fun MeteorBonusBarLegendPreview() {
    DinoTheme {
        MeteorBonusBar("tyrannosaurus", "티라노사우루스", MeteorBonus(MeteorBonusType.BITE, legendary = true), Modifier.padding(DinoDimens.SpaceL))
    }
}
