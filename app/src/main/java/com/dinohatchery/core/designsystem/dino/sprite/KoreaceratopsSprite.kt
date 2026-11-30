package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 코리아케라톱스 도트 스프라이트 — 명세 11-3.
 * 코리아케라톱스 (우리나라 공룡): 꼬리 위로 높게 솟은 돌기(꼬리가 높고 납작함, 줄무늬 포인트1) + 작은 목덜미 판, 뿔 없음.
 * 작은 몸, 두 발/네 발 중간 자세(엉덩이가 높고 앞발은 짧게 땅을 짚음). 물놀이를 좋아함(꼬리로 헤엄쳤을 수도 있다는 추정) → 꼬리에 물방울 장식(포인트2, 물빛은 명세에 없는 색이라 따로 정함).
 * 프로토케라톱스와 구분: 실루엣의 중심이 높고 납작한 꼬리 지느러미, 목덜미 판은 작게.
 * 색: 메인 #F6DE7A / 배 #FFF8DC / 포인트1 #E8893A / 포인트2 #7FC8EA. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(ShortQuadLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object KoreaceratopsSprite : DinoSprite {
    override val speciesId: String = "koreaceratops"

    override val palette: DinoPalette = DinoPalette(main = 0xFFF6DE7A, belly = 0xFFFFF8DC, accent1 = 0xFFE8893A, accent2 = 0xFF7FC8EA)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 39, y = 35, size = 18)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 19,
            y = 38,
            rows = """
                ....OOOOOOOO............OO.........
                ..OOMMMMMMMMOOO.......OOMMOO.......
                .OMMMMMMMMMMMMMO......OMMMMO.......
                OMMMMMMMMMMMMMMMO....OMMMOOOOOO....
                OMMMMMMMMMMMMMMMMOOOOMMMOWWWOMMO...
                OMMMMMMMMMMMMMMMMMMMMMMMOWPWOMMMO..
                OMMMMMMMMMMMMMMMMMMMMMMMOWPPOMMMMO.
                OMMMMMMMMMMMMMMMMMMMMMMMMOOOMMMMMMO
                OBMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMO
                OBBMMMMMMMMMMMMMMMMMMMMMMMMMOMMMMSO
                .OBBMMMMMMMMMMMMMBBBBBBBMMSSSOOOOO.
                ..OBBBBMMMMMMMMBBBBBBBBBSSOOOOOOO..
                ...OBBBBBBBBBBBBBOOOOOOOOO.........
                ....OOOBBBBBBBBOO..................
                .......OOOOOOOO....................
            """,
        )
        val slide = PixelLayer(
            x = 19,
            y = 44,
            rows = """
                .........................OO.........
                .......................OOMMOO.......
                ...OOOOOOOOOOO.........OMMMMO.......
                .OOMMMMMMMMMMMOO......OMMMOOOOOO....
                OMMMMMMMMMMMMMMMOOOOOOMMMOWWWOMMO...
                OMMMMMMMMMMMMMMMMMMMMMMMMOWPWOMMMO..
                OMMMMMMMMMMMMMMMMMMMMMMMMOWPPOMMMMO.
                OBMMMMMMMMMMMMMMMMMMMMMMMMOOOMMMMMMO
                OBBMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMO
                .OBBBMMMMMMMMMMMMMMMMMMMMMMMMOMMMMSO
                ..OBBBBBBBBBBBBBBBBBBBBBMMMSSSOOOOO.
                ...OOBBBBBBBBBBBBBBBBBBBSSSOOOOOOO..
                .....OOOOOOOOOOOOOOOOOOOOOO.........
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 2,
            y = 29,
            rows = """
                ............OO.....
                ........OOOOMMO....
                .......OMMAAMMO....
                ......OAMMAAMMAO...
                .....OAAMMAAMMAO...
                ....OMAAMMAAMMAAO..
                ..OOMMAAMMAAMMAAMO.
                .OAAMMAAMMAACMAAMO.
                OSAAMCAAMMACCCAAMMO
                OOAACCCAMMAACMAAMMO
                ..OOSCAAMMAAMMAAMMO
                ....OSAAMMAAMMAAMMM
                .....OOASSAAMMAAMMM
                .......OOOAASMAAMMM
                ..........OOOSAASMM
                .............OOOOSM
                .................OM
            """,
        )
        val up = PixelLayer(
            x = 4,
            y = 27,
            rows = """
                .....OOO.........
                ..OOOAMMOOO......
                .OMMAAMMAAMO.....
                OSMMAAMMAAMMO....
                OOSMAAMMAAMMAO...
                ..OSAAMMAAMMAO...
                ...OAAMMAAMMAAO..
                ....OAMMAAMMAAO..
                .....OMMAAMMAAMO.
                .....OSMAACMAAMMO
                ......OSACCCAAMMO
                .......OAACMAAMMO
                ........OASMAAMMO
                .........OOSAAMMM
                ...........OOAMMM
                .............OSSM
                ..............OOM
            """,
        )
        val slide = PixelLayer(
            x = 2,
            y = 42,
            rows = """
                ............OOO....
                ........OOOOMMAO...
                ......OOMMAAMMAAO..
                ....OOAAMMAAMMAAMO.
                ..OOMMAAMMAACMAAMMO
                .OAAMCAAMMACCCAAMMO
                OSAACCCAMMAACMAAMMM
                OOAASCAAMMAAMMAAMMM
                ..OOOSAAMMAAMMAAMMM
                .....OOOSSAASSAAMMM
                ........OOOOOOOASSS
                ...............OOOO
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontStandFar),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontStandNear, dx = -3),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontStandFar),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontStandNear, dx = -3),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontBackFar),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindFwdFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindBackNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontFwdNear, dx = -3),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontFwdFar),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindBackFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindFwdNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontBackNear, dx = -3),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontTuckFar, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindTuckFar, dx = 6, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindTuckNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontTuckNear, dx = -3),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontCrouchFar),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindCrouchFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindCrouchNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontCrouchNear, dx = -3),
        ),
    )
}
