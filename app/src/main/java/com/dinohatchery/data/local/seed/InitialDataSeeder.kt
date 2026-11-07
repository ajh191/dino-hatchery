package com.dinohatchery.data.local.seed

import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.TransactionRunner
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 최초 실행 시 "신규 유저 초기 상태" 를 한 번만 넣는다.
 *
 * 한 번만 실행되는 이유:
 * 1. "시드됐나?" 확인과 쓰기를 같은 DB 트랜잭션 안에서 한다 → 중간에 앱이 죽으면 전부 롤백돼
 *    다음 실행에서 처음부터 다시 시드한다(반쪽 데이터 없음). 커밋되면 다음 실행부터는 확인에서 멈춘다.
 * 2. 앱 안에서 동시에 여러 번 불려도 [mutex] 로 줄 세운다.
 *    (프로세스가 달라도 SQLite 쓰기 트랜잭션이 직렬화돼 두 번째는 isSeeded = true 를 본다.)
 *
 * 결정: "시드 완료" 표시를 DataStore 플래그로 따로 두지 않는다. DB 와 DataStore 는 함께 커밋되지 않아
 * 그 사이에 앱이 죽거나 백업 복원 시점이 어긋나면 중복 시드/누락이 생길 수 있기 때문이다.
 */
@Singleton
class InitialDataSeeder @Inject constructor(
    private val store: InitialSeedStore,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    /** 이번 호출에서 시드를 넣었으면 true, 이미 들어가 있었으면 false. */
    suspend fun seedIfNeeded(): Boolean = mutex.withLock {
        transactionRunner {
            if (store.isSeeded()) {
                false
            } else {
                store.write(NewUserSeed.fromConfig(clock.nowMillis()))
                true
            }
        }
    }
}
