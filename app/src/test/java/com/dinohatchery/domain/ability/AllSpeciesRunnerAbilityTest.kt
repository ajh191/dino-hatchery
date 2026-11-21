package com.dinohatchery.domain.ability

import com.dinohatchery.core.config.GameConfig.Runner.Physics
import com.dinohatchery.core.designsystem.dino.GridDinoFrameBounds
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.domain.logic.runner.RunnerEngine
import com.dinohatchery.domain.logic.runner.autoPilot
import com.dinohatchery.feature.minigame.runner.runnerCharacter
import com.dinohatchery.testutil.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * 완료 기준 확인: 30종 모두 자기 도트 모양 + abilities.json 의 능력으로 러닝 게임을 끝까지 돌릴 수 있다.
 * 잘 피하는 로봇이 달리며 능력 버튼이 준비될 때마다 누른다 → 예외 없이 돌고, 쿨타임이 돌아 여러 번 쓴다.
 */
class AllSpeciesRunnerAbilityTest {

    private val dt = Physics.STEP_SECONDS

    @Test
    fun `30종 모두 자기 능력으로 달리고 액티브는 쿨타임마다 다시 쓸 수 있다`() {
        val all = TestAssets.abilities
        assertEquals(30, all.size)
        for ((id, abilities) in all) {
            val character = GridDinoFrameBounds.runnerCharacter(id) ?: RunnerCharacter.Fallback
            val abilityEngine = RunnerAbilityEngine.forAbilities(abilities, Random(id.hashCode()))
            val engine = RunnerEngine(Random(id.hashCode()), character = character, abilityEngine = abilityEngine)
            var uses = 0
            repeat((RUN_SECONDS / dt).toInt()) {
                if (engine.isOver) return@repeat
                engine.autoPilot()
                if (engine.abilities.isReady) {
                    engine.activateAbility()
                    uses++
                }
                engine.step(dt)
            }
            assertTrue(id, engine.distance > MIN_DISTANCE)
            assertEquals(id, abilities.activeAbility?.type, engine.abilities.activeType)
            if (abilities.activeAbility != null && !engine.isOver) {
                assertTrue("$id: 능력을 ${uses}번 썼어요", uses >= 2)
            }
        }
    }

    private companion object {
        const val RUN_SECONDS = 60.0
        const val MIN_DISTANCE = 15.0
    }
}
