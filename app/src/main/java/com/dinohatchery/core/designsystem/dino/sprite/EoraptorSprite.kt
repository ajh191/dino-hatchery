package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 에오랍토르 도트 스프라이트 — 명세 11-3.
 * 에오랍토르: 작고 가는 몸 + 몸보다 긴 꼬리, 짧은 앞다리에 손가락, 작은 머리. 고개를 갸웃(호기심 많은 막내).
 * 색: 메인 #E8C27A / 배 #FFF1D0 / 포인트1 #A0703A (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(SlenderBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object EoraptorSprite : DinoSprite {
    override val speciesId: String = "eoraptor"

    override val palette: DinoPalette = DinoPalette(main = 0xFFE8C27A, belly = 0xFFFFF1D0, accent1 = 0xFFA0703A, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 34, y = 13, size = 22)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 21,
            y = 18,
            rows = """
                ....................OOOOOO.......
                ..................OOOOOMMMOO.....
                .................OMOWWWOMMMO.....
                .................OMOWPWOMMMMO....
                ................OMMOWPPOMMMMO....
                ................OMMMOOOMMMMMMOO..
                ................OMMMMMMMMMMMMMMO.
                ................OSMMMMMMOMMMMMMMO
                .................OMMMMMMMOOOOOOOO
                .................OMMMSSSSOSWSSWO.
                .................OMMSOOOO.OOOOO..
                ...............OOMMMO............
                ..............OMMMBBO............
                .............OMMBBBBO............
                ............OAAMBBBBO............
                ........OOOOMAMBBBBO.............
                .....OOOMAAMAAMBBBO..............
                ...OOAAMMAMMMMBBBBO..............
                ..OMMAMMAAMMMMBBBO...............
                .OMMAAMMMMMMMMBBBO...............
                OMMMMMMMMMMMMBBBO................
                OMMMMMMMMMMMBBBBO................
                OMMMMMMMMMMBBBBBO................
                OSMMMMMMMBBBBBBO.................
                .OBMMMBBBBBBBSO..................
                .OOBBBBBBBBBOO...................
                ...OOOBBBOOO.....................
                ......OOO........................
            """,
        )
        val slide = PixelLayer(
            x = 22,
            y = 37,
            rows = """
                .....................OOOOOOO.......
                ....................OMOOOMMMO......
                ...................OMOWWWOMMMO.....
                ...................OMOWPWOMMMMO....
                ..............OOOOOMMOWPPOMMMMO....
                ........OOOOOOMMMMMMMMOOOMMMMMMOO..
                .....OOOMMMAAMMMMMMMMMMMMMMMMMMMMO.
                ...OOMMAAMMAMMMBBBMMMMMMMMOMMMMMMMO
                ..OAAMMAMMAAMMBBBBBBBBBBBMMOOOOOOOO
                .OMAMMAAMMMMMMBBBBOOOBBBSSSSSWSSWO.
                OMAAMMMMMMMMMBBBBO...OOOOOOOOOOOO..
                OMMMMMMMMMMMBBBBO..................
                OMMMMMMMMMMBBBBBO..................
                OSMMMMMMMBBBBBBO...................
                .OBMMMBBBBBBBBO....................
                .OOBBBBBBBBBOO.....................
                ...OOOBBBOOO.......................
                ......OOO..........................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 2,
            y = 32,
            rows = """
                OO.........................
                OSOO.......................
                .OSMOO...............OOO...
                ..OSMMOOO.........OOOMMMO..
                ...OSSMMMOOOOOOOOOMMMMMMMM.
                ....OOSMMMMMMMMMMMMMMMMMMMM
                ......OSSMMMMMMMMMMMMMMMMMM
                .......OOSSSMMMMMMMMMMMMMMM
                .........OOOSSSSMMMMMMMMMM.
                ............OOOOSSSSSSMMM..
                ................OOOOOOMM...
            """,
        )
        val up = PixelLayer(
            x = 5,
            y = 22,
            rows = """
                OO......................
                OO......................
                OSO.....................
                .OMO....................
                .OSMO...................
                ..OSMO..................
                ...OMMO.................
                ...OSMMO................
                ....OSMMOO..............
                .....OMMMMO.............
                .....OSMMMMOOO..........
                ......OSMMMMMMOOOOOOO...
                .......OSMMMMMMMMMMMMO..
                ........OSMMMMMMMMMMMMO.
                .........OSSMMMMMMMMMMMM
                ..........OOSMMMMMMMMMMM
                ............OSSMMMMMMMMM
                .............OOSSMMMMMM.
                ...............OOMMMMM..
                ..................MMM...
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 43,
            rows = """
                ......................OOO...
                ....................OOMMMO..
                OOOO...........OOOOOMMMMMMM.
                OOSSOOOOOOOOOOOMMMMMMMMMMMMM
                ..OOSSMMMMMMMMMMMMMMMMMMMMMM
                ....OOSSSMMMMMMMMMMMMMMMMMMM
                ......OOOSSSSSMMMMMMMMMMMMM.
                .........OOOOOSSSSSSSSSSMM..
                ..............OOOOOOOOOOM...
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 34,
            y = 38,
            rows = """
                MMMO.....
                MMMMO....
                MMMMMO...
                .OOMMMOO.
                ...OOMMO.
                .....OOOO
                .......O.
            """,
        )
        val idleB = PixelLayer(
            x = 34,
            y = 38,
            rows = """
                MMMO.....
                MMMMOO...
                MMMMMMOO.
                .OOOMMMO.
                ....OOOOO
                .......O.
            """,
        )
        val run = PixelLayer(
            x = 34,
            y = 38,
            rows = """
                MMMMOO....
                MMMMMMOOO.
                MMMMMMMMOO
                .OOOOOOOO.
            """,
        )
        val jump = PixelLayer(
            x = 34,
            y = 35,
            rows = """
                .....OOOO.
                .MMMMMMMOO
                MMMMMMMOO.
                MMMMMOO...
                MMMOO.....
            """,
        )
        val slide = PixelLayer(
            x = 36,
            y = 48,
            rows = """
                MMMO.....
                MMMMOO...
                OMMMMMOO.
                .OOOMMMOO
                ....OOOO.
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.standFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.standNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.standFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.standNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.backFar),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.fwdNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.fwdFar),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.backNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.tuckFar, dx = -3, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.tuckNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.crouchFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.crouchNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
