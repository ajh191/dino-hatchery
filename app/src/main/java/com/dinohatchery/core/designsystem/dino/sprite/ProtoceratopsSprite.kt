package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 프로토케라톱스 도트 스프라이트 — 명세 11-3.
 * 프로토케라톱스: 앵무새 같은 부리 + 뒷머리의 넓은 목덜미 판(포인트1), 뿔은 없음. 양 크기의 통통한 네 발 공룡. 수줍은 꼬마.
 * 코리아케라톱스와 구분: 크고 넓은 목덜미 판 + 통통하고 둥근 몸 + 평범하게 가늘어지는 꼬리(높은 꼬리 돌기 없음).
 * 색: 메인 #E9C79A / 배 #FFF4E6 / 포인트1 #F49AB0 (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(ShortQuadLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object ProtoceratopsSprite : DinoSprite {
    override val speciesId: String = "protoceratops"

    override val palette: DinoPalette = DinoPalette(main = 0xFFE9C79A, belly = 0xFFFFF4E6, accent1 = 0xFFF49AB0, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 29, y = 22, size = 28)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 15,
            y = 26,
            rows = """
                .......................OOOOOO..........
                .....................OOAAAAAAO.........
                ....................OAAAAAAAAAO........
                ...................OAAAAAAAAAAO........
                ..................OAAAAAAAAAAAO........
                .................OAAAAAAAAAAAAO........
                .................OAAAAAAAAAAAAO........
                ................OAAAAAAAAAAAAAO........
                ................OAAAAAAAAAAOOOO........
                ................OAAAAAAAAAOOOOO........
                ...........OO...OAAAAAAAAOMMMMMOO......
                ......OOOOOMMOOOOAAAAAAAOMMOOOMMMO.....
                ....OOMMMMMMMMMMOAAAAAAOMMOWWWOMMMO....
                ..OOMMMMMMMMMMMMOAAAAAOMMMOWPWOMMMMOO..
                .OMMMMMMMMMMMMMMOAAAAAOMMMOWPPOMMMMMMO.
                .OMMMMMMMMMMMMMMMOAAAAOMMMMOOOMMMMMMMO.
                OMMMMMMMMMMMMMMMMMOOOOOMMMMMMMMMMMMMMMO
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMOMMMMMMSO
                OMMMMMMMMMMMMMMMMMMMMMMMMSMMMMMOOOOOOO.
                OMMMMMMMMMMMMMMMMMMMMMMMSOBSSSSSSOSSO..
                OMMMMMMMMMMMMMMMMMMMMMMMO.OOOOOOO.OO...
                OMMMMMMMMMMMMMMMMMMMMMMMO..............
                OSBMMMMMMMMMMMMMMMMMMMMBO..............
                .OBBBMMMMMMMMMMMMMMMMBBO...............
                ..OBBBBMMMMMMMMMMMMBBBBO...............
                ...OOBBBBBBBMMBBBBBBBOO................
                .....OOBBBBBBBBBBBBOO..................
                .......OOOOOBBOOOOO....................
                ............OO.........................
            """,
        )
        val slide = PixelLayer(
            x = 15,
            y = 39,
            rows = """
                .......................OOOOOO...........
                .....................OOAAAAAAO..........
                ....................OAAAAAAAAAO.........
                ...................OAAAAAAAAAAO.........
                ..................OAAAAAAAAAOOO.........
                .................OAAAAAAAAAOOOO.........
                .......OOOOOOOOOOOAAAAAAAAOMMMMOOO......
                ....OOOMMMMMMMMMOAAAAAAAAOMMOOOMMMO.....
                ..OOMMMMMMMMMMMMOAAAAAAAOMMOWWWOMMMO....
                .OMMMMMMMMMMMMMMOAAAAAAOMMMOWPWOMMMMOO..
                OMMMMMMMMMMMMMMMOAAAAAAOMMMOWPPOMMMMMMO.
                OMMMMMMMMMMMMMMMOAAAAAAOMMMMOOOMMMMMMMO.
                OMMMMMMMMMMMMMMMOAAAAAAOMMMMMMMMMMMMMMMO
                OMBMMMMMMMMMMMMMOAAAAAAOBBBMMMMOMMMMMMSO
                OSBBBMMMMMMMMMMMOAAAAAAAOBBMMMMMOOOOOOO.
                .OOBBBBBMMMMMMMMMOAAAAAAOOOSSSSSSSOSSO..
                ...OOBBBBBBBBBBBBBOOOOOO...OOOOOOO.OO...
                .....OOOBBBBBBBBBBOOO...................
                ........OOOOOOOOOO......................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 2,
            y = 40,
            rows = """
                OO...........OOOO...
                OMOOO...OOOOOMMMMM..
                OMMMMOOOMMMMMMMMMMM.
                OSMMMMMMMMMMMMMMMMMM
                .OSMMMMMMMMMMMMMMMMM
                ..OSMMMMMMMMMMMMMMMM
                ...OSSMMMMMMMMMMMMMM
                ....OOSSMMMMMMMMMMMM
                ......OOSSSSMMMMMMM.
                ........OOOOSSSSSM..
                ............OOOOO...
            """,
        )
        val up = PixelLayer(
            x = 3,
            y = 33,
            rows = """
                OOO................
                OSMO...............
                .OMMO..............
                .OMMMOO............
                .OSMMMMOO..........
                ..OMMMMMMOO........
                ..OSMMMMMMMOOOOO...
                ...OMMMMMMMMMMMMM..
                ...OSMMMMMMMMMMMMM.
                ....OSMMMMMMMMMMMMM
                .....OMMMMMMMMMMMMM
                .....OSMMMMMMMMMMMM
                ......OSSMMMMMMMMMM
                .......OOSMMMMMMMMM
                .........OSMMMMMMM.
                ..........OSSSSMM..
                ...........OOOOM...
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 46,
            rows = """
                ..............OOOO...
                ..........OOOOMMMMO..
                OOOOOOOOOOMMMMMMMMMM.
                OMMMMMMMMMMMMMMMMMMMM
                OSMMMMMMMMMMMMMMMMMMM
                .OSSMMMMMMMMMMMMMMMMM
                ..OOSSMMMMMMMMMMMMMMM
                ....OOSSMMMMMMMMMMMMM
                ......OOSSSSMMMMMMSM.
                ........OOOOSSSSSSO..
                ............OOOOOO...
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontStandFar, dx = -4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontStandNear, dx = -7),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontStandFar, dx = -4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontStandNear, dx = -7),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontBackFar, dx = -4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindFwdFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindBackNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontFwdNear, dx = -7),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontFwdFar, dx = -4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindBackFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindFwdNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontBackNear, dx = -7),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontTuckFar, dx = -4, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindTuckFar, dx = 5, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindTuckNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontTuckNear, dx = -7),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontCrouchFar, dx = -4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindCrouchFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindCrouchNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontCrouchNear, dx = -7),
        ),
    )
}
