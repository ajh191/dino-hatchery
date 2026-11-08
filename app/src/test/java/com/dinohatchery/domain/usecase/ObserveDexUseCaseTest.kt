package com.dinohatchery.domain.usecase

import app.cash.turbine.test
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.domain.model.CollectionProgress
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.testutil.FakeCatalogRepository
import com.dinohatchery.testutil.FakeGameData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveDexUseCaseTest {

    private val data = FakeGameData().seedNewUser() // 벨로키랍토르 1마리
    private val catalog = CountingCatalog(FakeCatalogRepository())
    private val observeDex = ObserveDexUseCase(catalog, data.ownedDinosaurRepository)

    @Test
    fun `신규 유저 도감은 벨로키랍토르 1종만 발견 상태다`() = runTest {
        observeDex().test {
            val dex = awaitItem()
            assertEquals(CollectionProgress(discovered = 1, total = 30), dex.progress)
            assertTrue(dex.entry("velociraptor")!!.isDiscovered)
        }
    }

    @Test
    fun `공룡이 새로 등록되면 바로 새 도감을 내보낸다`() = runTest {
        observeDex().test {
            assertEquals(1, awaitItem().progress.discovered)

            data.ownedDinosaurRepository.addOne("triceratops", now = 0L)

            val dex = awaitItem()
            assertEquals(CollectionProgress(discovered = 2, total = 30), dex.progress)
            assertTrue(dex.entry("triceratops")!!.isDiscovered)
        }
    }

    @Test
    fun `중복 획득은 보유 수만 늘고 수집률은 그대로다`() = runTest {
        observeDex().test {
            awaitItem()

            data.ownedDinosaurRepository.addOne("velociraptor", now = 0L)

            val dex = awaitItem()
            assertEquals(2, dex.entry("velociraptor")!!.ownedCount)
            assertEquals(1, dex.progress.discovered)
        }
    }

    @Test
    fun `카탈로그는 처음 한 번만 읽는다`() = runTest {
        observeDex().test {
            awaitItem()
            data.ownedDinosaurRepository.addOne("triceratops", now = 0L)
            awaitItem()
            data.ownedDinosaurRepository.addOne("ankylosaurus", now = 0L)
            awaitItem()
        }
        assertEquals(1, catalog.getAllCalls)
    }

    private class CountingCatalog(private val delegate: DinosaurCatalogRepository) : DinosaurCatalogRepository {
        var getAllCalls = 0
            private set

        override suspend fun getAll(): List<DinosaurSpecies> = delegate.getAll().also { getAllCalls++ }
        override suspend fun get(id: String): DinosaurSpecies? = delegate.get(id)
        override suspend fun getByGrade(grade: EggGrade): List<DinosaurSpecies> = delegate.getByGrade(grade)
    }
}
