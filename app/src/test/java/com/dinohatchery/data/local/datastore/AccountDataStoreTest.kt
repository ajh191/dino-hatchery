package com.dinohatchery.data.local.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.dinohatchery.domain.model.AccountMode
import com.dinohatchery.domain.model.AccountState
import com.dinohatchery.domain.model.CloudUser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** FN-SYS-003 계정 상태 DataStore: accountMode, uid, displayName, lastCloudSavedAt, startScreenDone. */
class AccountDataStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val user = CloudUser(uid = "uid-1", displayName = "공룡 박사")

    private fun TestScope.newStore() = AccountDataStore(
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tmp.root, "account.preferences_pb") },
        ),
    )

    @Test
    fun `처음에는 아무것도 고르지 않은 상태라 시작 화면을 보여야 한다`() = runTest {
        val account = newStore().account.first()

        assertEquals(AccountState(), account)
        assertNull(account.mode)
        assertFalse(account.startScreenDone)
    }

    @Test
    fun `게스트로 시작하면 다음부터 시작 화면을 건너뛴다`() = runTest {
        val store = newStore()

        store.setGuest()

        val account = store.account.first()
        assertEquals(AccountMode.GUEST, account.mode)
        assertTrue(account.startScreenDone)
        assertFalse(account.isGoogle)
    }

    @Test
    fun `Google 계정으로 확정하면 uid·표시 이름·저장 시각이 남는다`() = runTest {
        val store = newStore()
        store.setGuest()

        store.setGoogle(user, cloudSavedAt = 100L)

        assertEquals(
            AccountState(
                mode = AccountMode.GOOGLE,
                uid = user.uid,
                displayName = user.displayName,
                lastCloudSavedAt = 100L,
                startScreenDone = true,
            ),
            store.account.first(),
        )
    }

    @Test
    fun `클라우드 저장 시각은 같은 계정이고 더 새 시각일 때만 적는다`() = runTest {
        val store = newStore()
        store.setGoogle(user, cloudSavedAt = null)

        store.recordCloudSave(user.uid, 200L)
        store.recordCloudSave(user.uid, 150L) // 늦게 도착한 옛 확인
        store.recordCloudSave("someone-else", 999L)
        assertEquals(200L, store.account.first().lastCloudSavedAt)

        store.clear()
        store.recordCloudSave(user.uid, 300L) // 로그아웃 뒤 도착한 확인
        assertNull(store.account.first().lastCloudSavedAt)
    }

    @Test
    fun `로그아웃하면 계정 정보를 모두 지워 시작 화면으로 돌아간다`() = runTest {
        val store = newStore()
        store.setGoogle(user, cloudSavedAt = 100L)
        store.setLastPlayedAt(50L)

        store.clear()

        assertEquals(AccountState(), store.account.first())
    }

    @Test
    fun `닉네임은 Google 로그인일 때만 저장되고 로그아웃하거나 게스트가 되면 지워진다`() = runTest {
        val store = newStore()
        store.setGuest()
        assertFalse(store.setNickname("티라노대장"))
        store.setNicknameAsked()
        assertNull(store.account.first().nickname)
        assertFalse(store.account.first().nicknameAsked)

        store.setGoogle(user, cloudSavedAt = null)
        assertTrue(store.account.first().shouldAskNickname)
        assertTrue(store.setNickname("티라노대장"))
        assertEquals("티라노대장", store.account.first().nickname)
        assertFalse(store.account.first().shouldAskNickname)

        store.clear()
        assertEquals(AccountState(), store.account.first())

        store.setGoogle(user, cloudSavedAt = null, nickname = "공룡왕")
        store.setGuest()
        assertNull(store.account.first().nickname)
    }

    @Test
    fun `나중에 하기로 했으면 다시 묻지 않고, 다른 계정으로 로그인하면 닉네임이 넘어가지 않고 다시 묻는다`() = runTest {
        val store = newStore()
        store.setGoogle(user, cloudSavedAt = null, nickname = "공룡왕")
        store.setGoogle(CloudUser(uid = "uid-2", displayName = null), cloudSavedAt = null)
        assertNull(store.account.first().nickname)
        assertTrue(store.account.first().shouldAskNickname)

        store.setNicknameAsked()
        assertFalse(store.account.first().shouldAskNickname)
    }

    @Test
    fun `마지막으로 논 시각은 계정 종류와 따로 남는다`() = runTest {
        val store = newStore()
        store.setLastPlayedAt(42L)
        store.setGuest()

        assertEquals(42L, store.account.first().lastPlayedAt)
    }
}
