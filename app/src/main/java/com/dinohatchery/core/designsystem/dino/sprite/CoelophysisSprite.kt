package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 코엘로피시스 도트 스프라이트 — 명세 11-3.
 * 코엘로피시스: 아주 가늘고 긴 목과 꼬리, 좁고 긴 머리, 가는 다리. 한쪽 발을 든 경쾌한 자세(IDLE).
 * 색: 메인 #9BD15B / 배 #F2F8D8 / 포인트1 #4E8A2E (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(SlenderBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object CoelophysisSprite : DinoSprite {
    override val speciesId: String = "coelophysis"

    override val palette: DinoPalette = DinoPalette(main = 0xFF9BD15B, belly = 0xFFF2F8D8, accent1 = 0xFF4E8A2E, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 37, y = 8, size = 24)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 20,
            y = 15,
            rows = """
                .....................OOOOOOO...........
                ....................OMOOOMMMO..........
                ...................OMOWWWOMMMO.........
                ...................OMOWPWOMMMMOOO......
                ...................OMOWPPOMOMMMMMOOO...
                ...................OMMOOOMMMOOOOMMMMOO.
                ...................OSMMMMMMMMMWMOOOOMMO
                ....................OMBBBBSSSSSSSSWSSSO
                ....................OMBBOOOOOOOOOOOOOO.
                ....................OMBO...............
                ....................OMBO...............
                ...................OMMBO...............
                ...................OMBMO...............
                ...................OMMSO...............
                ..................OMMMO................
                ..................OMMMO................
                .................OMMMSO................
                ................OMMMMO.................
                ...............OMMMMSO.................
                ..............OMMMMMO..................
                .......OOOO.OOMMMMMSO..................
                ....OOOAAMMOMMMMMMSO...................
                ..OOMMMAMMMAAMMMMSO....................
                .OMAAMMMMMMAMMMSSO.....................
                OMMAMMMMMMMMMMSOO......................
                OMMMMMMMMMMMMMO........................
                OMMMMMMMMMMMMSO........................
                OMMMMMMMMBMSSO.........................
                OBSSMMBBBSSOO..........................
                .OOOBBBBOOO............................
                ....OOOO...............................
            """,
        )
        val slide = PixelLayer(
            x = 21,
            y = 36,
            rows = """
                ......................OOOOOOO...........
                .....................OMOOOMMMO..........
                ....................OMOWWWOMMMO.........
                ....................OMOWPWOMMMMOOO......
                ....................OMOWPPOMOMMMMMOOO...
                ...................OMMMOOOMMMOOOOMMMMOO.
                ................OOOMMMMMMMMMMMMWMOOOOMMO
                ..............OOMMMMBBBBBBBSSSSSSSSWSSSO
                .......OOOO.OOMMMMBBBBOOOOOOOOOOOOOOOOO.
                ....OOOMMAAOMMMMBBBBOO..................
                ..OOMAAMMAMMMMMBBBOO....................
                .OMMMAMMMMMMMBBBBO......................
                OAAMMMMMMMMMMBBOO.......................
                OAMMMMMMMMMMBBO.........................
                OMMMMMMMMMMBBBO.........................
                OMMMMMMMMBBBBO..........................
                OBSSMMBBBBBOO...........................
                .OOOBBBBOOO.............................
                ....OOOO................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 35,
            rows = """
                OO.......................
                .OOO.....................
                ..OSOOO............OOOO..
                ...OSSMOOOOOOOOOOOOMMMMM.
                ....OOSSMMMMMMMMMMMMMMMMM
                ......OOSSMMMMMMMMMMMMMMM
                ........OOSSSSMMMMMMMMMMM
                ..........OOOOSSSSSSSSSM.
                ..............OOOOOOOOO..
            """,
        )
        val up = PixelLayer(
            x = 4,
            y = 24,
            rows = """
                O.....................
                OO....................
                .OO...................
                .OSO..................
                ..OO..................
                ..OSO.................
                ...OMO................
                ...OSMOO..............
                ....OSMMO.............
                .....OMMMOO...........
                .....OSMMMMOO.........
                ......OSMMMMMOOO......
                .......OSMMMMMMMOOOO..
                ........OSSMMMMMMMMMO.
                .........OOSMMMMMMMMMM
                ...........OSSMMMMMMMM
                ............OOSSMMMMMM
                ..............OOSMMMM.
                ................OMMM..
            """,
        )
        val slide = PixelLayer(
            x = 2,
            y = 46,
            rows = """
                OOO...............OOOOO..
                OOSOOOOOOOOOOOOOOOMMMMMM.
                ..OOSSSMMMMMMMMMMMMMMMMMM
                ....OOOSSSMMMMMMMMMMMMMMM
                .......OOOSSSSSMMMMMMMMMM
                ..........OOOOOSSSSSSSSM.
                ...............OOOOOOOO..
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 32,
            y = 40,
            rows = """
                MMO.....
                MMMO....
                OMMMO...
                .OOMMO..
                ...OOO.O
                .......O
                ......O.
            """,
        )
        val idleB = PixelLayer(
            x = 32,
            y = 40,
            rows = """
                MMO.....
                MMMOO...
                OOMMMO..
                ..OOOO.O
                .......O
                ......O.
            """,
        )
        val run = PixelLayer(
            x = 32,
            y = 40,
            rows = """
                MMMO.....
                MMMMOOO.O
                OOOOMMO.O
                ....OOOO.
            """,
        )
        val jump = PixelLayer(
            x = 32,
            y = 37,
            rows = """
                .......OO
                ..MMMMO.O
                MMMMMOO..
                MMMOO....
                MOO......
            """,
        )
        val slide = PixelLayer(
            x = 34,
            y = 49,
            rows = """
                MMO......
                MMMOO....
                OOMMMOO.O
                ..OOOOO.O
                .......O.
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.standFar, dx = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.tuckNear, dy = -1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.standFar, dx = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.tuckNear, dy = -1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.backFar, dx = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.fwdNear, dx = -1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.fwdFar, dx = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.backNear, dx = -1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.tuckFar, dx = -3, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.tuckNear, dx = -1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.crouchFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.crouchNear, dx = -1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
