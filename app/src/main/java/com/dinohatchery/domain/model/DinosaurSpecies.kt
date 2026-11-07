package com.dinohatchery.domain.model

/**
 * 공룡 종 정적 데이터 (명세 6절 DinosaurSpecies). assets/dinosaurs.json 에서 읽는다(DB 아님).
 *
 * - 결정: 크기는 표의 "약 5~10m", "약 20m 이상" 을 표현하려고 [lengthM](대표값·하한),
 *   [lengthMaxM](범위 상한, 없으면 null), [lengthAtLeast]("이상" 여부) 세 필드로 나눈다.
 * - 결정: "초식(추정)", "육식(주로 물고기)" 같은 식성 보충 설명은 [dietNote] 에 둔다. 필터는 [diet] 만 쓴다.
 * - 결정: 도메인 모델을 Android 와 분리하려고 [imageRes]/[soundRes] 는 리소스 id(Int)가 아니라
 *   리소스 이름(String)으로 들고, UI 계층에서 실제 리소스로 바꾼다.
 */
data class DinosaurSpecies(
    val id: String,
    val nameKo: String,
    val nameEn: String,
    val grade: EggGrade,
    val period: Period,
    /** 화면 표시용 세부 시대. 예: "후기 쥐라기". */
    val periodDetail: String,
    val diet: Diet,
    val dietNote: String? = null,
    val lengthM: Double,
    val lengthMaxM: Double? = null,
    val lengthAtLeast: Boolean = false,
    /** 발굴 지역. 예: "미국, 캐나다". */
    val region: String,
    val isKorean: Boolean,
    /** 아동 눈높이의 재미있는 상식 2~3개. */
    val facts: List<String>,
    /** drawable 리소스 이름. 규칙: dino_{id}. */
    val imageRes: String,
    /** raw 리소스 이름. 규칙: roar_{id}. 파일이 없으면 SoundManager 가 조용히 무시한다. */
    val soundRes: String,
)
