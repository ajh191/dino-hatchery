package com.dinohatchery.testutil

import com.dinohatchery.core.sound.SoundEffectsListener
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.mission.GameEvent
import com.dinohatchery.domain.mission.GameEventBus
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** 버스에 흐른 이벤트를 모은다. 구독을 먼저 시작해 두므로 이 뒤에 보낸 이벤트는 빠짐없이 들어온다. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.recordEvents(bus: GameEventBus): List<GameEvent> {
    val events = mutableListOf<GameEvent>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { bus.events.collect { events += it } }
    return events
}

/**
 * 실제 [SoundEffectsListener] 를 [bus] 에 붙여 [sound] 로 소리를 낸다 → ViewModel 테스트에서 "이 동작에 이 소리" 를 끝까지 확인한다.
 * 지갑 소리는 [wallet] 을 본다(기본: 지갑 변화 없음).
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.listenSounds(
    bus: GameEventBus,
    sound: FakeSoundManager,
    clock: FakeClock = FakeClock(),
    wallet: Flow<Wallet> = emptyFlow(),
): SoundEffectsListener {
    val listener = SoundEffectsListener(bus, WalletFlowRepository(wallet), sound, clock)
    listener.start(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))
    return listener
}

/** 지갑 흐름만 주는 저장소(소리 테스트용). 쓰기는 하지 않는다. */
private class WalletFlowRepository(override val wallet: Flow<Wallet>) : WalletRepository {
    override suspend fun get(): Wallet? = null
    override suspend fun earn(amount: CurrencyAmount) = Unit
    override suspend fun spend(amount: CurrencyAmount): Boolean = false
}

/**
 * ViewModel 테스트용 묶음: 게임 이벤트 버스 + 실제 [SoundEffectsListener] + [FakeSoundManager].
 * ViewModel 은 이벤트만 보내고 소리는 리스너가 낸다 → "이 동작에 이 소리" 를 끝까지 확인한다.
 * 리스너는 [dispatcher](보통 MainDispatcherRule 의 Unconfined)에서 돌아 보낸 즉시 소리가 기록된다.
 */
class SoundHarness(dispatcher: TestDispatcher, clock: FakeClock = FakeClock()) {
    val bus = GameEventBus()
    val sound = FakeSoundManager()

    init {
        SoundEffectsListener(bus, WalletFlowRepository(emptyFlow()), sound, clock).start(CoroutineScope(dispatcher))
    }
}
