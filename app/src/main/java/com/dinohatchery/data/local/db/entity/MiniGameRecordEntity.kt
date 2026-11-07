package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dinohatchery.domain.model.MiniGameType

/** 미니게임별 최고 기록. 행이 없으면 기록 없음(0점). */
@Entity(tableName = "mini_game_record")
data class MiniGameRecordEntity(
    @PrimaryKey val gameType: MiniGameType,
    val bestScore: Long,
)
