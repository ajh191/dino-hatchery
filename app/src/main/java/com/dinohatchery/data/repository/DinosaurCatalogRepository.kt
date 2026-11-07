package com.dinohatchery.data.repository

import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade

/** 공룡 종 정적 데이터(assets/dinosaurs.json) 저장소. 바뀌지 않는 데이터라 Flow 가 아니라 suspend 조회. */
interface DinosaurCatalogRepository {
    /** json 순서(도감 번호 순) 그대로. */
    suspend fun getAll(): List<DinosaurSpecies>

    suspend fun get(id: String): DinosaurSpecies?

    /** 부화 시 같은 등급 풀에서 고를 때 쓴다 (FN-MAIN-003). */
    suspend fun getByGrade(grade: EggGrade): List<DinosaurSpecies>
}
