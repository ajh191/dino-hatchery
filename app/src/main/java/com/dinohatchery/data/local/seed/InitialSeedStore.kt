package com.dinohatchery.data.local.seed

/**
 * 초기 데이터를 쓸 저장소. [InitialDataSeeder] 가 트랜잭션 안에서 [isSeeded] → [write] 순서로 부른다.
 * 구현: RoomInitialSeedStore. 테스트에서는 메모리 가짜로 바꿔 끼운다.
 */
interface InitialSeedStore {
    /** 시드가 이미 들어갔는지. 같은 DB 안에 있는 표시를 봐야 시드와 원자적으로 함께 커밋된다. */
    suspend fun isSeeded(): Boolean

    suspend fun write(seed: NewUserSeed)
}
