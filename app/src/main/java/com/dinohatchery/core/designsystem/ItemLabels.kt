package com.dinohatchery.core.designsystem

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dinohatchery.R
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.ItemType

/** 가속 아이템 이름 (자동 망치 / 부화 물약 / 부화 망치). */
@StringRes
fun ItemType.labelRes(): Int = when (this) {
    ItemType.AUTO_HAMMER -> R.string.item_auto_hammer
    ItemType.POTION -> R.string.item_potion
    ItemType.HATCH_HAMMER -> R.string.item_hatch_hammer
}

/**
 * 목적격 조사가 붙은 이름 ("자동 망치를", "부화 물약을").
 * 결정: 한국어 조사(을/를, 이/가)는 받침에 따라 달라서 이름마다 문자열을 따로 둔다.
 */
@StringRes
fun ItemType.objectLabelRes(): Int = when (this) {
    ItemType.AUTO_HAMMER -> R.string.item_auto_hammer_object
    ItemType.POTION -> R.string.item_potion_object
    ItemType.HATCH_HAMMER -> R.string.item_hatch_hammer_object
}

/** 주격 조사가 붙은 이름 ("자동 망치가", "부화 물약이"). */
@StringRes
fun ItemType.subjectLabelRes(): Int = when (this) {
    ItemType.AUTO_HAMMER -> R.string.item_auto_hammer_subject
    ItemType.POTION -> R.string.item_potion_subject
    ItemType.HATCH_HAMMER -> R.string.item_hatch_hammer_subject
}

/** 아이템 그림(원본 색 유지 → tint = Color.Unspecified 로 그린다). */
@DrawableRes
fun ItemType.iconRes(): Int = when (this) {
    ItemType.AUTO_HAMMER -> R.drawable.ic_item_auto_hammer
    ItemType.POTION -> R.drawable.ic_item_potion
    ItemType.HATCH_HAMMER -> R.drawable.ic_item_hatch_hammer
}

/** 한 줄 설명. 숫자는 GameConfig 에서 읽는다(밸런스를 바꾸면 문구도 따라 바뀐다). */
@Composable
fun ItemType.description(): String = when (this) {
    ItemType.AUTO_HAMMER -> stringResource(
        R.string.item_auto_hammer_desc,
        formatAmount(GameConfig.Accelerator.AUTO_HAMMER_DURATION_SECONDS.toLong()),
        formatAmount(GameConfig.Accelerator.AUTO_HAMMER_TAPS_PER_SECOND.toLong()),
    )
    ItemType.POTION -> stringResource(
        R.string.item_potion_desc,
        formatAmount(GameConfig.Accelerator.POTION_REMAINING_PERCENT.toLong()),
    )
    ItemType.HATCH_HAMMER -> stringResource(
        R.string.item_hatch_hammer_desc,
        formatAmount(GameConfig.Accelerator.HATCH_HAMMER_TAPS.toLong()),
    )
}
