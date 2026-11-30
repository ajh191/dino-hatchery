package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 딜로포사우루스 도트 스프라이트 — 명세 11-3.
 * 딜로포사우루스: 머리 위에 나란히 선 반원형 볏 두 개(포인트2 #E5533D + 배 색 줄무늬), 등 점선(포인트1). 날씬한 두 발.
 * 볏을 뽐내는 자세(머리를 높이 들고 가슴을 폄). 실루엣: 몸을 세우고 머리를 높이, 볏 두 개를 크게(헤레라·알로와 구분). 주의: 목 주름(프릴)·독 뿜기는 영화 설정이라 그리지 않는다.
 * 색: 메인 #F5D547 / 배 #FFF6CF / 포인트1 #E89A2C / 포인트2 #E5533D. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object DilophosaurusSprite : DinoSprite {
    override val speciesId: String = "dilophosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFF5D547, belly = 0xFFFFF6CF, accent1 = 0xFFE89A2C, accent2 = 0xFFE5533D)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 32, y = 4, size = 26)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 18,
            y = 9,
            rows = """
                ........................OOO..........
                .......................OBCCO...OOO...
                ......................OCBCCBO.OBCCO..
                ......................OCBCCBOOCBCCBO.
                ......................OCBCCBOOCBCCBO.
                ....................OOOCBCCBOOCBCCBO.
                ...................OOOOCBCCBCOCBCCBO.
                ..................OOWWWOBCCBOCCBCCBO.
                ..................OOWPWOOOOOOOCBCCBO.
                ..................OOWPPOMMMMMOOOOOOO.
                ..................OMOOOMMMMOMMMMMMMO.
                ..................OMMMMMMMMMOOOOMMMMO
                .................OMMMBBBBBMMMMMWOOOOO
                .................OMMBBBBBBBSSSSSSSWSO
                ................OMMBBBBOOOOOOOOOOOOO.
                ................OMBBBBO..............
                ...............OMMBBBO...............
                ..............OAMMBBBO...............
                ..............OMMBBBO................
                .............OMMMBBBO................
                .............OMMBBBBO................
                ............OMMMBBBO.................
                ...........OMMMBBBBO.................
                ...........OMMMBBBO..................
                .......OOOOMMMBBBBO..................
                .....OOAMAMMMMBBBO...................
                ....OAMMMMMMMMBBBO...................
                ...OMMMMMMMMMBBBO....................
                ..OAMMMMMMMMMBBBO....................
                .OMMMMMMMMMMBBBBO....................
                .OMMMMMMMMMBBBBO.....................
                OMMMMMMMMMBBBBSO.....................
                OMMMMMMMMBBBBSO......................
                OMMMMMMBBBBBBO.......................
                OBBBBBBBBBBBO........................
                .OBBBBBBBBOO.........................
                ..OOOOOOOO...........................
            """,
        )
        val slide = PixelLayer(
            x = 19,
            y = 33,
            rows = """
                ..........................OOOOO.........
                .........................OCCBCCO.OOOOO..
                .........................OCCBCCOOCCBCCO.
                .......................OOOCCBCCOOCCBCCO.
                ......................OOOOCCBCCOOCCBCCO.
                .....................OOWWWOCBCCOOCCBCCO.
                .....................OOWPWOOOOOOOCCBCCO.
                ...................OOMOWPPOMMMMMOOOOOOO.
                ..............OOOOOMMMMOOOMMMOMMMMMMMMO.
                ...........OOOMAMAMMMMMMMMMMMMOOOOMMMMMO
                ........OOOAMAMMMMMMMMBBBBBBBMMMMWOOOOMO
                ....OOOOMAMMMMMMMMMBBBBBBBBBBBSSSSSSWSSO
                ..OOMAMAMMMMMMMMBBBBBBOOOOOOOOOOOOOOOOO.
                .OMAMMMMMMMMMMBBBBBOOO..................
                OAMMMMMMMMMMMMBBBOO.....................
                OMMMMMMMMMMMMMBBO.......................
                OMMMMMMMMMMMMBBBO.......................
                OMMMMMMMMMMMBBBBO.......................
                OMMMMMMMMMBBBBBBO.......................
                OBBBMMBBBBBBBBBO........................
                .OOBBBBBBBBBBOO.........................
                ...OOOOBBOOOO...........................
                .......OO...............................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 38,
            rows = """
                .................OOOMMM.
                ...............OOMMMMMMM
                .............OOMMMMMMMMM
                ...........OOMMMMMMMMMMM
                .........OOMMMMMMMMMMMMM
                .....OOOOMMMMMMMMMMMMMMM
                OOOOOMMMMMMMMMMMMMMMMMMS
                OOSSMMMMMMMMMMMMMMMMSSSO
                ..OOSSSSSMMMMMSSSSSSOOO.
                ....OOOOOSSSSSOOOOOO....
                .........OOOOO..........
            """,
        )
        val up = PixelLayer(
            x = 3,
            y = 30,
            rows = """
                OO....................
                OMO...................
                OSMO..................
                .OMMO.................
                .OSMMOO...............
                ..OMMMMOO.............
                ..OSMMMMMOOOO.........
                ...OSMMMMMMMMOOOOOOMM.
                ....OSMMMMMMMMMMMMMMMM
                .....OSMMMMMMMMMMMMMMM
                ......OSMMMMMMMMMMMMMM
                .......OSSMMMMMMMMMMMM
                ........OOSMMMMMMMMMMM
                ..........OSSSMMMMMMMS
                ...........OOOSSSSSSSO
                ..............OOOOOOO.
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 45,
            rows = """
                ...............OOOOOOO.
                ...........OOOOMMMMMMMM
                OOOOOOOOOOOMMMMMMMMMMMM
                OSSMMMMMMMMMMMMMMMMMMMM
                .OOSMMMMMMMMMMMMMMMMMMM
                ...OSSSMMMMMMMMMMMMMMMM
                ....OOOSSSMMMMMMMMMMMMM
                .......OOOSSSSSSSSSSSSM
                ..........OOOOOOOOOOOO.
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 32,
            y = 35,
            rows = """
                .MMO......
                MMMMO.....
                MMMMMO....
                MMMMMMO...
                .OOMMMMO..
                ...OMMMMO.
                ....OOMMOO
                ......OOOO
                ........O.
            """,
        )
        val idleB = PixelLayer(
            x = 32,
            y = 35,
            rows = """
                .MMO......
                MMMMO.....
                MMMMMOO...
                MMMMMMMO..
                .OOMMMMMO.
                ...OOMMMOO
                .....OOOOO
                ........O.
            """,
        )
        val run = PixelLayer(
            x = 32,
            y = 35,
            rows = """
                .MMO.......
                MMMMOO.....
                MMMMMMOO...
                MMMMMMMMOOO
                .OOOOMMMMOO
                .....OOOOO.
            """,
        )
        val jump = PixelLayer(
            x = 32,
            y = 34,
            rows = """
                .MMMOOO....
                MMMMMMMOOO.
                MMMMMMMMMOO
                MMMMMMMOOO.
                .OOOOOO....
            """,
        )
        val slide = PixelLayer(
            x = 34,
            y = 47,
            rows = """
                .MMO......
                MMMMOO....
                MMMMMMOO..
                MMMMMMMMOO
                .OOOMMMMOO
                ....OOOOO.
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
