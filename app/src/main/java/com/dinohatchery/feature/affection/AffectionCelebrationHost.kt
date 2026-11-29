package com.dinohatchery.feature.affection

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dinohatchery.R
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.AffectionHearts
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPopupContent
import com.dinohatchery.core.designsystem.component.RewardRow
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.sound.PopupSound
import com.dinohatchery.domain.model.Reward
import kotlin.math.roundToInt

/** 테스트에서 축하 팝업을 찾을 때 쓰는 태그. */
const val AFFECTION_CELEBRATION_TAG = "affection_celebration"

/**
 * 16-3 하트 단계 상승 축하 팝업을 앱 어디서든 띄운다(앱 루트에 한 번 둔다).
 * @param held 미니게임 화면(러닝·운석)에 있는 동안 true → 나올 때까지 기다린다(결과 팝업을 가리지 않게, D-295).
 */
@Composable
fun AffectionCelebrationHost(
    held: Boolean,
    viewModel: AffectionCelebrationViewModel = hiltViewModel(),
) {
    LaunchedEffect(held) { viewModel.setHeld(held) }
    val celebration by viewModel.current.collectAsStateWithLifecycle()
    celebration?.let { AffectionCelebrationDialog(it, onDismiss = viewModel::dismiss) }
}

/**
 * 축하 팝업: 공룡이 JUMP 프레임으로 통통 + 하트 게이지 + 받은 다이아 + 새로 열린 이야기 + 짧은 음악(jingle_affection_up).
 * 결정(D-295): 다이아는 이미 지급돼 있다 → 상단 재화바 숫자가 바로 오르고 다이아 소리가 난다(재화바 쪽 연출).
 * 팝업 안에서는 받은 다이아가 숫자 카운트업으로 보인다.
 */
@Composable
fun AffectionCelebrationDialog(celebration: AffectionCelebration, onDismiss: () -> Unit) {
    DinoPopup(
        title = stringResource(R.string.affection_up_title, formatAmount(celebration.level.toLong())),
        confirmText = stringResource(R.string.action_ok),
        onConfirm = onDismiss,
        onDismissRequest = onDismiss,
        sound = PopupSound.AFFECTION_UP,
        modifier = Modifier.testTag(AFFECTION_CELEBRATION_TAG),
    ) {
        CelebrationBody(celebration, countUp = true)
    }
}

@Composable
private fun CelebrationBody(celebration: AffectionCelebration, countUp: Boolean) {
    BouncingDino(celebration.speciesId, celebration.name)
    Text(
        text = celebration.name,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
    )
    AffectionHearts(level = celebration.level)
    if (celebration.diamonds > 0) {
        RewardRow(
            label = stringResource(R.string.affection_up_reward),
            reward = Reward.Diamond(celebration.diamonds),
            countUp = countUp,
        )
    }
    if (celebration.newFacts.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Column(
                modifier = Modifier.padding(DinoDimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
            ) {
                Text(
                    text = stringResource(R.string.affection_up_fact_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.semantics { heading() },
                )
                celebration.newFacts.forEach { fact ->
                    Text(text = fact, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

/** 공룡이 JUMP 프레임으로 통통 뛴다(정수 픽셀만 움직인다, D-216). */
@Composable
private fun BouncingDino(speciesId: String, name: String) {
    val transition = rememberInfiniteTransition(label = "celebration_hop")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(HOP_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "hop",
    )
    val hopPx = with(LocalDensity.current) { HopHeight.toPx() }
    val inAir = t < AIR_FRACTION
    Box(modifier = Modifier.size(DinoSize + HopHeight), contentAlignment = Alignment.BottomCenter) {
        DinoImage(
            speciesId = speciesId,
            pose = if (inAir) DinoPose.JUMP else DinoPose.IDLE_A,
            name = name,
            modifier = Modifier
                .size(DinoSize)
                .graphicsLayer {
                    val u = if (inAir) t / AIR_FRACTION else 0f
                    translationY = -(hopPx * 4f * u * (1f - u)).roundToInt().toFloat()
                },
        )
    }
}

private val DinoSize = 128.dp
private val HopHeight = 24.dp
private const val HOP_MILLIS = 700
private const val AIR_FRACTION = 0.6f

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AffectionCelebrationPreview() {
    DinoTheme {
        DinoPopupContent(
            title = stringResource(R.string.affection_up_title, "3"),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = {},
            modifier = Modifier.padding(DinoDimens.SpaceL),
        ) {
            CelebrationBody(
                AffectionCelebration(
                    id = 1,
                    speciesId = "stegosaurus",
                    name = "스테고사우루스",
                    level = 3,
                    diamonds = 5,
                    newFacts = listOf("꼬리 끝에 뾰족한 가시가 있어서 적을 막아 냈어요."),
                ),
                countUp = false,
            )
        }
    }
}
