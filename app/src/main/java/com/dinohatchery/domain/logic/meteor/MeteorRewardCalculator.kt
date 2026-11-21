package com.dinohatchery.domain.logic.meteor

import com.dinohatchery.core.config.GameConfig.Meteor
import com.dinohatchery.domain.logic.RewardRoller
import com.dinohatchery.domain.model.MeteorReward
import com.dinohatchery.domain.model.MeteorRunResult
import com.dinohatchery.domain.model.Reward
import kotlin.random.Random

/**
 * 운석 부수기 보상 (FN-GAME-002).
 * 성공: 골드 200(공룡 보너스 REWARD 면 +50%/+100%) + 30% 확률로 부화 망치 1개.
 * 실패(시간 초과): 골드 30 — 보너스와 상관없이 그대로(명세 12-4). 수치는 [Meteor] 에서 읽는다.
 */
object MeteorRewardCalculator {

    private const val PERCENT = 100

    fun calculate(run: MeteorRunResult, random: Random): MeteorReward =
        if (run.broken) {
            MeteorReward(base = successReward(run.rewardBonusPercent), bonus = RewardRoller.roll(Meteor.SUCCESS_BONUS, random))
        } else {
            MeteorReward(base = Meteor.FAILURE_REWARD, bonus = null)
        }

    /** 성공 골드에 REWARD 퍼센트를 더한다(골드가 아닌 보상이면 그대로). */
    private fun successReward(bonusPercent: Int): Reward {
        val base = Meteor.SUCCESS_REWARD
        if (bonusPercent <= 0 || base !is Reward.Gold) return base
        return Reward.Gold(base.amount * (PERCENT + bonusPercent) / PERCENT)
    }
}
