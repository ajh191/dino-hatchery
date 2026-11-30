package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 이구아노돈 도트 스프라이트 — 명세 11-3.
 * 이구아노돈: 원뿔 모양의 엄지 가시(포인트1). 튼튼한 몸, 부리 같은 입. 네 발로 서되 엄지 가시가 잘 보이게 — 앞발 위로 세운 "엄지 척".
 * 친절한 큰형. 주의: 엄지 가시를 코 위 뿔로 그리지 않는다(옛날의 잘못된 복원) → 엄지 가시는 앞다리 칸에만 있다.
 * 색: 메인 #6DBF73 / 배 #EAF7E3 / 포인트1 #F7D774 (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(PlatedQuadLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object IguanodonSprite : DinoSprite {
    override val speciesId: String = "iguanodon"

    override val palette: DinoPalette = DinoPalette(main = 0xFF6DBF73, belly = 0xFFEAF7E3, accent1 = 0xFFF7D774, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 41, y = 25, size = 20)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 13,
            y = 30,
            rows = """
                ..........OOOO...................OOOOOOO......
                ......OOOOMMMMOOOOO.............OWWWOMMMO.....
                ....OOMMMMMMMMMMMMMOO........OOOOWPWOMMMMO....
                ..OOMMMMMMMMMMMMMMMMMOO..OOOOMMMOWPPOMMMMO....
                ..OMMMMMMMMMMMMMMMMMMMMOOMMMMMMMMOOOMMMMMMOOO.
                .OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMO
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMOMMMMMMMO
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMSOOOOOOSO
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMSSSOOOOOOOO.
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMBBSSOOO.........
                OSMMMMMMMMMMMMMMMMMMMMMMMMMMBBBBOO............
                .OMMMMMMMMMMMMMMMMMMMMMMMMBBBBOO..............
                .OSBMMMMMMMMMMMMMMMMMMMMMBBBOO................
                ..OBBBMMMMMMMMMMMMMMMMMBBBOO..................
                ...OBBBBMMMMMMMMMMMMMBBBBO....................
                ....OOBBBBBBBMMMMBBBBBBOO.....................
                ......OOBBBBBBBBBBBBBOO.......................
                ........OOOOOBBBBOOOO.........................
                .............OOOO.............................
            """,
        )
        val slide = PixelLayer(
            x = 13,
            y = 42,
            rows = """
                ..................................OOOOOOO......
                .......OOOOOOOOOOO.............OOOWWWOMMMO.....
                ....OOOMMMMMMMMMMMOOOOOOOOOOOOOMMOWPWOMMMMO....
                ..OOMMMMMMMMMMMMMMMMMMMMMMMMMMMMMOWPPOMMMMO....
                .OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMOOOMMMMMMOOO.
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMO
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMOMMMMMMMO
                OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMSOOOOOOSO
                OSMBMMMMMMMMMMMMMMMMMMMMMMMMMMBBMMSSSSOOOOOOOO.
                .OSBBBMMMMMMMMMMMMMMMMMMMMBBBBBBSSOOOO.........
                ..OOBBBBBMMMMMMMMMMMBBBBBBBBBBOOOO.............
                ....OOBBBBBBBBBBBBBBBBBBBBOOOO.................
                ......OOOBBBBBBBBBBBOOOOOO.....................
                .........OOOOOOOOOOO...........................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 31,
            rows = """
                OOO.................
                OMMO................
                OMMMOOOO...OOOOOO...
                OSMMMMMMOOOMMMMMMM..
                .OSMMMMMMMMMMMMMMMM.
                ..OMMMMMMMMMMMMMMMMM
                ..OSMMMMMMMMMMMMMMMM
                ...OSSMMMMMMMMMMMMMM
                ....OOSMMMMMMMMMMMMM
                ......OSSMMMMMMMMMMM
                .......OOSSSMMMMMMM.
                .........OOOSSSSMM..
                ............OOOOM...
            """,
        )
        val up = PixelLayer(
            x = 2,
            y = 24,
            rows = """
                OOO................
                OSMO...............
                .OMMO..............
                .OMMMO.............
                .OSMMMO............
                ..OMMMMOO..........
                ..OMMMMMMO.........
                ..OSMMMMMMOOO......
                ...OMMMMMMMMMOOO...
                ...OSMMMMMMMMMMMO..
                ....OMMMMMMMMMMMMM.
                ....OSMMMMMMMMMMMMM
                .....OSMMMMMMMMMMMM
                ......OSMMMMMMMMMMM
                .......OSMMMMMMMMMM
                ........OSMMMMMMMMM
                .........OSMMMMMMM.
                ..........OSSSMMM..
                ...........OOOMM...
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 44,
            rows = """
                ............OOOOO...
                OO......OOOOMMMMMO..
                OMOOOOOOMMMMMMMMMMM.
                OMMMMMMMMMMMMMMMMMMM
                OSMMMMMMMMMMMMMMMMMM
                .OSSMMMMMMMMMMMMMMMM
                ..OOSMMMMMMMMMMMMMMM
                ....OSSMMMMMMMMMMMMM
                .....OOSSSSMMMMMMSM.
                .......OOOOSSSSSSO..
                ...........OOOOOO...
            """,
        )
    }

    /** 엄지 가시(포인트1) — 가까운 앞발 위(FRONT_LEG_NEAR 칸, 다리 다음). 공유 다리 변형마다 앞발 위치에 맞춤. 머리·코에는 없다 */
    private object Thumb {
        val stand = PixelLayer(
            x = 46,
            y = 44,
            rows = """
                .......O
                ......OO
                .....OO.
                .....OO.
                ....OAO.
                ...OAAO.
                ..OAAO..
                ..OAAO..
                .OAAAO..
                OAAAO...
                OAAAO...
                OAAAO...
                .OOO....
            """,
        )
        val fwd = PixelLayer(
            x = 50,
            y = 44,
            rows = """
                .......O
                ......OO
                .....OO.
                .....OO.
                ....OAO.
                ...OAAO.
                ..OAAO..
                ..OAAO..
                .OAAAO..
                OAAAO...
                OAAAO...
                OAAAO...
                .OOO....
            """,
        )
        val back = PixelLayer(
            x = 42,
            y = 44,
            rows = """
                .......O
                ......OO
                .....OO.
                .....OO.
                ....OAO.
                ...OAAO.
                ..OAAO..
                ..OAAO..
                .OAAAO..
                OAAAO...
                OAAAO...
                OAAAO...
                .OOO....
            """,
        )
        val tuck = PixelLayer(
            x = 49,
            y = 40,
            rows = """
                .......O
                ......OO
                .....OO.
                .....OO.
                ....OAO.
                ...OAAO.
                ..OAAO..
                ..OAAO..
                .OAAAO..
                OAAAO...
                OAAAO...
                OAAAO...
                .OOO....
            """,
        )
        val crouch = PixelLayer(
            x = 48,
            y = 44,
            rows = """
                .......O
                ......OO
                .....OO.
                .....OO.
                ....OAO.
                ...OAAO.
                ..OAAO..
                ..OAAO..
                .OAAAO..
                OAAAO...
                OAAAO...
                OAAAO...
                .OOO....
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontStandFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindStandFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontStandNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Thumb.stand),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontStandFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindStandFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontStandNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Thumb.stand),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontBackFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindFwdFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindBackNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontFwdNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Thumb.fwd),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontFwdFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindBackFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindFwdNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontBackNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Thumb.back),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontTuckFar, dx = 1, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindTuckFar, dx = 5, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindTuckNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontTuckNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Thumb.tuck),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontCrouchFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindCrouchFar, dx = 5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindCrouchNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontCrouchNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Thumb.crouch),
        ),
    )
}
