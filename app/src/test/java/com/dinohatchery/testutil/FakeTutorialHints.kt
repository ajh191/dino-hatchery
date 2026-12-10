package com.dinohatchery.testutil

import com.dinohatchery.data.repository.TutorialHintRepository
import com.dinohatchery.domain.model.TutorialHint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * 손가락 안내 기록 가짜(메모리). 기본은 "모두 해냄" → 안내와 상관없는 테스트의 화면 상태가 바뀌지 않는다.
 * 안내를 확인하는 테스트는 `FakeTutorialHintRepository(emptySet())` 으로 만든다.
 */
class FakeTutorialHintRepository(initial: Set<TutorialHint> = TutorialHint.entries.toSet()) : TutorialHintRepository {
    val state = MutableStateFlow(initial)
    override val done: Flow<Set<TutorialHint>> = state

    override suspend fun markDone(hint: TutorialHint) {
        state.value = state.value + hint
    }
}
