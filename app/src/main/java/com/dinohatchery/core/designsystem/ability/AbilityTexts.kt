package com.dinohatchery.core.designsystem.ability

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.ability.MeteorBonus
import com.dinohatchery.domain.ability.MeteorBonusCalculator
import com.dinohatchery.domain.ability.MeteorBonusType
import kotlin.math.roundToLong

/**
 * 운석 부수기 보너스 한 줄 (명세 12-2·12-4). 캐릭터 선택·도감 상세·운석 부수기 화면이 같은 문구를 쓴다.
 * 숫자는 [MeteorBonusCalculator] 가 실제로 쓰는 값에서 읽는다 → 전설 강화 수치가 문구에도 그대로 나온다.
 */
@Composable
fun meteorBonusText(bonus: MeteorBonus): String {
    val c = MeteorBonusCalculator(bonus)
    return when (bonus.type) {
        MeteorBonusType.WEAK_SPOT -> stringResource(
            R.string.meteor_bonus_weak_spot,
            formatDecimal(c.weakSpotDamage.toDouble() / GameConfig.Meteor.DAMAGE_PER_TAP),
        )
        MeteorBonusType.COMBO -> stringResource(R.string.meteor_bonus_combo, formatDecimal(c.comboStage2Percent / PERCENT))
        MeteorBonusType.FINISHER -> stringResource(R.string.meteor_bonus_finisher, formatDecimal(c.finisherPercent / PERCENT))
        MeteorBonusType.BITE -> stringResource(R.string.meteor_bonus_bite, formatDecimal(c.damagePercent / PERCENT))
        MeteorBonusType.TIME -> stringResource(R.string.meteor_bonus_time, formatDecimal(c.extraTimeMillis / MILLIS_PER_SECOND))
        MeteorBonusType.REWARD -> stringResource(R.string.meteor_bonus_reward, c.rewardBonusPercent.toString())
        MeteorBonusType.HELPER -> stringResource(
            R.string.meteor_bonus_helper,
            formatDecimal((c.helperIntervalMillis ?: 0L) / MILLIS_PER_SECOND),
        )
    }
}

/** 2.0 → "2", 1.5 → "1.5", 0.5 → "0.5" (소수 첫째 자리까지). */
fun formatDecimal(value: Double): String {
    val tenths = (value * TENTHS).roundToLong()
    return if (tenths % TENTHS.toLong() == 0L) (tenths / TENTHS.toLong()).toString() else (tenths / TENTHS).toString()
}

private const val PERCENT = 100.0
private const val MILLIS_PER_SECOND = 1_000.0
private const val TENTHS = 10.0
