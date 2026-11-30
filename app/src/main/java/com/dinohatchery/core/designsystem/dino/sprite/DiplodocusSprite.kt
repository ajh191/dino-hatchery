package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 디플로도쿠스 도트 스프라이트 — 명세 11-3.
 * 디플로도쿠스: 수평으로 길게 뻗은 목 + 채찍처럼 아주 긴 꼬리(끝이 살짝 말림), 등을 따라 작은 가시 줄(포인트1). 온화함.
 * 마멘키사우루스와 헷갈리지 않게: 목은 거의 수평, 꼬리는 목보다 길게(몸 뒤로 땅 가까이 늘어졌다가 끝이 말려 올라감).
 * 색: 메인 #A9A6D6 / 배 #F3F2FB / 포인트1 #5D5A9E (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(SauropodLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object DiplodocusSprite : DinoSprite {
    override val speciesId: String = "diplodocus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFA9A6D6, belly = 0xFFF3F2FB, accent1 = 0xFF5D5A9E, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 44, y = 22, size = 18)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 16,
            y = 27,
            rows = """
                ..................................OOOOO.....
                .................................OWWWOMO....
                .........................O......OOWPWOMMO...
                .....................O...O.....OMOWPPOMMO...
                .........O.......O...O...OOOOOOMMMOOOMMMMOO.
                .....O...O.......O...OOOOOOOMMMMMMMMMOMMMMMO
                .....O...OOOOO.OOOOOOOOOMMMMMMMMMSMMMMOOOOOO
                .O...OOOOOOOMOOMOOOOMMMMMMMMMSSSSOSSSSSSSSO.
                .O..OOOOMMMMOOOOMMMMMMMMMMSSSOOOO.OOOOOOOO..
                .OOOMMMMMMMMMMMMMMMMMMMSSSOOO...............
                .OOOMMMMMMMMMMMMMMMMMSSOOO..................
                .OMMMMMMMMMMMMMMMMMMSOO.....................
                OMMMMMMMMMMMMMMMMMMMO.......................
                OMMMMMMMMMMMMMMMMMMMO.......................
                OMMMMMMMMMMMMMMMMMMBO.......................
                OSMMMMMMMMMMMMMMMBBO........................
                .OBBMMMMMMMMMMMBBBBO........................
                .OBBBBBMMMMMBBBBBOO.........................
                ..OOBBBBBBBBBBBOO...........................
                ....OOOBBBBBOOO.............................
                .......OOOOO................................
            """,
        )
        val slide = PixelLayer(
            x = 16,
            y = 40,
            rows = """
                .....................O...O........OOOOO.....
                .................O...O...O.......OWWWOMO....
                .............O...O...OOOOOOOOOOOOOWPWOMMO...
                .........O...O.OOOOOOOOOOOOOMMMMMOWPPOMMO...
                .....O...O...OOMOOOOMMMMMMMMMMMMMMOOOMMMMOO.
                .....O.OOOOOOOOOMMMMMMMMMMMMMMMSSMMMMOMMMMMO
                .O...OOMOOOOMMMMMMMMMMMSSSSSSSSOOSMMMMOOOOOO
                .O.OOOOOMMMMMMMMMMMMMSSOOOOOOOO..OSSSSSSSSO.
                .OOMMMMMMMMMMMMMMMMMSOO...........OOOOOOOO..
                OOOOMMMMMMMMMMMMMMMMO.......................
                OMMMMMMMMMMMMMMMMMBBO.......................
                OMMMMMMMMMMMMMMMBBBO........................
                OSBBMMMMMMMMMMBBBBO.........................
                .OBBBBBBBBBBBBBBOO..........................
                ..OOBBBBBBBBBBOO............................
                ....OOOOOOOOOO..............................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 35,
            rows = """
                OOOO..................
                OO.............OOOOO..
                O.............OMMMMMM.
                O............OMMMMMMMM
                OO..........OMMMMMMMMM
                OO.........OMMMMMMMMMM
                OO........OMMMMMMMMMMM
                OO.......OMMMMMMMMMMMM
                OMO.....OMMMMMMMMMSMM.
                OMMO..OOMMMMMMMMMSOM..
                OSMMOOMMMMMMMMMMSO....
                .OMMMMMMMMMMMMSSO.....
                .OSMMMMMMMMSSSOO......
                ..OSSSSSSSSOOO........
                ...OOOOOOOO...........
            """,
        )
        val up = PixelLayer(
            x = 2,
            y = 27,
            rows = """
                .OOOO................
                .O...................
                .O...................
                .O...................
                .OO..................
                OMO..................
                OMO..................
                OSO..................
                .OMO.................
                .OMO..........OOOOO..
                .OMMO.......OOMMMMMM.
                .OMMMO....OOMMMMMMMMM
                .OSMMMOOOOMMMMMMMMMMM
                ..OMMMMMMMMMMMMMMMMMM
                ..OSMMMMMMMMMMMMMMMMM
                ...OSMMMMMMMMMMMMMMMM
                ....OSSMMMMMMMMMSSMM.
                .....OOSSSSSSSSSOOM..
                .......OOOOOOOOO.....
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 43,
            rows = """
                OOOO..................
                OO....................
                O.....................
                O.....................
                OO.............OOOOO..
                OO...........OOMMMMMM.
                OMO........OOMMMMMMMMM
                OMMO.....OOMMMMMMMMMMM
                OSMMOOOOOMMMMMMMMMMMMM
                .OMMMMMMMMMMMMMMMMMMMM
                .OSMMMMMMMMMMMMMMMMMSM
                ..OSSMMMMMMMMMMMMSSSO.
                ...OOSSSSSSSSSSSSOOO..
                .....OOOOOOOOOOOO.....
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontStandFar, dx = -7),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindStandFar, dx = 3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindStandNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontStandNear, dx = -9),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontStandFar, dx = -7),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindStandFar, dx = 3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindStandNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontStandNear, dx = -9),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontBackFar, dx = -7),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindFwdFar, dx = 3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindBackNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontFwdNear, dx = -9),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontFwdFar, dx = -7),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindBackFar, dx = 3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindFwdNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontBackNear, dx = -9),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontTuckFar, dx = -7, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindTuckFar, dx = 3, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindTuckNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontTuckNear, dx = -9),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontCrouchFar, dx = -7),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindCrouchFar, dx = 3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindCrouchNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontCrouchNear, dx = -9),
        ),
    )
}
