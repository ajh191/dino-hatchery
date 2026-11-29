package com.dinohatchery.data.asset

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.Period
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** dinosaurs.json 이 형식에 맞지 않을 때. 앱에 포함된 정적 파일이라 개발 중에 바로 드러나도록 실패시킨다. */
class DinosaurCatalogException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * dinosaurs.json 문자열 → [DinosaurSpecies] 목록. Android 의존성이 없어 JVM 단위 테스트로 검증한다.
 *
 * 형식 검사: id 형식(영문 소문자)·중복, facts 개수, 크기 범위, 리소스 이름 규칙(dino_{id}, roar_{id}).
 */
object DinosaurCatalogParser {

    /** 결정: 향후 50종 확장 때 필드를 추가해도 구버전 앱이 깨지지 않도록 모르는 키는 무시한다. */
    private val json = Json { ignoreUnknownKeys = true }

    private val ID_PATTERN = Regex("[a-z]+")
    /** 결정(D-296): 16-4 상식은 하트 1·3·5 에 하나씩 열리므로 모든 공룡이 정확히 3개를 가진다. */
    private val FACT_COUNT = GameConfig.Affection.FACT_UNLOCK_LEVELS.size

    const val IMAGE_RES_PREFIX = "dino_"
    const val SOUND_RES_PREFIX = "roar_"

    fun parse(text: String): List<DinosaurSpecies> {
        val catalog = try {
            json.decodeFromString<CatalogDto>(text)
        } catch (e: IllegalArgumentException) {
            // SerializationException(형식 오류, 모르는 enum 값 등)도 IllegalArgumentException 의 하위 타입이다.
            throw DinosaurCatalogException("dinosaurs.json 을 읽을 수 없어요: ${e.message}", e)
        }
        val species = catalog.dinosaurs.map { it.toDomain() }
        species.forEach(::validate)
        val duplicated = species.groupBy { it.id }.filterValues { it.size > 1 }.keys
        ensure(duplicated.isEmpty()) { "공룡 id 가 중복돼요: $duplicated" }
        return species
    }

    private fun validate(s: DinosaurSpecies) {
        ensure(ID_PATTERN.matches(s.id)) { "id 는 영문 소문자여야 해요: '${s.id}'" }
        ensure(s.nameKo.isNotBlank() && s.nameEn.isNotBlank()) { "${s.id}: 이름이 비어 있어요" }
        ensure(s.facts.size == FACT_COUNT) { "${s.id}: 상식은 ${FACT_COUNT}개여야 해요 (지금 ${s.facts.size}개)" }
        ensure(s.facts.none { it.isBlank() }) { "${s.id}: 빈 상식이 있어요" }
        ensure(s.lengthM > 0) { "${s.id}: 크기는 0보다 커야 해요" }
        s.lengthMaxM?.let { max -> ensure(max > s.lengthM) { "${s.id}: 크기 상한이 하한보다 작아요" } }
        ensure(s.imageRes == IMAGE_RES_PREFIX + s.id) { "${s.id}: imageRes 는 '$IMAGE_RES_PREFIX${s.id}' 여야 해요" }
        ensure(s.soundRes == SOUND_RES_PREFIX + s.id) { "${s.id}: soundRes 는 '$SOUND_RES_PREFIX${s.id}' 여야 해요" }
    }

    private inline fun ensure(condition: Boolean, message: () -> String) {
        if (!condition) throw DinosaurCatalogException(message())
    }

    @Serializable
    private data class CatalogDto(
        val version: Int,
        val dinosaurs: List<DinosaurDto>,
    )

    @Serializable
    private data class DinosaurDto(
        val id: String,
        val nameKo: String,
        val nameEn: String,
        val grade: EggGrade,
        val period: Period,
        val periodDetail: String,
        val diet: Diet,
        val dietNote: String? = null,
        val lengthM: Double,
        val lengthMaxM: Double? = null,
        val lengthAtLeast: Boolean = false,
        val region: String,
        val isKorean: Boolean = false,
        val facts: List<String>,
        val imageRes: String,
        val soundRes: String,
    ) {
        fun toDomain() = DinosaurSpecies(
            id = id,
            nameKo = nameKo,
            nameEn = nameEn,
            grade = grade,
            period = period,
            periodDetail = periodDetail,
            diet = diet,
            dietNote = dietNote,
            lengthM = lengthM,
            lengthMaxM = lengthMaxM,
            lengthAtLeast = lengthAtLeast,
            region = region,
            isKorean = isKorean,
            facts = facts,
            imageRes = imageRes,
            soundRes = soundRes,
        )
    }
}
