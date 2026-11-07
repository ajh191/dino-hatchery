package com.dinohatchery.core.designsystem

import androidx.annotation.StringRes
import com.dinohatchery.R
import com.dinohatchery.domain.model.EggGrade

/** 등급 이름: "일반" / "희귀" / "전설". */
@StringRes
fun EggGrade.labelRes(): Int = when (this) {
    EggGrade.COMMON -> R.string.grade_common
    EggGrade.RARE -> R.string.grade_rare
    EggGrade.LEGENDARY -> R.string.grade_legendary
}

/** 알 이름: "일반 알" / "희귀 알" / "전설 알". */
@StringRes
fun EggGrade.eggLabelRes(): Int = when (this) {
    EggGrade.COMMON -> R.string.egg_grade_common
    EggGrade.RARE -> R.string.egg_grade_rare
    EggGrade.LEGENDARY -> R.string.egg_grade_legendary
}
