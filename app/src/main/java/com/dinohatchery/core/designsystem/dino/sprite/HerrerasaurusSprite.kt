package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 헤레라사우루스 도트 스프라이트 — 명세 11-3.
 * 헤레라사우루스: 긴 주둥이 + 크고 발톱 달린 세 손가락 손. 꼬리를 곧게 뻗고 가슴을 편 용감한 탐험가.
 * 실루엣: 몸을 수평으로 두고 긴 주둥이를 앞으로 쭉 내밀어(머리가 낮고 앞으로) 딜로포사우루스(머리를 높이 듦)·알로사우루스와 갈랐다.
 * 색: 메인 #C0653A / 배 #F6D9C0 / 포인트1 #5A2E1A (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object HerrerasaurusSprite : DinoSprite {
    override val speciesId: String = "herrerasaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFC0653A, belly = 0xFFF6D9C0, accent1 = 0xFF5A2E1A, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). 얼굴이 또렷하게 앞다리는 빼고 그린다. */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 37, y = 17, size = 26, hiddenSlots = ProfileCrop.FRONT_LEGS)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 17,
            y = 24,
            rows = """
                ........................OOOOO..............
                ......................OOOOOMMOO............
                .....................OMOWWWOMMMO...........
                .....................OMOWPWOMMMMO..........
                ....................OMMOWPPOMMMMMOOOOO.....
                ....................OMMMOOOMMMMMMMMMMMOOOO.
                ..................OOMMMMMMMMMMOMMMMMMMMMMMO
                ..............OOOOMMMMMMMMMMMMMOOOOOOOOOOMO
                .........OOOOOMAAMMMMMMBBBBBBBMMMMWMMMWMMMO
                ......OOOMMAAMMAMMMMMMBBBBBBBBSSSSSSSSSSSSO
                ....OOMAAMMAMMMMMMMMBBBBBBOOOOOOOOOOOOOOOO.
                ..OOMMMAMMMMMMMMMMMBBBBBBO.................
                .OMAAMMMMMMMMMMMMMMBBBBOO..................
                .OMAMMMMMMMMMMMMMMMBBBO....................
                OMMMMMMMMMAAMMMMMMBBBO.....................
                OMMMMAAMMMMMMMMMMBBBBO.....................
                OMMMMMMMMMMMMMMMBBBBBO.....................
                OSMMMMMMMMMMMMBBBBBBO......................
                .OMMMMMAAMMMBBBBBBBO.......................
                .OBBMMMMMBBBBBBBBOO........................
                ..OOBBBBBBBBBBBOO..........................
                ....OOOBBBBBOOO............................
                .......OOOOO...............................
            """,
        )
        val slide = PixelLayer(
            x = 17,
            y = 36,
            rows = """
                .........................OOOOO..............
                .......................OOOOOMMOO............
                ......................OMOWWWOMMMO...........
                ......................OMOWPWOMMMMO..........
                ....................OOMMOWPPOMMMMMOOOOO.....
                ..............OOOOOOMMMMMOOOMMMMMMMMMMMOOOO.
                .........OOOOOAAMMMMMMMMMMMMMMMOMMMMMMMMMMMO
                .....OOOOMAAMMAMMMMMMMMMMMMMMMMMOOOOMMMMMMMO
                ....OMAAMMAMMMMMMMMMMMMBBBBBBBBMMMMWOOOOMMMO
                ..OOMMAMMMMMMMMMMMMMBBBBBBBBBBBSSSSSSSWSSSSO
                .OAAMMMMMMMMMMMMMMMBBBBBBBOOOOOOOOOOOOOOOOO.
                .OAMMMMMMMMMMMMMMMMBBBBOOO..................
                OMMMMMMMMAAMMMMMMMBBBBO.....................
                OMMMAAMMMMMMMMMMMBBBBO......................
                OMMMMMMMMMMMMAAMBBBBBO......................
                OSMMMMMMMMMMMMBBBBBBO.......................
                .OMMMMMMMMMMMBBBBBBO........................
                .OBBMMMMMBBBBBBBBOO.........................
                ..OOBBBBBBBBBBBBO...........................
                ....OOOBBBBBOOOO............................
                .......OOOOO................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 35,
            rows = """
                .........OOOOOOOOOOOOO.
                OOOOOOOOOMMMMMMMMMMMMMM
                OSSMMMMMMMMMMMMMMMMMMMM
                OOOSSSMMMMMMMMMMMMMMMMM
                ...OOOSSSMMMMMMMMMMMMMM
                ......OOOSSSMMMMMMMMMMM
                .........OOOSSSMMMMMMMM
                ............OOOSSSSSMMM
                ...............OOOOOMM.
            """,
        )
        val up = PixelLayer(
            x = 2,
            y = 28,
            rows = """
                OOOO..................
                OSMMOO................
                .OSMMMOOO.............
                ..OSSMMMMOOO..........
                ...OOSMMMMMMOOO.......
                .....OSMMMMMMMMOOO....
                ......OSMMMMMMMMMMOOO.
                .......OSMMMMMMMMMMMMM
                ........OSMMMMMMMMMMMM
                .........OSMMMMMMMMMMM
                ..........OSMMMMMMMMMM
                ...........OSSMMMMMMMM
                ............OOSMMMMMMM
                ..............OSSMMMMM
                ...............OOMMMM.
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 45,
            rows = """
                ..........OOOOOOOOOOO.
                OOOOOOOOOOMMMMMMMMMMMM
                OSSMMMMMMMMMMMMMMMMMMM
                OOOSSSMMMMMMMMMMMMMMMM
                ...OOOSSSMMMMMMMMMMMMM
                ......OOOSSMMMMMMMMMMM
                .........OOSSSMMMMMMMM
                ...........OOOSSSSSSMM
                ..............OOOOOOM.
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 34,
            y = 37,
            rows = """
                MMMMO..........
                MMMMMOO........
                MMMMMMMO.......
                MMMMMMMMOO.O...
                MMMMMMMMMMOOOO.
                ..OOOMMMMMMOO..
                .....OOMMMMO.O.
                .......OOOOO..O
                ............O..
                ............O..
                .............O.
            """,
        )
        val idleB = PixelLayer(
            x = 34,
            y = 37,
            rows = """
                MMMMO..........
                MMMMMOOO.......
                MMMMMMMMOO.O...
                MMMMMMMMMMOOOO.
                MMMMMMMMMMMOO..
                ..OOOOOMMMMO.O.
                .......OOOOO..O
                ............O..
                ............O..
                .............O.
            """,
        )
        val run = PixelLayer(
            x = 34,
            y = 37,
            rows = """
                MMMMMMO.......O.
                MMMMMMMOOOO.OO..
                MMMMMMMMMMMOO...
                MMMMMMMMMMMMOOOO
                MMOMMMMMMMMMO...
                ...OOOOOOOOOO...
                ............O...
                .............OO.
            """,
        )
        val jump = PixelLayer(
            x = 34,
            y = 32,
            rows = """
                .............O.
                ............O..
                ............O..
                ...MMMMMMO.O..O
                MMMMMMMMMMOO.O.
                MMMMMMMMMMMOO..
                MMMMMMMMMMMO.O.
                MMMMMMMOOOOOO..
                MMMOOOO........
            """,
        )
        val slide = PixelLayer(
            x = 34,
            y = 47,
            rows = """
                MMMMM.........
                MMMMMMO.....O.
                MMMMMMMOO.OO..
                MMMMMMMMMOO...
                MMMMMMMMMMOOOO
                ..OOOOMMMMO...
                ......OOOOO...
                ..........O...
                ...........OO.
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.backFar, dx = -3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.fwdNear, dx = -3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.fwdFar, dx = -3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.backNear, dx = -3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.tuckFar, dx = -6, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.tuckNear, dx = -3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.crouchFar, dx = -7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.crouchNear, dx = -3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
