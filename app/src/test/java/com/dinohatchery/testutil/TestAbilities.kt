package com.dinohatchery.testutil

import com.dinohatchery.data.asset.AbilityCatalogParser
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.data.repository.AbilityCatalogRepository
import com.dinohatchery.domain.ability.DinoAbilities
import com.dinohatchery.domain.model.DinosaurSpecies
import java.io.File

/** 실제 앱 에셋(app/src/main/assets)을 JVM 테스트에서 읽는다. */
object TestAssets {
    /** Gradle·Android Studio 모두 모듈 폴더(app/)에서 테스트를 돌리지만, 루트에서 돌려도 찾도록 둘 다 본다. */
    fun moduleFile(path: String): File =
        listOf(File(path), File("app", path)).firstOrNull { it.exists() }
            ?: error("파일을 찾을 수 없어요: $path (작업 폴더: ${File(".").absolutePath})")

    /** 실제 assets/abilities.json (명세 12-5). */
    val abilities: Map<String, DinoAbilities> by lazy {
        AbilityCatalogParser.parse(moduleFile("src/main/assets/abilities.json").readText())
    }

    /** 실제 assets/dinosaurs.json (명세 7절). */
    val dinosaurs: List<DinosaurSpecies> by lazy {
        DinosaurCatalogParser.parse(moduleFile("src/main/assets/dinosaurs.json").readText())
    }
}

/** 능력 저장소 가짜. 기본은 실제 abilities.json, 빈 맵을 주면 "능력 정보 없음". */
class FakeAbilityCatalogRepository(
    private val abilities: Map<String, DinoAbilities> = TestAssets.abilities,
) : AbilityCatalogRepository {
    override suspend fun getAll(): Map<String, DinoAbilities> = abilities

    override suspend fun get(speciesId: String): DinoAbilities? = abilities[speciesId]
}

/** 능력 안내를 본 기록 가짜(메모리). */
class FakeAbilityTipRepository(initial: Set<String> = emptySet()) : com.dinohatchery.data.repository.AbilityTipRepository {
    val state = kotlinx.coroutines.flow.MutableStateFlow(initial)
    override val seenSpeciesIds: kotlinx.coroutines.flow.Flow<Set<String>> = state

    override suspend fun markSeen(speciesId: String) {
        state.value = state.value + speciesId
    }
}
