package com.dinohatchery.core.designsystem

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dinohatchery.R
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.Period

/** 시대 이름: "트라이아스기" / "쥐라기" / "백악기" (세부 시대 "후기 쥐라기" 는 json 의 periodDetail). */
@StringRes
fun Period.labelRes(): Int = when (this) {
    Period.TRIASSIC -> R.string.period_triassic
    Period.JURASSIC -> R.string.period_jurassic
    Period.CRETACEOUS -> R.string.period_cretaceous
}

/** 식성 이름: "초식" / "육식" / "잡식". */
@StringRes
fun Diet.labelRes(): Int = when (this) {
    Diet.HERBIVORE -> R.string.diet_herbivore
    Diet.CARNIVORE -> R.string.diet_carnivore
    Diet.OMNIVORE -> R.string.diet_omnivore
}

/** 식성 쉬운 설명: "풀과 나뭇잎을 먹어요" 등. */
@StringRes
fun Diet.descriptionRes(): Int = when (this) {
    Diet.HERBIVORE -> R.string.diet_herbivore_desc
    Diet.CARNIVORE -> R.string.diet_carnivore_desc
    Diet.OMNIVORE -> R.string.diet_omnivore_desc
}

/** 식성 픽토그램 (FN-DOCK-002): 초식 = 잎, 육식 = 고기, 잡식 = 잎 + 고기. 색이 들어 있어 tint 없이 쓴다. */
@DrawableRes
fun Diet.iconRes(): Int = when (this) {
    Diet.HERBIVORE -> R.drawable.ic_diet_herbivore
    Diet.CARNIVORE -> R.drawable.ic_diet_carnivore
    Diet.OMNIVORE -> R.drawable.ic_diet_omnivore
}

/** "초식" 또는 보충 설명이 있으면 "초식 (추정)", "육식 (주로 물고기)". */
@Composable
fun dietText(species: DinosaurSpecies): String {
    val label = stringResource(species.diet.labelRes())
    val note = species.dietNote
    return if (note.isNullOrBlank()) label else stringResource(R.string.dex_diet_with_note, label, note)
}

/** 몸길이: "약 9m" / "약 5~10m" / "약 20m 이상" (D-023). */
@Composable
fun lengthText(species: DinosaurSpecies): String {
    val min = formatMeters(species.lengthM)
    val max = species.lengthMaxM
    return when {
        max != null -> stringResource(R.string.dex_length_range, min, formatMeters(max))
        species.lengthAtLeast -> stringResource(R.string.dex_length_at_least, min)
        else -> stringResource(R.string.dex_length_about, min)
    }
}
