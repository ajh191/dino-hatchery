package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 알로사우루스 도트 스프라이트 — 명세 11-3.
 * 알로사우루스: 눈 위 작은 뿔 한 쌍(포인트2, 실루엣을 위해 살짝 크게), 길고 큰 머리, 세 손가락. 줄무늬(포인트1). 듬직한 대장.
 * 색: 메인 #6F8FB5 / 배 #E3ECF6 / 포인트1 #3C5A80 / 포인트2 #E9894A. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object AllosaurusSprite : DinoSprite {
    override val speciesId: String = "allosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF6F8FB5, belly = 0xFFE3ECF6, accent1 = 0xFF3C5A80, accent2 = 0xFFE9894A)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 33, y = 7, size = 28)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 15,
            y = 11,
            rows = """
                .........................O..................
                .........................O..................
                ....................OO...OO.................
                ....................OCO.OCO.................
                ....................OCO.OCCO................
                ...................OCCCOOCCO................
                ...................OOOOOCCCCOO..............
                .....................OMOOOOOOMOO............
                .....................OMOWWWOMMMO............
                ....................OMMOWPWOMMMMOOOO........
                ....................OMMOWPPOMMMMMMMMOOO.....
                ....................OMMMOOOMMMMMMMMMMMMOOO..
                ....................OMMMMMMMMMMMMMMMMMMMMMO.
                ...................OMMMMMMMMMMOMMMMMMMMMMMMO
                ..................OMMMMMMMMMMMMOOOOOMMMMMMMO
                ..................OMMMMMBBBBBBBBMMWMOOOOOOSO
                .................OMMMMMMBBBBBBBBSSSSSSWSSSO.
                ................OMMMMMMBBBBOOOOOOOOOOOOOOO..
                ...............OMMMMMMBBBBO.................
                ..............OMMMMMMMBBBBO.................
                .......OOOOOOOMMMMMMMBBBBO..................
                .....OOMAAMMMAAMMMMMBBBBO...................
                ...OOMMMAAMMMAAMMMMBBBBBO...................
                ..OAAMMMAMMMMAMMMMMBBBBO....................
                .OMAAMMAMMMMAMMMMMBBBBO.....................
                .OMAMMMMMMMMMMMMMMBBBO......................
                OMAMMMMMMMMMMMMMMBBBBO......................
                OMMMMMMMMMMMMMMMMBBBO.......................
                OMMMMMMMMMMMMMMMBBBBO.......................
                OMMMMMMMMMMMMMMBBBBO........................
                OMMMMMMMMMMMMBBBBBSO........................
                OSMMMMMMMMMBBBBBSSO.........................
                .OBBBBBBBBBBBBBSOO..........................
                ..OOBBBBBBBBBBOO............................
                ....OOOOOOOOOO..............................
            """,
        )
        val slide = PixelLayer(
            x = 16,
            y = 31,
            rows = """
                ..........................O..................
                ..........................O..................
                .....................OO...OO.................
                .....................OCO.OCO.................
                .....................OCO.OCCO................
                ....................OCCCOOCCO................
                ....................OOOOOCCCCOO..............
                ......................OMOOOOOOMOO............
                ......................OMOWWWOMMMO............
                ................OOOO.OMMOWPWOMMMMOOOO........
                ..............OOMMMMOMMMOWPPOMMMMMMMMOOO.....
                .......OOOOOOOMMMMMMMMMMMOOOMMMMMMMMMMMMOOO..
                ....OOOMMMMAAMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMO.
                ...OMMAAMMMAAMMMMMMMMMMMMMMMMMMOMMMMMMMMMMMMO
                .OOMMMAAMMMAMMMMMMMMMMMMMMMMMMMMOOOOOMMMMMMMO
                .OAMMMAMMMAMMMMMMMMMMMMMMBBBBBBBBMMWMOOOOOOSO
                OAAMMAMMMMMMMMMMMMBBBBBBBBBBBBBBBSSSSSSWSSSO.
                OAMMMMMMMMMMMMMMMMBBBBBBBBBBOOOOOOOOOOOOOOO..
                OMMMMMMMMMMMMMMMMBBBBOOOOOOO.................
                OMMMMMMMMMMMMMMMMBBBO........................
                OMMMMMMMMMMMMMMBBBBBO........................
                OSMMMMMMMMMMMMBBBBBO.........................
                .OBMMMMMMMMBBBBBBBOO.........................
                ..OBBBBBBBBBBBBBBO...........................
                ...OOOBBBBBBBBOOO............................
                ......OOOOOOOO...............................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 33,
            rows = """
                OO....................
                OMOO..........OOOOO...
                OSMMOOO....OOOMMMMMM..
                .OMMMAAOOOOMMMMMMMMMM.
                .OSMMAMMMAAMMMMMMMMMMM
                ..OSMMMMMAMMMMMMMMMMMM
                ...OSMMMMMMMMMMMMMMMMM
                ....OSSMMMMMMMMMMMMMMM
                .....OOSSMMMMMMMMMMMMM
                .......OOSSSMMMMMMMMM.
                .........OOOSSSSSSSM..
                ............OOOOOOO...
            """,
        )
        val up = PixelLayer(
            x = 3,
            y = 25,
            rows = """
                OO..................
                OMO.................
                OMO.................
                OSMO................
                .OMAOO..............
                .OMAMMO.............
                .OSMMMMO............
                ..OMMMMAOOO.........
                ..OSMMMAMMMOOOOOO...
                ...OMMMMMMMMMMMMMM..
                ...OSMMMMMMMMMMMMMM.
                ....OSMMMMMMMMMMMMMM
                .....OSMMMMMMMMMMMMM
                ......OSMMMMMMMMMMMM
                ......OOSMMMMMMMMMMM
                ........OSMMMMMMMMMM
                .........OSSMMMMMMM.
                ..........OOSSSSMM..
                ............OOOOM...
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 44,
            rows = """
                ..............OOOOO...
                ............OOMMMMMM..
                ........OOOOMMMMMMMMM.
                OOOOOOOOMAAMMMMMMMMMMM
                OSMMMAAMMAMMMMMMMMMMMM
                .OSMMAMMMMMMMMMMMMMMMM
                ..OSSMMMMMMMMMMMMMMMMM
                ...OOSSMMMMMMMMMMMMMMM
                .....OOSSSSMMMMMMMMMM.
                .......OOOOSSSSSSSSM..
                ...........OOOOOOOO...
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 31,
            y = 35,
            rows = """
                .MMM.......
                MMMMO......
                MMMMMO.....
                MMMMMMO....
                .MMMMMMO...
                ..MOMMMMO..
                ....OMMMOOO
                .....OOOO.O
                .........OO
                .........O.
            """,
        )
        val idleB = PixelLayer(
            x = 31,
            y = 35,
            rows = """
                .MMM.......
                MMMMMO.....
                MMMMMMO....
                MMMMMMMO...
                .MMMMMMMO..
                ..MOOMMMOOO
                .....OOOO.O
                .........OO
                .........O.
            """,
        )
        val run = PixelLayer(
            x = 31,
            y = 35,
            rows = """
                .MMMM.......
                MMMMMMO.....
                MMMMMMMOO...
                MMMMMMMMMOOO
                .MMMMMMMMO.O
                ...OOOOOOOOO
                ..........O.
            """,
        )
        val jump = PixelLayer(
            x = 31,
            y = 34,
            rows = """
                .MMMMMMMO.OO
                MMMMMMMMMO.O
                MMMMMMMMMOOO
                MMMMMMMMMOO.
                .MMMOOOOO...
            """,
        )
        val slide = PixelLayer(
            x = 33,
            y = 47,
            rows = """
                .MMMM......
                MMMMMM.....
                MMMMMMMO...
                MMMMMMMMOOO
                .MOMMMMMO.O
                ...OOOOOOOO
                .........O.
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -8),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -8),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.backFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.fwdNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.fwdFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.backNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.tuckFar, dx = -7, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.tuckNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.crouchFar, dx = -8),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.crouchNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
