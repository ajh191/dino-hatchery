package com.dinohatchery.domain.logic.runner.sim

import com.dinohatchery.core.config.GameConfig.Ability.Simulation as Sim
import com.dinohatchery.core.designsystem.dino.GridDinoFrameBounds
import com.dinohatchery.domain.logic.runner.RunnerCharacter
import com.dinohatchery.feature.minigame.runner.runnerCharacter
import com.dinohatchery.testutil.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 완료 기준: 밸런스 시뮬레이터로 30종을 같은 장애물 순서·같은 시드로 여러 번 자동 플레이했을 때
 * 가장 높은 평균 골드가 가장 낮은 평균 골드의 2배 이내 (결정 D-230·D-231).
 * 결과 표는 build/reports/balance/runner-balance.md 에 남긴다.
 */
class RunnerBalanceSimulationTest {

    private val names = TestAssets.dinosaurs.associate { it.id to it.nameKo }
    private val simulator = RunnerBalanceSimulator(
        characterOf = { GridDinoFrameBounds.runnerCharacter(it) ?: RunnerCharacter.Fallback },
    )

    @Test
    fun `30종 평균 골드 차이가 2배 이내`() {
        val report = simulator.simulateAll(TestAssets.abilities)
        val table = report.table(names)
        val out = File(if (File("build").exists()) "build" else "app/build", "reports/balance/runner-balance.md")
        out.parentFile.mkdirs()
        out.writeText("# 러닝 밸런스 시뮬레이션\n\n판 수 ${Sim.RUNS_PER_SPECIES}, 시드 ${Sim.SEED}, 최대 ${Sim.MAX_SECONDS}초\n\n$table\n")
        println(table)

        assertEquals(30, report.species.size)
        assertTrue("평균 골드 비율이 2배를 넘어요:\n$table", report.isBalanced)
    }

    @Test
    fun `같은 시드면 결과가 같다(장애물 순서·실수 순간이 같다)`() {
        val a = simulator.simulate("velociraptor", TestAssets.abilities["velociraptor"])
        val b = simulator.simulate("velociraptor", TestAssets.abilities["velociraptor"])
        assertEquals(a, b)
    }
}
