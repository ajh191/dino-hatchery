package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 플라테오사우루스 도트 스프라이트 — 명세 11-3.
 * 플라테오사우루스: 긴 목 + 작은 머리 + 통통한 몸통, 두 발로 선다(네 발로 그리지 않음 — 앞발은 늘 땅에서 떨어져 몸 앞에).
 * 앞발 엄지에 큰 발톱(배 색), 잎사귀(포인트1 = 등 얼룩 색과 같은 올리브색)를 들고 있다.
 * 색: 메인 #A3B04A / 배 #F5F0D2 / 포인트1 #6E7A2C (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object PlateosaurusSprite : DinoSprite {
    override val speciesId: String = "plateosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFA3B04A, belly = 0xFFF5F0D2, accent1 = 0xFF6E7A2C, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 35, y = 6, size = 20)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 16,
            y = 10,
            rows = """
                .........................OOOOO......
                .......................OOOOOMMOO....
                .......................OOWWWOMMO....
                ......................OMOWPWOMMMOO..
                ......................OMOWPPOMMMMMOO
                .....................OMMMOOOMMMMMMMO
                ....................OMMMMMMMMOMMMMMO
                ...................OMMBMMMSSSSOOOOOO
                ..................OMBBBBBSOOOOOSSSOO
                .................OMAABBBBO.....OOO..
                ................OMMAABBBO...........
                ...............OMMBBBBBBO...........
                ...............OMMBBBBBO............
                ..............OAABBBBBO.............
                .............OMAABBBBBO.............
                .............OMMMBBBBO..............
                ............OMMMBBBBBO..............
                ............OMMMBBBBO...............
                ..........OOMMMMBBBBO...............
                .......OOOMMMMMMMBBBO...............
                ......OMMMAAMMMMMBBO................
                ....OOMMMMAAMMMMMBBO................
                ...OMMMMMMMMMMMMMBBO................
                ...OMAAMMMMMMMMMBBBMO...............
                ..OMMAAMMMMMMMMMBBMMO...............
                .OMMMMMMMMMMMMMMBMMMO...............
                .OMMMMMMMMMMMMMBBMMSO...............
                .OMMMMMMMMMMMMBBMMMO................
                OMMMMMMMMMMMMMBBMMMO................
                OMMMMMMMMMMMMBBMMMSO................
                OMMMMMMMMMMBBBBMMSO.................
                OSMMMMMMMMBBBBMMMO..................
                .OMMMMMBBBBBBMMSSO..................
                .OBBBBBBBBBBBMSOO...................
                ..OBBBBBBBBBSSO.....................
                ...OOBBBBBBOOO......................
                .....OOOOOO.........................
            """,
        )
        val slide = PixelLayer(
            x = 16,
            y = 33,
            rows = """
                .............................OOOOO......
                ...........................OOWWWOMOO....
                ...........................OOWPWOMMO....
                ..........................OMOWPPOMMMOO..
                ........................OOMMMOOOMMMMMMOO
                ......................OOMMMMMMMMMMMMMMMO
                ....................OOMMMMMMBMMMMOMMMMMO
                ...................OMMMMMBBBBBBSSSOOOOOO
                .................OOMMMMBBBBBBBOOOOOSSSOO
                ........OOOOOOOOOMMAABBBBBBBOO.....OOO..
                .....OOOMMMMMMMMMMMAABBBBBBO............
                ...OOMMMMAAMMMAAMMMBBBBBBBO.............
                ..OMMMMMMAAMMMAAMMMBBBBBBO..............
                .OMMAAMMMMMMMMMMMMBBBBBBO...............
                OMMMAAMMMMMMMMMMMBBBBBBO................
                OMMMMMMMMMMMMMMMBBBBBBO.................
                OMMMMMMMMMMMMMBBBBBBBBO.................
                OMMMMMMMMMMBBBBBBBBBSO..................
                OBBBBBBBBBBBBBBBBBSSO...................
                .OBBBBBBBBBBBBBBBSOO....................
                ..OOOBBBBBBBBBBOOO......................
                .....OOOOOOOOOO.........................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 38,
            rows = """
                ................OMMMMM.
                ..............OOMMMMMMM
                ............OOMMMMMMMMM
                OOO.......OOMMMMMMMMMMM
                OSMOOOOOOOMMMMMMMMMMMMM
                .OSSMMMMMMMMMMMMMMMMMMM
                ..OOSMMMMMMMMMMMMMMMMMS
                ....OSSSMMMMMMMMMMMSSSO
                .....OOOSSSSSSSSSSSOOO.
                ........OOOOOOOOOOO....
            """,
        )
        val up = PixelLayer(
            x = 3,
            y = 31,
            rows = """
                OO...................
                OMO..................
                OSMO.................
                .OMMO................
                .OSMMOO..............
                ..OMMMMOO............
                ..OSMMMMMOOOOOOMMMMM.
                ...OSMMMMMMMMMMMMMMMM
                ....OSMMMMMMMMMMMMMMM
                .....OSMMMMMMMMMMMMMM
                ......OSMMMMMMMMMMMMM
                .......OSSMMMMMMMMMMM
                ........OOSSMMMMMMMMM
                ..........OOSSSSSSSSM
                ............OOOOOOOO.
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 46,
            rows = """
                ..............OOOOMMM.
                ............OOMMMMMMMM
                ..........OOMMMMMMMMMM
                OOOOOOOOOOMMMMMMMMMMMM
                OOSMMMMMMMMMMMMMMMMMMM
                ..OSSMMMMMMMMMMMMMMMMM
                ...OOSSSMMMMMMMMMMMMMS
                .....OOOSSSSMMMMMMSSSO
                ........OOOOSSSSSSOOO.
                ............OOOOOO....
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 31,
            y = 29,
            rows = """
                .............OOO
                ............OMAO
                .MMO.......OMMAO
                MMMMOO.....OMAMO
                MMMMMOO....OMAMO
                MMMMMOBO...OAMO.
                .MMMMOBBO..OOO..
                ..MMMOBBO..O....
                ....OBBOMOOO....
                .....OOMMMO.....
                .......OOOO.....
            """,
        )
        val idleB = PixelLayer(
            x = 31,
            y = 28,
            rows = """
                .............OOO
                ............OMAO
                ...........OMMAO
                .MMO.......OMAMO
                MMMMOOO....OMAMO
                MMMMMOO....OAMO.
                MMMMMOBO...OOO..
                .MMMMOBBO..O....
                ..MMMOBOMOOO....
                ....OOOMMMO.....
                .......OOOO.....
            """,
        )
        val run = PixelLayer(
            x = 31,
            y = 27,
            rows = """
                ..............OOO
                .............OMAO
                ............OMMAO
                ............OMAMO
                .MMMO.OO....OMAMO
                MMMMMOBO....OAMO.
                MMMMMMOBO...OOO..
                MMMMMMOBBO..O....
                .MMMMMOOOMOOO....
                ...MOOOMMMMO.....
                .......OOOOO.....
            """,
        )
        val jump = PixelLayer(
            x = 31,
            y = 25,
            rows = """
                ..............OOO
                .............OMAO
                ............OMMAO
                ............OMAMO
                ......OO....OMAMO
                .MMMMOBO....OAMO.
                MMMMMMOBO...OOO..
                MMMMMMOBBO..O....
                MMMMMMOOOMOOO....
                .MMMMOMMMMMO.....
                ......OOOOOO.....
            """,
        )
        val slide = PixelLayer(
            x = 33,
            y = 40,
            rows = """
                .............MMM
                ............MMAO
                ...........MMMAO
                .....BB....OMAMO
                .MMMMOB....OMAMO
                MMMMMOBO...OAMO.
                MMMMMOBBO..OOO..
                MMMMMOOOMOOO....
                .MMMMMMMMMO.....
                .....OOOOOO.....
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
