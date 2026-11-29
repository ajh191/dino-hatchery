package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 명세 16절 공룡 호감도. 보유한 공룡마다 한 행(미획득 공룡은 행이 없다).
 * 결정(D-290): 보유 공룡인데 행이 없으면(이전 기록 복원 등) 하트 1·점수 0 으로 읽는다.
 * @param rewardedLevel 단계 보상을 이미 준 가장 높은 단계 → 같은 단계 다이아를 두 번 주지 않는다.
 */
@Entity(tableName = "affection")
data class AffectionEntity(
    @PrimaryKey val speciesId: String,
    val points: Int,
    val level: Int,
    val rewardedLevel: Int,
)
