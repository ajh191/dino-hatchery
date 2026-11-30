package com.dinohatchery.data.sync

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.AccountMode
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.CloudUser
import com.dinohatchery.testutil.FakeAuthRepository
import com.dinohatchery.testutil.FakeClock
import com.dinohatchery.testutil.FakeCloudSaveDataSource
import com.dinohatchery.testutil.FakeLocalChangeSource
import com.dinohatchery.testutil.FakeSaveSnapshotStore
import com.dinohatchery.testutil.newUserSnapshot
import com.dinohatchery.testutil.withDinosaurs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FN-SYS-004 SyncManager: 업로드 시점(5초 디바운스·ON_STOP·지금 저장하기), 로그인 직후 병합, 로그아웃.
 * 시간은 가상 시간(runTest)으로 흐른다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncManagerTest {

    private val clock = FakeClock()
    private val cloud = FakeCloudSaveDataSource()
    private val changes = FakeLocalChangeSource()
    private val user = CloudUser(uid = "uid-1", displayName = "공룡 박사")
    private val debounce = GameConfig.CloudSave.UPLOAD_DEBOUNCE_MILLIS

    /** 게스트로 공룡 3마리(처음 받은 벨로키랍토르 + 2마리)를 모으고 골드를 번 기기 기록. */
    private fun playedSave() = newUserSnapshot(clock.now)
        .withDinosaurs("eoraptor", "koreanosaurus")
        .copy(wallet = WalletSnapshot(gold = 1_850, diamond = 50))

    private fun TestScope.newSync(store: SaveSnapshotStore, auth: FakeAuthRepository) =
        SyncManager(store, cloud, auth, changes, clock, backgroundScope)

    // ─── 업로드 시점 ───

    @Test
    fun `주요 이벤트 뒤 5초 동안 조용하면 한 번만 올린다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid)
        val store = FakeSaveSnapshotStore(clock, playedSave())
        newSync(store, auth).start()
        runCurrent()

        changes.change()
        advanceTimeBy(2_000)
        changes.change()
        advanceTimeBy(2_000)
        changes.change()
        advanceTimeBy(debounce - 1)
        assertEquals(0, cloud.saveCount)

        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, cloud.saveCount)
        assertEquals(store.data.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs)
        assertEquals(clock.now, auth.state.value.lastCloudSavedAt)
        assertEquals(clock.now, auth.state.value.lastPlayedAt)
    }

    @Test
    fun `게스트는 올리지 않고 마지막으로 논 시각만 적는다`() = runTest {
        val auth = FakeAuthRepository.guest()
        val sync = newSync(FakeSaveSnapshotStore(clock), auth)
        sync.start()
        runCurrent()

        changes.change()
        advanceTimeBy(debounce + 1)
        sync.onAppStopped()
        runCurrent()

        assertEquals(0, cloud.saveCount)
        assertEquals(clock.now, auth.state.value.lastPlayedAt)
        assertEquals(UploadResult.NOT_SIGNED_IN, sync.saveNow())
    }

    @Test
    fun `앱이 화면에서 사라지면 기다리지 않고 바로 올린다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid)
        val sync = newSync(FakeSaveSnapshotStore(clock, playedSave()), auth)

        sync.onAppStopped()
        runCurrent()

        assertEquals(1, cloud.saveCount)
    }

    @Test
    fun `지금 저장하기는 서버가 받았는지 알려 준다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid)
        val sync = newSync(FakeSaveSnapshotStore(clock, playedSave()), auth)

        assertEquals(UploadResult.CONFIRMED, sync.saveNow())
        assertEquals(clock.now, auth.state.value.lastCloudSavedAt)

        cloud.rejectWrites = true
        assertEquals(UploadResult.FAILED, sync.saveNow())
    }

    @Test
    fun `오프라인이면 기기에 쌓아 두고 연결되면 올라가 저장 시각이 적힌다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid)
        val sync = newSync(FakeSaveSnapshotStore(clock, playedSave()), auth)
        cloud.goOffline()

        assertEquals(UploadResult.PENDING, sync.saveNow())
        assertNull(auth.state.value.lastCloudSavedAt)
        assertEquals(1, cloud.queuedCount)

        cloud.goOnline()
        runCurrent()
        assertEquals(1, cloud.saveCount)
        assertEquals(clock.now, auth.state.value.lastCloudSavedAt)
    }

    @Test
    fun `Firebase 로그인이 끊겼으면 올리지 않는다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid).apply { firebaseUid = null }
        val sync = newSync(FakeSaveSnapshotStore(clock, playedSave()), auth)

        assertEquals(UploadResult.FAILED, sync.saveNow())
        assertEquals(0, cloud.saveCount + cloud.queuedCount)
    }

    @Test
    fun `앱을 켤 때 계정을 확정하기 전의 Firebase 세션이 남아 있으면 끊는다`() = runTest {
        val auth = FakeAuthRepository.guest().apply { firebaseUid = "half-signed-in" }
        newSync(FakeSaveSnapshotStore(clock), auth).start()
        runCurrent()

        assertNull(auth.firebaseUid)
        assertEquals(AccountMode.GUEST, auth.state.value.mode)
    }

    // ─── 로그인 직후 병합 ───

    @Test
    fun `클라우드 기록이 없으면 기기 기록을 그대로 올리고 계정을 확정한다`() = runTest {
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        val store = FakeSaveSnapshotStore(clock, playedSave())

        val step = newSync(store, auth).beginMerge(user)

        assertEquals(MergeStep.Done(restoredFromCloud = false), step)
        assertEquals(store.data.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs)
        assertEquals(0, store.importCount)
        val account = auth.state.value
        assertEquals(AccountMode.GOOGLE, account.mode)
        assertEquals(user.uid, account.uid)
        assertEquals(user.displayName, account.displayName)
        assertEquals(clock.now, account.lastCloudSavedAt)
        assertTrue(account.startScreenDone)
    }

    @Test
    fun `기기 기록이 초기 상태면 클라우드 기록을 내려받는다`() = runTest {
        val cloudSave = playedSave().copy(updatedAt = clock.now - 1_000)
        cloud.documents[user.uid] = cloudSave
        val auth = FakeAuthRepository().apply { firebaseUid = user.uid } // 시작 화면에서 로그인
        val store = FakeSaveSnapshotStore(clock)

        val step = newSync(store, auth).beginMerge(user)

        assertEquals(MergeStep.Done(restoredFromCloud = true), step)
        assertEquals(cloudSave, store.data)
        assertEquals(0, cloud.saveCount)
        assertEquals(cloudSave.updatedAt, auth.state.value.lastCloudSavedAt)
        assertTrue(auth.state.value.isGoogle)
    }

    @Test
    fun `다른 기기에서 로그인하면 고른 프로필 공룡이 그대로 유지된다`() = runTest {
        val first = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        newSync(FakeSaveSnapshotStore(clock, playedSave().copy(profileSpeciesId = "koreanosaurus")), first).beginMerge(user)
        assertEquals("koreanosaurus", cloud.documents.getValue(user.uid).profileSpeciesId)

        // 새 기기(초기 상태)에서 같은 계정으로 로그인.
        val newDevice = FakeSaveSnapshotStore(clock)
        val step = newSync(newDevice, FakeAuthRepository().apply { firebaseUid = user.uid }).beginMerge(user)

        assertEquals(MergeStep.Done(restoredFromCloud = true), step)
        assertEquals("koreanosaurus", newDevice.data.profileSpeciesId)
    }

    @Test
    fun `계정 기록을 골랐는데 그 기록의 프로필 공룡을 보유하지 않으면 벨로키랍토르로 돌아간다`() = runTest {
        cloud.documents[user.uid] = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus").copy(profileSpeciesId = "koreanosaurus")
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        val store = FakeSaveSnapshotStore(clock, playedSave().copy(profileSpeciesId = "koreanosaurus"))
        val sync = newSync(store, auth)
        sync.beginMerge(user)

        assertEquals(MergeStep.Done(restoredFromCloud = true), sync.resolveMerge(SaveChoice.CLOUD))

        assertEquals(GameConfig.Profile.DEFAULT_SPECIES_ID, store.data.profileSpeciesId)
    }

    @Test
    fun `자동 저장에도 닉네임이 담기고 다른 기기에서 로그인하면 같은 닉네임을 쓴다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid, user.displayName)
        val sync = newSync(FakeSaveSnapshotStore(clock, playedSave()), auth)
        auth.saveNickname("티라노대장")
        assertEquals(UploadResult.CONFIRMED, sync.saveNow())
        assertEquals("티라노대장", cloud.documents.getValue(user.uid).nickname)

        val newDevice = FakeAuthRepository().apply { firebaseUid = user.uid }
        newSync(FakeSaveSnapshotStore(clock), newDevice).beginMerge(user)

        assertEquals("티라노대장", newDevice.state.value.nickname)
        assertFalse(newDevice.state.value.shouldAskNickname)
    }

    @Test
    fun `이 기기 기록을 골라도 계정에 있던 닉네임은 지워지지 않는다`() = runTest {
        cloud.documents[user.uid] = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus").copy(nickname = "티라노대장")
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        val store = FakeSaveSnapshotStore(clock, playedSave())
        val sync = newSync(store, auth)
        sync.beginMerge(user)

        assertEquals(MergeStep.Done(restoredFromCloud = false), sync.resolveMerge(SaveChoice.DEVICE))

        assertEquals("티라노대장", auth.state.value.nickname)
        assertEquals("티라노대장", cloud.documents.getValue(user.uid).nickname)
        assertEquals(store.data.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs)
    }

    @Test
    fun `클라우드가 초기 상태여서 기기 기록을 올릴 때도 계정 닉네임을 지킨다`() = runTest {
        cloud.documents[user.uid] = newUserSnapshot(clock.now).copy(nickname = "티라노대장")
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }

        val step = newSync(FakeSaveSnapshotStore(clock, playedSave()), auth).beginMerge(user)

        assertEquals(MergeStep.Done(restoredFromCloud = false), step)
        assertEquals("티라노대장", auth.state.value.nickname)
        assertEquals("티라노대장", cloud.documents.getValue(user.uid).nickname)
    }

    @Test
    fun `클라우드의 닉네임이 규칙에 맞지 않으면 쓰지 않고 다시 묻는다`() = runTest {
        cloud.documents[user.uid] = playedSave().copy(nickname = "a@b.com")
        val auth = FakeAuthRepository().apply { firebaseUid = user.uid }

        newSync(FakeSaveSnapshotStore(clock), auth).beginMerge(user)

        assertEquals(null, auth.state.value.nickname)
        assertTrue(auth.state.value.shouldAskNickname)
    }

    @Test
    fun `둘 다 진행 기록이 있으면 묻고 계정 기록을 고르면 내려받는다`() = runTest {
        val cloudSave = newUserSnapshot(clock.now - 86_400_000L).withDinosaurs("tyrannosaurus")
            .copy(wallet = WalletSnapshot(gold = 9_000, diamond = 80))
        cloud.documents[user.uid] = cloudSave
        val auth = FakeAuthRepository(AccountState(mode = AccountMode.GUEST, startScreenDone = true, lastPlayedAt = clock.now - 60_000))
            .apply { firebaseUid = user.uid }
        val store = FakeSaveSnapshotStore(clock, playedSave())
        val sync = newSync(store, auth)

        val step = sync.beginMerge(user)

        assertEquals(
            MergeStep.NeedsChoice(
                device = SaveSummary(dinosaurCount = 3, gold = 1_850, lastPlayedAt = clock.now - 60_000),
                cloud = SaveSummary(dinosaurCount = 2, gold = 9_000, lastPlayedAt = cloudSave.updatedAt),
            ),
            step,
        )
        // 고르기 전에는 아무것도 바뀌지 않는다.
        assertFalse(auth.state.value.isGoogle)
        assertEquals(0, store.importCount)

        assertEquals(MergeStep.Done(restoredFromCloud = true), sync.resolveMerge(SaveChoice.CLOUD))
        assertEquals(cloudSave, store.data)
        assertEquals(cloudSave, cloud.documents.getValue(user.uid))
        assertTrue(auth.state.value.isGoogle)
    }

    @Test
    fun `둘 다 진행 기록이 있을 때 이 기기 기록을 고르면 계정 기록을 덮어쓴다`() = runTest {
        cloud.documents[user.uid] = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus")
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        val store = FakeSaveSnapshotStore(clock, playedSave())
        val sync = newSync(store, auth)
        sync.beginMerge(user)

        assertEquals(MergeStep.Done(restoredFromCloud = false), sync.resolveMerge(SaveChoice.DEVICE))

        assertEquals(store.data.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs)
        assertEquals(0, store.importCount)
        assertTrue(auth.state.value.isGoogle)
    }

    @Test
    fun `고르기를 그만두면 기기 기록과 계정이 그대로다`() = runTest {
        val cloudSave = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus")
        cloud.documents[user.uid] = cloudSave
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        val device = playedSave()
        val store = FakeSaveSnapshotStore(clock, device)
        val sync = newSync(store, auth)
        sync.beginMerge(user)

        sync.cancelMerge()

        assertEquals(MergeStep.Failed, sync.resolveMerge(SaveChoice.CLOUD))
        assertEquals(device, store.data)
        assertEquals(cloudSave, cloud.documents.getValue(user.uid))
        assertEquals(AccountMode.GUEST, auth.state.value.mode)
    }

    @Test
    fun `고르는 동안에는 자동 업로드가 계정 기록을 덮어쓰지 않는다`() = runTest {
        val cloudSave = newUserSnapshot(clock.now).withDinosaurs("tyrannosaurus")
        cloud.documents[user.uid] = cloudSave
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        val sync = newSync(FakeSaveSnapshotStore(clock, playedSave()), auth)
        sync.start()
        runCurrent()
        sync.beginMerge(user)

        changes.change()
        advanceTimeBy(debounce + 1)
        sync.onAppStopped()
        runCurrent()

        assertEquals(0, cloud.saveCount)
        assertEquals(cloudSave, cloud.documents.getValue(user.uid))
    }

    @Test
    fun `클라우드를 읽을 수 없으면 실패하고 기기 기록과 계정은 그대로다`() = runTest {
        cloud.goOffline()
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }
        val device = playedSave()
        val store = FakeSaveSnapshotStore(clock, device)

        assertEquals(MergeStep.Failed, newSync(store, auth).beginMerge(user))
        assertEquals(device, store.data)
        assertEquals(AccountMode.GUEST, auth.state.value.mode)
    }

    @Test
    fun `서버가 업로드를 거절하면 계정을 확정하지 않는다`() = runTest {
        cloud.rejectWrites = true
        val auth = FakeAuthRepository.guest().apply { firebaseUid = user.uid }

        assertEquals(MergeStep.Failed, newSync(FakeSaveSnapshotStore(clock, playedSave()), auth).beginMerge(user))
        assertEquals(AccountMode.GUEST, auth.state.value.mode)
    }

    // ─── 로그아웃 ───

    @Test
    fun `로그아웃은 마지막 저장을 확인한 뒤 계정을 지우고 기기 기록을 초기화한다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid)
        val device = playedSave()
        val store = FakeSaveSnapshotStore(clock, device)
        val sync = newSync(store, auth)
        sync.start()
        runCurrent()

        assertEquals(SignOutResult.DONE, sync.signOut())

        assertEquals(device.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs)
        assertEquals(1, store.resetCount)
        assertFalse(SaveMergeRules.hasProgress(store.data))
        assertEquals(AccountState(), auth.state.value)
        assertNull(auth.firebaseUid)

        // 초기화한 기록은 올라가지 않는다(계정 기록이 그대로 남는다).
        changes.change()
        advanceTimeBy(debounce + 1)
        sync.onAppStopped()
        runCurrent()
        assertEquals(1, cloud.saveCount)
        assertEquals(device.dinosaurs, cloud.documents.getValue(user.uid).dinosaurs)
    }

    @Test
    fun `저장을 확인하지 못하면 로그아웃하지 않고 기기 기록을 지우지 않는다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid)
        val device = playedSave()
        val store = FakeSaveSnapshotStore(clock, device)
        cloud.goOffline()

        assertEquals(SignOutResult.NOT_SAVED, newSync(store, auth).signOut())

        assertEquals(device, store.data)
        assertEquals(0, store.resetCount)
        assertTrue(auth.state.value.isGoogle)
        assertEquals(user.uid, auth.firebaseUid)
    }

    @Test
    fun `초기화가 실패해도 계정은 로그아웃되고 기록은 남는다`() = runTest {
        val auth = FakeAuthRepository.google(user.uid)
        val device = playedSave()
        val store = FakeSaveSnapshotStore(clock, device).apply { failReset = true }

        assertEquals(SignOutResult.DONE, newSync(store, auth).signOut())

        assertEquals(device, store.data)
        assertFalse(auth.state.value.startScreenDone)
    }

    // ─── 완료 기준 ───

    @Test
    fun `게스트로 공룡 3마리 모으고 계정 연결 뒤 재설치해서 같은 계정으로 로그인하면 공룡과 재화가 그대로 돌아온다`() = runTest {
        // 1) 게스트로 공룡 3마리 + 골드를 모았다.
        val guestAuth = FakeAuthRepository.guest()
        val phone = FakeSaveSnapshotStore(clock, playedSave())
        val beforeLink = phone.data
        assertEquals(3, beforeLink.dinosaurs.size)

        // 2) 설정 5.2 에서 계정 연결: 처음 쓰는 계정이라 지금 기록이 그대로 올라간다(진행 유지).
        guestAuth.firebaseUid = user.uid
        assertEquals(MergeStep.Done(restoredFromCloud = false), newSync(phone, guestAuth).beginMerge(user))
        assertEquals(beforeLink.dinosaurs, phone.data.dinosaurs)

        // 3) 앱 삭제 후 재설치: 기기는 신규 유저 상태, 계정 정보도 없다(시작 화면).
        clock.advance(3_600_000L)
        val reinstalledAuth = FakeAuthRepository()
        val reinstalled = FakeSaveSnapshotStore(clock)
        assertFalse(SaveMergeRules.hasProgress(reinstalled.data))

        // 4) 시작 화면에서 같은 계정으로 로그인 → 기기가 초기 상태라 클라우드 기록을 내려받는다.
        reinstalledAuth.firebaseUid = user.uid
        assertEquals(MergeStep.Done(restoredFromCloud = true), newSync(reinstalled, reinstalledAuth).beginMerge(user))

        assertEquals(beforeLink.dinosaurs, reinstalled.data.dinosaurs)
        assertEquals(beforeLink.wallet, reinstalled.data.wallet)
        assertEquals(beforeLink.eggs, reinstalled.data.eggs)
        assertEquals(beforeLink.items, reinstalled.data.items)
        assertTrue(reinstalledAuth.state.value.isGoogle)
        assertTrue(reinstalledAuth.state.value.startScreenDone)
    }
}
