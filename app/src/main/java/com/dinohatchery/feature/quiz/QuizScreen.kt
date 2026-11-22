package com.dinohatchery.feature.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.core.designsystem.component.DinoBackTopBar
import com.dinohatchery.core.designsystem.component.DinoPopup
import com.dinohatchery.core.designsystem.component.DinoPrimaryButton
import com.dinohatchery.core.designsystem.dino.DinoImage
import com.dinohatchery.core.designsystem.formatAmount
import com.dinohatchery.core.designsystem.hasFinalConsonant
import com.dinohatchery.core.designsystem.iconRes
import com.dinohatchery.core.designsystem.labelRes
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.quiz.QuizGenerator
import com.dinohatchery.domain.quiz.QuizType
import kotlinx.serialization.Serializable

/** 2.1.4 오늘의 공룡 퀴즈 (도감 상단 버튼, 미션 화면 바로가기). */
@Serializable
data object QuizRoute

fun NavController.navigateToQuiz() {
    navigate(QuizRoute) { launchSingleTop = true }
}

fun NavGraphBuilder.quizScreen(onBackClick: () -> Unit) {
    composable<QuizRoute> { QuizScreen(onBackClick = onBackClick) }
}

/** 테스트에서 보기 버튼을 찾을 때 쓰는 태그. */
fun quizChoiceTag(index: Int): String = "quiz_choice_$index"
const val QUIZ_NEXT_TAG = "quiz_next"

@Composable
fun QuizScreen(onBackClick: () -> Unit, viewModel: QuizViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    QuizContent(uiState = uiState, onEvent = viewModel::onEvent, onBackClick = onBackClick)
}

/**
 * 문제 번호 → 문제(그림 + 글) → 큰 보기 버튼(64dp 이상, 그림 함께) → 답하면 결과 + [다음 문제].
 * 결정(D-233): 틀려도 혼내지 않는다 — 빨간색·X 표시 없이 "아쉬워요!" + 정답 + 상식 한 줄. 고른 답은 부드러운 색으로만 표시한다.
 */
@Composable
fun QuizContent(
    uiState: QuizUiState,
    onEvent: (QuizUiEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    // 답하면 결과와 [다음 문제] 가 보이도록 아래로 내린다(작은 화면에서 버튼이 화면 밖에 있다).
    LaunchedEffect(uiState.feedback) {
        if (uiState.feedback != null) scroll.animateScrollTo(scroll.maxValue)
    }
    // 다음 문제로 넘어가면 맨 위(문제)부터 보여 준다.
    LaunchedEffect(uiState.question?.index, uiState.dateKey) { scroll.scrollTo(0) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        DinoBackTopBar(title = stringResource(R.string.screen_quiz), onBackClick = onBackClick)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            val question = uiState.question
            when {
                uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.padding(DinoDimens.SpaceXXL))
                question == null -> DonePanel(uiState = uiState, onDone = onBackClick)
                else -> {
                    QuestionHeader(index = question.index, total = uiState.total)
                    QuestionCard(question)
                    question.choices.forEachIndexed { i, choice ->
                        ChoiceButton(
                            choice = choice,
                            look = choiceLook(i, question.answerIndex, uiState.feedback),
                            enabled = uiState.feedback == null && !uiState.isAnswering,
                            onClick = { onEvent(QuizUiEvent.ChoiceSelected(i)) },
                            modifier = Modifier.testTag(quizChoiceTag(i)),
                        )
                    }
                    uiState.feedback?.let { feedback ->
                        FeedbackPanel(question = question, feedback = feedback)
                        DinoPrimaryButton(
                            text = stringResource(if (uiState.isLastRemaining) R.string.action_quiz_done else R.string.action_next_question),
                            onClick = { onEvent(QuizUiEvent.NextClicked) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(QUIZ_NEXT_TAG),
                        )
                    }
                }
            }
            Spacer(Modifier.height(DinoDimens.SpaceL))
        }
    }
    if (uiState.showError) {
        DinoPopup(
            title = stringResource(R.string.quiz_answer_failed),
            confirmText = stringResource(R.string.action_ok),
            onConfirm = { onEvent(QuizUiEvent.DismissError) },
            onDismissRequest = { onEvent(QuizUiEvent.DismissError) },
        )
    }
}

@Composable
private fun QuestionHeader(index: Int, total: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS)) {
        Text(
            text = stringResource(R.string.quiz_question_number, formatAmount(index + 1L), formatAmount(total.toLong())),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(
                R.string.quiz_guide,
                formatAmount(GameConfig.Quiz.DIAMONDS_PER_CORRECT),
                formatAmount(GameConfig.Quiz.QUESTIONS_PER_DAY.toLong()),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 문제 그림 + 문제 글. 크기 비교는 보기에 두 공룡 그림이 있으므로 문제 그림이 없다. */
@Composable
private fun QuestionCard(question: QuizQuestionUi) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(CardBorder, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(DinoDimens.SpaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            val subjectId = question.subjectSpeciesId
            val silhouetteDescription = stringResource(R.string.cd_quiz_silhouette)
            when {
                question.type == QuizType.ABILITY -> AbilityBox(name = question.abilityName, description = question.abilityDescription)
                question.type == QuizType.SILHOUETTE && subjectId != null -> DinoImage(
                    speciesId = subjectId,
                    silhouette = true,
                    modifier = Modifier
                        .size(SubjectImage)
                        // 보유한 공룡이라 "아직 만나지 못한 공룡" 이 아니다. 이름은 답이라 읽지 않는다.
                        .clearAndSetSemantics { contentDescription = silhouetteDescription },
                )
                question.type != QuizType.SIZE && subjectId != null -> DinoImage(
                    speciesId = subjectId,
                    animate = question.subjectOwned,
                    silhouette = !question.subjectOwned,
                    name = question.subjectName,
                    modifier = Modifier.size(SubjectImage),
                )
            }
            Text(
                text = promptText(question),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
        }
    }
}

@Composable
private fun AbilityBox(name: String?, description: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(DinoDimens.SpaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceXS),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_game_runner),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(DinoDimens.IconLarge),
        )
        name?.let { Text(text = it, style = MaterialTheme.typography.titleMedium) }
        description?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun promptText(question: QuizQuestionUi): String {
    val name = question.subjectName.orEmpty()
    return when (question.type) {
        QuizType.PERIOD -> stringResource(R.string.quiz_prompt_period, name)
        QuizType.DIET -> stringResource(R.string.quiz_prompt_diet, name)
        QuizType.SIZE -> stringResource(R.string.quiz_prompt_size)
        QuizType.SILHOUETTE -> stringResource(R.string.quiz_prompt_silhouette)
        QuizType.REGION -> stringResource(R.string.quiz_prompt_region, name)
        QuizType.ABILITY -> stringResource(R.string.quiz_prompt_ability)
    }
}

private enum class ChoiceLook { NORMAL, CORRECT, PICKED, FADED }

private fun choiceLook(index: Int, answerIndex: Int, feedback: QuizFeedbackUi?): ChoiceLook = when {
    feedback == null -> ChoiceLook.NORMAL
    index == answerIndex -> ChoiceLook.CORRECT
    index == feedback.selectedIndex -> ChoiceLook.PICKED
    else -> ChoiceLook.FADED
}

@Composable
private fun ChoiceButton(
    choice: QuizChoiceUi,
    look: ChoiceLook,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = choiceLabel(choice)
    val description = when (look) {
        ChoiceLook.CORRECT -> stringResource(R.string.cd_quiz_option_correct, label)
        ChoiceLook.PICKED -> stringResource(R.string.cd_quiz_option_wrong, label)
        else -> label
    }
    val container = when (look) {
        ChoiceLook.CORRECT -> MaterialTheme.colorScheme.primaryContainer
        ChoiceLook.PICKED -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when (look) {
        ChoiceLook.CORRECT -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ChoiceMinHeight)
            .graphicsLayer { alpha = if (look == ChoiceLook.FADED) FADED_ALPHA else 1f }
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            },
        shape = MaterialTheme.shapes.large,
        color = container,
        border = BorderStroke(CardBorder, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = DinoDimens.SpaceL, vertical = DinoDimens.SpaceS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
        ) {
            ChoiceVisual(choice)
            Text(text = label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (look == ChoiceLook.CORRECT) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
            }
        }
    }
}

/** 글을 잘 못 읽는 아이를 위해 보기마다 그림을 함께(공룡은 도트 그림, 시대·식성·나라는 아이콘). */
@Composable
private fun ChoiceVisual(choice: QuizChoiceUi) {
    when (choice) {
        is QuizChoiceUi.SpeciesChoice -> DinoImage(speciesId = choice.speciesId, modifier = Modifier.size(ChoiceImage))
        is QuizChoiceUi.DietChoice -> ChoiceIcon(choice.diet.iconRes(), colored = true)
        is QuizChoiceUi.PeriodChoice -> ChoiceIcon(R.drawable.ic_info_period, colored = false)
        is QuizChoiceUi.RegionChoice -> ChoiceIcon(R.drawable.ic_info_region, colored = false)
    }
}

@Composable
private fun ChoiceIcon(iconRes: Int, colored: Boolean) {
    Box(
        modifier = Modifier
            .size(ChoiceImage)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (colored) Color.Unspecified else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(DinoDimens.IconLarge),
        )
    }
}

@Composable
private fun choiceLabel(choice: QuizChoiceUi): String = when (choice) {
    is QuizChoiceUi.PeriodChoice -> stringResource(choice.period.labelRes())
    is QuizChoiceUi.DietChoice -> stringResource(choice.diet.labelRes())
    is QuizChoiceUi.SpeciesChoice -> choice.name
    is QuizChoiceUi.RegionChoice ->
        if (choice.country == QuizGenerator.KOREA) stringResource(R.string.quiz_region_korea) else choice.country
}

@Composable
private fun FeedbackPanel(question: QuizQuestionUi, feedback: QuizFeedbackUi) {
    val pop = remember { Animatable(POP_START) }
    LaunchedEffect(feedback) {
        pop.snapTo(POP_START)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(DinoDimens.SpaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS),
    ) {
        if (feedback.correct) {
            Text(
                text = stringResource(R.string.quiz_correct_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
                Icon(
                    painter = painterResource(R.drawable.ic_diamond),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(DinoDimens.IconLarge),
                )
                Text(
                    text = stringResource(R.string.quiz_correct_reward, formatAmount(feedback.diamonds)),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            val answer = choiceLabel(question.choices[question.answerIndex])
            Text(text = stringResource(R.string.quiz_wrong_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(
                    if (hasFinalConsonant(answer)) R.string.quiz_wrong_answer_batchim else R.string.quiz_wrong_answer_vowel,
                    answer,
                ),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = question.fact?.let { stringResource(R.string.quiz_fact, it) } ?: stringResource(R.string.quiz_fact_locked),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DonePanel(uiState: QuizUiState, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = DinoDimens.SpaceXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DinoDimens.SpaceM),
    ) {
        DinoImage(
            speciesId = GameConfig.Character.DEFAULT_SPECIES_ID,
            animate = true,
            modifier = Modifier.size(SubjectImage),
        )
        Text(
            text = stringResource(R.string.quiz_done_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(
                R.string.quiz_done_score,
                formatAmount(uiState.total.toLong()),
                formatAmount(uiState.correctCount.toLong()),
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DinoDimens.SpaceS)) {
            Icon(
                painter = painterResource(R.drawable.ic_diamond),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(DinoDimens.IconLarge),
            )
            Text(
                text = stringResource(R.string.quiz_done_diamonds, formatAmount(uiState.earnedDiamonds)),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = stringResource(R.string.quiz_done_tomorrow),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DinoPrimaryButton(text = stringResource(R.string.action_ok), onClick = onDone, modifier = Modifier.fillMaxWidth())
    }
}

private val CardBorder = 2.dp
private val SubjectImage = 144.dp
private val ChoiceImage = 56.dp

/** 명세: 보기 버튼 64dp 이상. */
private val ChoiceMinHeight = 72.dp
private const val FADED_ALPHA = 0.5f
private const val POP_START = 0.8f

// ─── 미리보기 (가짜 UiState) ───

private val PreviewPeriodQuestion = QuizQuestionUi(
    index = 0,
    type = QuizType.PERIOD,
    subjectSpeciesId = "stegosaurus",
    subjectName = "스테고사우루스",
    subjectOwned = true,
    choices = Period.entries.map { QuizChoiceUi.PeriodChoice(it) },
    answerIndex = 1,
    fact = "등에 커다란 골판이 두 줄로 나 있었어요.",
)

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun QuizQuestionPreview() {
    DinoTheme {
        QuizContent(
            uiState = QuizUiState(isLoading = false, dateKey = "2026-11-22", total = 3, question = PreviewPeriodQuestion, remainingAfterThis = 2),
            onEvent = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun QuizWrongPreview() {
    val question = QuizQuestionUi(
        index = 1,
        type = QuizType.DIET,
        subjectSpeciesId = "velociraptor",
        subjectName = "벨로키랍토르",
        subjectOwned = true,
        choices = Diet.entries.map { QuizChoiceUi.DietChoice(it) },
        answerIndex = 1,
        fact = "칠면조만 한 작은 몸에 깃털이 있었어요.",
    )
    DinoTheme {
        QuizContent(
            uiState = QuizUiState(
                isLoading = false,
                dateKey = "2026-11-22",
                total = 3,
                question = question,
                feedback = QuizFeedbackUi(selectedIndex = 0, correct = false, diamonds = 0),
                remainingAfterThis = 1,
            ),
            onEvent = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun QuizSilhouettePreview() {
    val question = QuizQuestionUi(
        index = 2,
        type = QuizType.SILHOUETTE,
        subjectSpeciesId = "triceratops",
        subjectName = "트리케라톱스",
        subjectOwned = true,
        choices = listOf(
            QuizChoiceUi.SpeciesChoice("velociraptor", "벨로키랍토르"),
            QuizChoiceUi.SpeciesChoice("triceratops", "트리케라톱스"),
            QuizChoiceUi.SpeciesChoice("stegosaurus", "스테고사우루스"),
        ),
        answerIndex = 1,
        fact = null,
    )
    DinoTheme {
        QuizContent(
            uiState = QuizUiState(
                isLoading = false,
                dateKey = "2026-11-22",
                total = 3,
                question = question,
                feedback = QuizFeedbackUi(selectedIndex = 1, correct = true, diamonds = 2),
                correctCount = 2,
            ),
            onEvent = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun QuizDonePreview() {
    DinoTheme {
        QuizContent(
            uiState = QuizUiState(isLoading = false, dateKey = "2026-11-22", total = 3, correctCount = 2),
            onEvent = {},
            onBackClick = {},
        )
    }
}
