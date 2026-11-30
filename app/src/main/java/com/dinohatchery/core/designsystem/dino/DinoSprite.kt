package com.dinohatchery.core.designsystem.dino

/**
 * 부위 레이어 하나의 변형(예: 뒷다리-앞으로 뻗음). 문자 격자를 64×64 칸의 ([x], [y]) 에 놓는다.
 * @param rows 줄마다 같은 길이의 문자열. 여러 줄 문자열("""…""")을 그대로 받아 들여쓰기와 앞뒤 빈 줄을 지운다.
 */
class PixelLayer(val x: Int, val y: Int, rows: String) {
    val rows: List<String> = rows.trimIndent().lines().filter { it.isNotBlank() }
    val width: Int = this.rows.firstOrNull()?.length ?: 0
    val height: Int = this.rows.size

    init {
        require(this.rows.all { it.length == width }) { "레이어의 모든 줄은 길이가 같아야 해요 (x=$x, y=$y)" }
    }
}

/**
 * 레이어 칸. 선언 순서가 그리는 순서다(뒤 → 앞).
 * 결정(D-184): 꼬리는 몸통 **위에** 그린다. 꼬리 뿌리가 몸통 외곽선을 덮어 이음새에 선이 생기지 않는다
 * (꼬리 뿌리의 몸통 안쪽 부분은 외곽선 없이 칠해 둔다). 먼 쪽 다리는 그림자 색으로 칠해 몸 뒤에 둔다.
 * 두 발 공룡의 앞다리(팔·날개)는 [FRONT_LEG_NEAR] 를 쓴다.
 */
enum class DinoLayerSlot {
    FRONT_LEG_FAR,
    HIND_LEG_FAR,
    BODY_HEAD,
    TAIL,
    HIND_LEG_NEAR,
    FRONT_LEG_NEAR,
}

/** 포즈 안에서 레이어 변형 하나를 ([dx], [dy]) 픽셀 옮겨 놓는다. */
data class LayerPlacement(
    val slot: DinoLayerSlot,
    val layer: PixelLayer,
    val dx: Int = 0,
    val dy: Int = 0,
)

/**
 * 프로필 얼굴로 보여 줄 정사각형 영역 (IDLE_A 64×64 프레임 안의 픽셀 좌표, FN-SYS-006).
 * 이 영역은 칸 안에 늘 다 들어오고, 정수 배율 때문에 남는 자리에는 둘레의 도트가 이어서 보인다.
 * 머리 크기가 공룡마다 달라서(18~32픽셀) 얼굴이 둥근 칸을 꽉 채우게 공룡마다 정한다.
 *
 * @param hiddenSlots 얼굴을 그릴 때만 빼는 칸. 들어 올린 팔이 얼굴을 가리거나 손가락만 턱 밑에 점처럼 남는 공룡에 쓴다(결정 D-307).
 *   PNG 시트로 바꾼 공룡은 레이어가 없어서 IDLE_A 그림 그대로 자른다.
 */
data class ProfileCrop(
    val x: Int,
    val y: Int,
    val size: Int = DEFAULT_SIZE,
    val hiddenSlots: Set<DinoLayerSlot> = emptySet(),
) {
    init {
        require(size > 0 && x >= 0 && y >= 0 && x + size <= DinoSpriteSpec.SIZE && y + size <= DinoSpriteSpec.SIZE) {
            "얼굴 영역은 ${DinoSpriteSpec.SIZE}×${DinoSpriteSpec.SIZE} 칸 안에 있어야 해요 (x=$x, y=$y, size=$size)"
        }
    }

    companion object {
        /** 명세 11-2 기본 크기. */
        const val DEFAULT_SIZE = 32

        /** 앞다리(팔) 두 칸. */
        val FRONT_LEGS: Set<DinoLayerSlot> = setOf(DinoLayerSlot.FRONT_LEG_NEAR, DinoLayerSlot.FRONT_LEG_FAR)
    }
}

/**
 * 공룡 1종의 도트 스프라이트 정의 (명세 11-2, 결정 D-183). 공룡마다 sprite/{이름}Sprite.kt 파일 하나.
 * 프레임 전체를 매번 그리지 않고, 부위별 레이어 변형 몇 개 + 포즈별 "어떤 변형을 어디에 놓을지"로 만든다.
 */
interface DinoSprite {
    /** dinosaurs.json 의 id. */
    val speciesId: String
    val palette: DinoPalette

    /** 6포즈 모두. 같은 칸(slot)이 여러 번 나오면 적힌 순서대로 그린다. */
    val poses: Map<DinoPose, List<LayerPlacement>>

    /** IDLE_A 프레임의 얼굴 영역. 기본값이 없어서 새 공룡을 더할 때 빠뜨리면 컴파일되지 않는다. */
    val profileCrop: ProfileCrop
}
