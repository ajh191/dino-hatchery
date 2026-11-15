package com.dinohatchery.data.repository

import kotlinx.coroutines.flow.Flow

/** 미니게임 플레이 캐릭터 선택 저장소 (FN-GAME-003). 고른 공룡 id 하나만 저장한다. */
interface PlayCharacterRepository {
    /** 고른 공룡 id. 고른 적이 없으면 null(기본 캐릭터). */
    val selectedSpeciesId: Flow<String?>

    suspend fun select(speciesId: String)

    /** 고른 것을 지운다(로그아웃으로 기기 기록을 초기화할 때, FN-SYS-003) → 기본 캐릭터로 돌아간다. */
    suspend fun clear()
}
