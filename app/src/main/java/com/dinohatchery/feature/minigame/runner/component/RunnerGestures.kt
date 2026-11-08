package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.dp

/** 러너 입력 두 가지. */
internal enum class RunnerGesture { JUMP, SLIDE }

/**
 * 순수 판정. 누른 곳에서 세로로 [dragY](px, 아래 +) 만큼 움직였고 [released] 면 손을 뗐다.
 * - 아래로 [thresholdPx] 이상 = 슬라이딩, 위로 [thresholdPx] 이상 = 점프(결정: 위로 쓸기도 점프로 받아 준다).
 * - 거의 안 움직이고 손을 떼면(톡) = 점프. 아직 모르면 null.
 */
internal fun classifyRunnerGesture(dragY: Float, released: Boolean, thresholdPx: Float): RunnerGesture? = when {
    dragY >= thresholdPx -> RunnerGesture.SLIDE
    dragY <= -thresholdPx -> RunnerGesture.JUMP
    released -> RunnerGesture.JUMP
    else -> null
}

/**
 * 결정: 톡(점프)은 손을 뗄 때, 아래로 쓸기(슬라이딩)는 기준만큼 움직이는 순간 처리한다.
 * 누르자마자 점프하면 아래로 쓸려던 아이도 먼저 뛰어 버리기 때문이다.
 * 누른 채 [HOLD_TO_JUMP_MILLIS] 동안 가만히 있으면 점프하고, 그대로 아래로 쓸면 이어서 슬라이딩한다.
 * 손가락이 여러 개여도 처음 닿은 손가락 하나만 본다.
 */
internal suspend fun PointerInputScope.detectRunnerGestures(onJump: () -> Unit, onSlide: () -> Unit) {
    val threshold = SwipeThreshold.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val decided = withTimeoutOrNull(HOLD_TO_JUMP_MILLIS) { awaitDecision(down.id, down.position.y, threshold) }
        when (decided) {
            RunnerGesture.SLIDE -> onSlide()
            RunnerGesture.JUMP -> onJump()
            null -> {
                onJump()
                if (awaitDecision(down.id, down.position.y, threshold) == RunnerGesture.SLIDE) onSlide()
            }
        }
    }
}

/** 그 손가락의 움직임을 따라가다 판정이 나면 돌려준다. 손가락이 사라지면 null. */
private suspend fun AwaitPointerEventScope.awaitDecision(pointerId: PointerId, downY: Float, threshold: Float): RunnerGesture? {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == pointerId } ?: return null
        classifyRunnerGesture(change.position.y - downY, released = !change.pressed, thresholdPx = threshold)
            ?.let { return it }
    }
}

/** 이만큼 세로로 움직여야 쓸기로 본다(시스템 터치 슬롭보다 넉넉하게). */
private val SwipeThreshold = 24.dp
private const val HOLD_TO_JUMP_MILLIS = 200L
