package com.dinohatchery.domain.logic.meteor

import com.dinohatchery.core.config.GameConfig.Meteor
import com.dinohatchery.domain.logic.RewardRoller
import com.dinohatchery.domain.model.MeteorReward
import com.dinohatchery.domain.model.MeteorRunResult
import kotlin.random.Random

/**
 * 운석 부수기 보상 (FN-GAME-002).
 * 성공: 골드 200 + 30% 확률로 부화 망치 1개. 실패(시간 초과): 골드 30. 수치는 [Meteor] 에서 읽는다.
 */
object MeteorRewardCalculator {

    fun calculate(run: MeteorRunResult, random: Random): MeteorReward =
        if (run.broken) {
            MeteorReward(base = Meteor.SUCCESS_REWARD, bonus = RewardRoller.roll(Meteor.SUCCESS_BONUS, random))
        } else {
            MeteorReward(base = Meteor.FAILURE_REWARD, bonus = null)
        }
}
