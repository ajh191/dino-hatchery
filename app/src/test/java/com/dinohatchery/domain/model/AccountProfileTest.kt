package com.dinohatchery.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** FN-SYS-005 상단 바 계정 프로필: 계정 상태 → 보일 프로필. */
class AccountProfileTest {

    private fun google(name: String?) =
        AccountState(mode = AccountMode.GOOGLE, uid = "uid-1", displayName = name, startScreenDone = true)

    @Test
    fun `게스트로 시작하면 게스트 프로필이다`() {
        assertEquals(AccountProfile.Guest, AccountState(mode = AccountMode.GUEST, startScreenDone = true).toProfile())
    }

    @Test
    fun `Google 로그인이면 저장된 표시 이름을 보여 준다`() {
        assertEquals(AccountProfile.Google("공룡 박사"), google("공룡 박사").toProfile())
        assertEquals(AccountProfile.Google("공룡 박사"), google("  공룡 박사 ").toProfile())
    }

    @Test
    fun `표시 이름이 없거나 빈칸뿐이면 null 로 넘긴다(화면이 공룡 친구로 보여 준다)`() {
        listOf(null, "", "   ").forEach { name ->
            assertEquals(AccountProfile.Google(displayName = null), google(name).toProfile())
        }
    }

    @Test
    fun `아직 시작 화면에서 고르지 않았으면 프로필이 없다`() {
        assertNull(AccountState().toProfile())
    }
}
