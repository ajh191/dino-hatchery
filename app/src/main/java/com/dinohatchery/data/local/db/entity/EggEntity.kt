package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource

/**
 * 보유 알.
 * 결정: 부화대에 올린 알도 이 테이블에 남기고 IncubatorEntity.eggId 로 가리킨다(색 변형 정보 보존).
 * 인벤토리 목록 = 이 테이블 - 부화대에 올린 알. 부화가 끝나면 행을 지운다.
 */
@Entity(tableName = "egg")
data class EggEntity(
    @PrimaryKey(autoGenerate = true) val eggId: Long = 0,
    val grade: EggGrade,
    val colorVariant: Int,
    val source: EggSource,
    val acquiredAt: Long,
)
