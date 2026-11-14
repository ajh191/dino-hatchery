package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.AddDinosaurResult
import com.dinohatchery.domain.model.OwnedDinosaur
import kotlinx.coroutines.flow.Flow

/** 보유 공룡(도감 등록) 저장소. */
interface OwnedDinosaurRepository {
    val ownedDinosaurs: Flow<List<OwnedDinosaur>>

    /** 지금 보유 공룡. 트랜잭션 안에서 조건을 다시 확인할 때 쓴다(Flow 는 트랜잭션 밖에서 흐른다). */
    suspend fun getAll(): List<OwnedDinosaur>

    /** 한 마리 추가. 처음 얻은 종이면 isNew = true (도감 신규 등록). */
    suspend fun addOne(speciesId: String, now: Long): AddDinosaurResult
}
