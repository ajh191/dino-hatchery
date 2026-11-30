package com.dinohatchery.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 프로필 공룡 (FN-SYS-006, 단일 행 id = 0).
 * 결정(D-309): 행이 없으면 아직 고른 적이 없는 것이고 기본값(벨로키랍토르)으로 읽는다 → 신규 유저·업데이트한 유저에게 행을 넣지 않아도 된다.
 */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val profileSpeciesId: String,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}
