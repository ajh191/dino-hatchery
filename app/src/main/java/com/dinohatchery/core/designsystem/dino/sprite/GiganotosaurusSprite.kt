package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 기가노토사우루스 도트 스프라이트 — 명세 11-3.
 * 기가노토사우루스: 티라노보다 길고 좁은 머리 + 눈 위 작은 혹 + 길쭉한 몸. 줄무늬(포인트1). 남쪽 대륙의 거인.
 * 티라노와 헷갈리지 않게: 몸을 수평으로 길게, 머리는 낮고 길쭉하게 앞으로, 손가락은 3개.
 * 헤레라사우루스(가늘고 꼬리가 곧게 수평)와 헷갈리지 않게: 몸을 크고 두껍게, 긴 꼬리를 뒤위로 치켜든다.
 * 색: 메인 #C58A5E / 배 #F7E3CF / 포인트1 #6E3F22 (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(HeavyBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object GiganotosaurusSprite : DinoSprite {
    override val speciesId: String = "giganotosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFC58A5E, belly = 0xFFF7E3CF, accent1 = 0xFF6E3F22, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 36, y = 17, size = 26)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 12,
            y = 23,
            rows = """
                ............................OOO.................
                ...........................OMMMO................
                ...........................OMMMMOO..............
                .........................OOOOOMMMMOO............
                .........................OOWWWOMMMMMOO..........
                ........................OMOWPWOMMMMMMMOOOO......
                .......................OMMOWPPOMMMMMMMMMMMOOOO..
                ............OOO......OOMMMMOOOMMMMMMMMMMMMMMMMO.
                .......OOOOOAMMOOOOOOMAMMMMMMMMMMOMMMMMMMMMMMMMO
                .....OOAMMMMAAMMMAMMMMAAMMMMMMMMMMOOOOOOMMMMMMMO
                ...OOMMAAMMMAMMMMAAMMMAMMMMMBBBBBBBMMMWMOOOOOOSO
                ..OMMMMAMMMMMAMMMAMMMMMAMMBBBBBBBBBBSSSSSSWSSSO.
                .OAMMMMMAMMMMMMMMMAMMMMMMBBBBBOOOOOOOOOOOOOOOO..
                .OAAMMMMMMMMMMMMMMMMMMMBBBBBBO..................
                OMAMMMMMMMMMMMMMMMMMMMBBBBBBO...................
                OMMAMMMMMMMMMMMMMMMMMMBBBBOO....................
                OMMMMMMMMMMMMMMMMMMMMBBBBO......................
                OMMMMMMMMMMMMMMMMMMMMBBBO.......................
                OMMMMMMMMMMMMMMMMMMMBBBBO.......................
                OSMMMMMMMMMMMMMMMMMBBBBO........................
                .OMMMMMMMMMMMMMMMBBBBBBO........................
                .OBSMMMMMMMMMMMBBBBBBBO.........................
                ..OOBBBMMMBBBBBBBBBSOO..........................
                ....OOBBBBBBBBBBSSOO............................
                ......OOOOBBBOOOOO..............................
                ..........OOO...................................
            """,
        )
        val slide = PixelLayer(
            x = 12,
            y = 36,
            rows = """
                ............................OOO.................
                ...........................OMMMO................
                ...........................OMMMMOO..............
                .........................OOOOOMMMMOO............
                ............OO...........OOWWWOMMMMMOO..........
                .......OOOOOAMOOOOOOOOOOOMOWPWOMMMMMMMOOOO......
                .....OOAMMMMAAMMMAMMMMAMMMOWPPOMMMMMMMMMMMOOOO..
                ...OOMMAAMMMAMMMMAAMMMAAMMMOOOMMMMMMMMMMMMMMMMO.
                ..OMMMMAMMMMMAMMMAMMMMAMMMMMMMMMMOMMMMMMMMMMMMMO
                .OAMMMMMAMMMMMMMMMAMMMMAMMMMMMMMMMOOOOOOMMMMMMMO
                OMAAMMMMMMMMMMMMMMMMMMMMMMMBBBBBBBBMMMWMOOOOOOSO
                OMAMMMMMMMMMMMMMMMMMMMMMBBBBBBBBBBBBSSSSSSWSSSO.
                OMMAMMMMMMMMMMMMMMMMMMBBBBBBBBOOOOOOOOOOOOOOOO..
                OMMMMMMMMMMMMMMMMMMMMMBBBBBOOO..................
                OMMMMMMMMMMMMMMMMMMMMBBBBOO.....................
                OMMMMMMMMMMMMMMMMMMMBBBBO.......................
                OSMMMMMMMMMMMMMMMMMBBBBBO.......................
                .OMMMMMMMMMMMMMMMBBBBBBO........................
                .OBSMMMMMMMMMMMBBBBBBBO.........................
                ..OOBBBBMMBBBBBBBBBBOO..........................
                ....OOBBBBBBBBBBBBOO............................
                ......OOOOOBBOOOOO..............................
                ...........OO...................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 2,
            y = 21,
            rows = """
                OO...............
                OO...............
                OAO..............
                OMO..............
                OMMO.............
                OMMMO............
                OMMMO............
                OSMMMO...........
                .OMMMAO..........
                .OMMMAMOO........
                .OSMMMMMMOO......
                ..OMMMMMMMMOOO...
                ..OMMMMMMMMMMMO..
                ..OSMMMMMMMMMMMM.
                ...OSMMMMMMMMMMMM
                ....OMMMMMMMMMMMM
                ....OSMMMMMMMMMMM
                .....OSMMMMMMMMMM
                ......OSMMMMMMMMM
                .......OSMMMMMMM.
                ........OSSSMMM..
                .........OOOMM...
            """,
        )
        val up = PixelLayer(
            x = 4,
            y = 16,
            rows = """
                OOO............
                OMO............
                OMO............
                OMO............
                OMMO...........
                OMMO...........
                OMMAO..........
                OMMMO..........
                OMMMMO.........
                OMMMMO.........
                OSMMMMO........
                .OMMMMMO.......
                .OMMMMMMO......
                .OMMMMMMMO.....
                .OMMMMMMMMO....
                .OSMMMMMMMMO...
                ..OMMMMMMMMMO..
                ..OMMMMMMMMMMO.
                ..OSMMMMMMMMMMM
                ...OMMMMMMMMMMM
                ...OSMMMMMMMMMM
                ....OMMMMMMMMMM
                ....OSMMMMMMMMM
                .....OSMMMMMMM.
                ......OSSMMMM..
                .......OOMMM...
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 44,
            rows = """
                .........OOOOO...
                .......OOMMMMMM..
                .....OOMMMMMMMMM.
                OOOOOMAMMMMMMMMMM
                OMAMMMAMMMMMMMMMM
                OSAMMMMMMMMMMMMMM
                .OSMMMMMMMMMMMMMM
                ..OSSMMMMMMMMMMMM
                ...OOSSSMMMMMMMM.
                .....OOOSSSSSSM..
                ........OOOOOO...
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 34,
            y = 38,
            rows = """
                .MMO......
                MMMMO.....
                MMMMMO....
                MMMMMMO...
                .OOMMMMOO.
                ...OMMMO.O
                ....OOOOO.
                .......OO.
            """,
        )
        val idleB = PixelLayer(
            x = 34,
            y = 38,
            rows = """
                .MMO......
                MMMMOO....
                MMMMMMO...
                MMMMMMMOO.
                .OOMMMMO.O
                ...OOOOOO.
                .......OO.
            """,
        )
        val run = PixelLayer(
            x = 34,
            y = 38,
            rows = """
                .MMMO......
                MMMMMOO..O.
                MMMMMMMOO.O
                MMMMMMMMOO.
                .OOOOOOOOO.
            """,
        )
        val jump = PixelLayer(
            x = 34,
            y = 36,
            rows = """
                .........O.
                .MMMMMMOO.O
                MMMMMMMMOO.
                MMMMMMMOOO.
                MMMMMOO....
                .OOOO......
            """,
        )
        val slide = PixelLayer(
            x = 34,
            y = 48,
            rows = """
                .MMM......
                MMMMMO....
                MMMMMMO...
                MMMMMMMOO.
                .OOMMMMO.O
                ...OOOOOO.
                .......OO.
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.standFar, dx = -8),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.standNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.standFar, dx = -8),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.standNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.backFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.fwdNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.fwdFar, dx = -4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.backNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.tuckFar, dx = -7, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.tuckNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.crouchFar, dx = -8),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.crouchNear, dx = -4),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
