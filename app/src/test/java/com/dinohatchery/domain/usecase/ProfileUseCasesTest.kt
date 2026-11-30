package com.dinohatchery.domain.usecase

import app.cash.turbine.test
import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.SelectProfileResult
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.newObserveProfile
import com.dinohatchery.testutil.newSelectProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FN-SYS-006 프로필 공룡 고르기·구독. */
class ProfileUseCasesTest {

    private val data = FakeGameData().seedNewUser()
    private val select = newSelectProfile(data)
    private val observe = newObserveProfile(data)

    @Test
    fun `보유하지 않은 공룡이나 없는 공룡은 고를 수 없고 저장도 되지 않는다`() = runTest {
        assertEquals(SelectProfileResult.NOT_OWNED, select("tyrannosaurus"))
        assertEquals(SelectProfileResult.NOT_OWNED, select("없는 공룡"))
        assertNull(data.profileState.value)
        assertEquals(GameConfig.Profile.DEFAULT_SPECIES_ID, observe().first().current?.id)
    }

    @Test
    fun `공룡을 새로 얻으면 바로 고를 수 있고 고르면 지금 프로필이 바뀐다`() = runTest {
        observe().test {
            assertFalse(awaitItem().choices.first { it.species.id == "triceratops" }.isOwned)

            data.own("triceratops")
            assertTrue(awaitItem().choices.first { it.species.id == "triceratops" }.isOwned)

            assertEquals(SelectProfileResult.SELECTED, select("triceratops"))
            assertEquals("triceratops", awaitItem().current?.id)
        }
        // 앱을 다시 켠 것처럼 새로 구독해도 그대로다.
        assertEquals("triceratops", newObserveProfile(data).invoke().first().current?.id)
    }

    @Test
    fun `저장된 공룡을 보유하지 않게 되면 벨로키랍토르로 보인다`() = runTest {
        data.own("triceratops")
        select("triceratops")

        data.ownedState.value = data.ownedState.value.filterNot { it.speciesId == "triceratops" }

        assertEquals(GameConfig.Profile.DEFAULT_SPECIES_ID, observe().first().current?.id)
    }
}
