package com.dinohatchery.domain.usecase

import com.dinohatchery.domain.model.SelectCharacterResult
import com.dinohatchery.testutil.FakeGameData
import com.dinohatchery.testutil.FakePlayCharacterRepository
import com.dinohatchery.testutil.newCharacterRoster
import com.dinohatchery.testutil.newObservePlayCharacter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SelectPlayCharacterUseCaseTest {

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르 1마리
    private val playCharacter = FakePlayCharacterRepository()
    private val select = SelectPlayCharacterUseCase(newCharacterRoster(data, playCharacter), playCharacter)
    private val current = newObservePlayCharacter(data, playCharacter)

    @Test
    fun `보유한 공룡을 고르면 저장되고 플레이 캐릭터가 바뀐다`() = runTest {
        data.ownedDinosaurRepository.addOne("triceratops", now = 0L)

        assertEquals(SelectCharacterResult.SELECTED, select("triceratops"))

        assertEquals("triceratops", playCharacter.state.value)
        assertEquals("triceratops", current().first()?.id)
    }

    @Test
    fun `보유하지 않은 공룡은 고를 수 없고 아무것도 바꾸지 않는다`() = runTest {
        assertEquals(SelectCharacterResult.NOT_OWNED, select("tyrannosaurus"))

        assertNull(playCharacter.state.value)
        assertEquals("velociraptor", current().first()?.id)
    }

    @Test
    fun `탐험 중인 공룡은 고를 수 없고 아무것도 바꾸지 않는다`() = runTest {
        data.ownedDinosaurRepository.addOne("triceratops", now = 0L)
        data.sendOnExpedition("triceratops")

        assertEquals(SelectCharacterResult.ON_EXPEDITION, select("triceratops"))

        assertNull(playCharacter.state.value)
    }
}
