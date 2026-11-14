package com.dinohatchery.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dinohatchery.R
import com.dinohatchery.domain.model.CollectionCondition

/**
 * 도감 컬렉션 보상 이름 (GameConfig.Collections 의 id → strings.xml collection_{id}).
 * 결정: 리소스 이름을 문자열로 찾지 않고(getIdentifier) 표로 둔다 → 빠진 이름은 단위 테스트가 잡는다.
 */
object CollectionNames {
    val BY_ID: Map<String, Int> = mapOf(
        "triassic_explorer" to R.string.collection_triassic_explorer,
        "jurassic_explorer" to R.string.collection_jurassic_explorer,
        "cretaceous_explorer" to R.string.collection_cretaceous_explorer,
        "herbivore_friends" to R.string.collection_herbivore_friends,
        "carnivore_hunters" to R.string.collection_carnivore_hunters,
        "korean_dinosaurs" to R.string.collection_korean_dinosaurs,
        "legendary_collector" to R.string.collection_legendary_collector,
    )

    /** 표에 없는 id(나중에 더한 보상)는 "도감 보상" 으로 보여 준다. */
    @StringRes
    fun nameRes(rewardId: String): Int = BY_ID[rewardId] ?: R.string.screen_collection_rewards
}

/** 조건 설명: "트라이아스기 공룡을 모두 모아요", "초식 공룡을 5마리 모아요". */
@Composable
fun CollectionCondition.description(): String = when (this) {
    is CollectionCondition.AllOfPeriod ->
        stringResource(R.string.collection_condition_all_of, stringResource(period.labelRes()))
    is CollectionCondition.AllOfGrade ->
        stringResource(R.string.collection_condition_all_of_grade, stringResource(grade.labelRes()))
    CollectionCondition.AllKorean -> stringResource(R.string.collection_condition_korean)
    is CollectionCondition.CountOfDiet ->
        stringResource(R.string.collection_condition_diet, stringResource(diet.labelRes()), formatAmount(count.toLong()))
}
