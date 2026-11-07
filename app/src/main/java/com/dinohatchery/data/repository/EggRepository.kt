package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import kotlinx.coroutines.flow.Flow

/** 보유 알 저장소. 부화대에 올린 알은 [inventoryEggs] 에서 빠진다. */
interface EggRepository {
    val inventoryEggs: Flow<List<Egg>>

    suspend fun get(eggId: Long): Egg?

    /** 새 알을 넣고 eggId 를 돌려준다. */
    suspend fun add(grade: EggGrade, colorVariant: Int, source: EggSource, acquiredAt: Long): Long

    /** 부화가 끝난 알을 지운다. 없으면 false. */
    suspend fun remove(eggId: Long): Boolean
}
