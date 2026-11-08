package com.dinohatchery.feature.minigame.runner.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 3.2.2 입력: 톡 = 점프, 아래로 쓸기 = 슬라이딩, 위로 쓸기 = 점프. */
class RunnerGestureTest {

    private val threshold = 60f

    @Test
    fun `거의 안 움직이고 손을 떼면 점프`() {
        assertEquals(RunnerGesture.JUMP, classifyRunnerGesture(dragY = 5f, released = true, thresholdPx = threshold))
    }

    @Test
    fun `아래로 기준만큼 쓸면 손을 떼기 전에 바로 슬라이딩`() {
        assertEquals(RunnerGesture.SLIDE, classifyRunnerGesture(dragY = 60f, released = false, thresholdPx = threshold))
    }

    @Test
    fun `위로 쓸어도 점프`() {
        assertEquals(RunnerGesture.JUMP, classifyRunnerGesture(dragY = -80f, released = false, thresholdPx = threshold))
    }

    @Test
    fun `누른 채 조금만 움직였으면 아직 모른다`() {
        assertNull(classifyRunnerGesture(dragY = 30f, released = false, thresholdPx = threshold))
        assertNull(classifyRunnerGesture(dragY = -30f, released = false, thresholdPx = threshold))
    }

    @Test
    fun `아래로 쓸다가 떼도 슬라이딩이 먼저다`() {
        assertEquals(RunnerGesture.SLIDE, classifyRunnerGesture(dragY = 100f, released = true, thresholdPx = threshold))
    }
}
