package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 파키케팔로사우루스 도트 스프라이트 — 명세 11-3.
 * 파키케팔로사우루스: 두껍고 둥근 돔 머리(포인트1) + 돔 둘레의 작은 혹·가시(포인트2). 고집쟁이 — 머리를 앞으로 내민 자세.
 * 색: 메인 #9CCB6B / 배 #F1F8E4 / 포인트1 #C9A27E / 포인트2 #FFF4D6. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object PachycephalosaurusSprite : DinoSprite {
    override val speciesId: String = "pachycephalosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF9CCB6B, belly = 0xFFF1F8E4, accent1 = 0xFFC9A27E, accent2 = 0xFFFFF4D6)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 36, y = 22, size = 22)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 16,
            y = 25,
            rows = """
                ............................OOO........
                ..........................OOAAAOOO.....
                .........................OAAAAAAAAO....
                ........................OAAAAAAAAAO....
                .......................OOOAAAAAAAAAO...
                .......................OCOAAAAAAAAAO...
                .......................OOOAAAAAAAOOO...
                ......................OOOAAAAAAAAOCO...
                ...................OOOOCOAAAAAOOOOOO...
                ......OOOOOOOOOOOOOMMMOOOAAAAOWWWOMMOOO
                ....OOMMMMMMMMMMMMMMMMOOOOOOAOWPWOMMOCO
                ..OOMMMMMMMMMMMMMMMMMMOCOMMMOOWPPOMMOOO
                .OMMMMMMMMMMMMMMMMMMMMOOOOOMBBOOOMMMMMO
                OMMMMMMMMMMMMMMMMMMMMMBBOCOBBBBBBOSSOOO
                OMMMMMMMMMMMMMMMBBBBBBBBOOOOOOOOOOOOOO.
                OMMMMMMMMMMMMMMMBBBBBBBOOOO............
                OMMMMMMMMMMMMMMMBBBOOOO................
                OMMMMMMMMMMMMMMBBBO....................
                OMMMMMMMMMMMMMBBBBO....................
                OSMMMMMMMMMMBBBBBBO....................
                .OBMMMMMMMBBBBBBBO.....................
                ..OBBBBBBBBBBBBOO......................
                ...OOOBBBBBBBOO........................
                ......OOOOOOO..........................
            """,
        )
        val slide = PixelLayer(
            x = 17,
            y = 37,
            rows = """
                ...........................OOO........
                .........................OOAAAOOO.....
                ........................OAAAAAAAAO....
                .......................OAAAAAAAAAO....
                ......................OOOAAAAAAAAAO...
                ......................OCOAAAAAAAAAO...
                ......OOOOOOOOOOOOO...OOOAAAAAAAOOO...
                ....OOMMMMMMMMMMMMMOOOOOAAAAAAAAOCO...
                ..OOMMMMMMMMMMMMMMMMMOCOAAAAAOOOOOO...
                .OMMMMMMMMMMMMMMMMMMMOOOAAAAOWWWOMMOOO
                OMMMMMMMMMMMMMMMMMMMMOOOOOOAOWPWOMMOCO
                OMMMMMMMMMMMMMMMMMMMMOCOMMMOOWPPOMMOOO
                OMMMMMMMMMMMMMMMMMMMMOOOOOMBBOOOMMMMMO
                OMMMMMMMMMMMMMMMBBBBBBBOCOBBBBBBOSSOOO
                OMMMMMMMMMMMMMMBBBBOOOOOOOOOOOOOOOOOO.
                OMMMMMMMMMMMMMBBBBO...................
                OSMMMMMMMMMMBBBBBBO...................
                .OBMMMMMMMBBBBBBBO....................
                ..OBBBBBBBBBBBBOO.....................
                ...OOOBBBBBBBOO.......................
                ......OOOOOOO.........................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 34,
            rows = """
                OOO...................
                OSMOO.................
                .OMMMOOOO...OOOOOOOOO.
                .OSMMMMMMOOOMMMMMMMMMM
                ..OSMMMMMMMMMMMMMMMMMM
                ...OSSMMMMMMMMMMMMMMMM
                ....OOSMMMMMMMMMMMMMMM
                ......OSSMMMMMMMMMMMMM
                .......OOSSSMMMMMMMMMM
                .........OOOSSSSSMMMMM
                ............OOOOOMMMM.
            """,
        )
        val up = PixelLayer(
            x = 3,
            y = 26,
            rows = """
                OO..................
                OMO.................
                OSMO................
                .OMMO...............
                .OSMMO..............
                ..OMMMOO............
                ..OSMMMMO...........
                ...OMMMMMOOO........
                ...OSMMMMMMMOOOO....
                ....OSMMMMMMMMMMOOO.
                .....OSMMMMMMMMMMMMM
                ......OMMMMMMMMMMMMM
                ......OSMMMMMMMMMMMM
                .......OSSMMMMMMMMMM
                ........OOSMMMMMMMMM
                ..........OSSMMMMMMM
                ...........OOSMMMMMM
                .............OMMMMM.
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 45,
            rows = """
                ..............OOOOOOO.
                ...........OOOMMMMMMMM
                OOOOOOOOOOOMMMMMMMMMMM
                OSSMMMMMMMMMMMMMMMMMMM
                .OOSMMMMMMMMMMMMMMMMMM
                ...OSSMMMMMMMMMMMMMMMM
                ....OOSSSMMMMMMMMMMMMM
                ......OOOSSSSSSSSSMMMM
                .........OOOOOOOOOMMM.
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 32,
            y = 39,
            rows = """
                MMMM....
                MMMMM...
                MMMMMO..
                .MMMMMO.
                ..OOMMO.
                ....OOOO
                ......O.
            """,
        )
        val idleB = PixelLayer(
            x = 32,
            y = 39,
            rows = """
                MMMM....
                MMMMM...
                MMMMMMO.
                .MOOMMO.
                ....OOOO
                ......O.
            """,
        )
        val run = PixelLayer(
            x = 32,
            y = 39,
            rows = """
                MMMMM....
                MMMMMMMO.
                MMMMMMMO.
                .MOOOOOOO
                .......O.
            """,
        )
        val jump = PixelLayer(
            x = 32,
            y = 36,
            rows = """
                ....MMMM.
                .MMMMMMM.
                MMMMMMMMO
                MMMMMM.O.
                MMMO.....
            """,
        )
        val slide = PixelLayer(
            x = 34,
            y = 49,
            rows = """
                MMMM....
                MMMMM...
                MMMMMMO.
                .OOOMMO.
                ....OOOO
                ......O.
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
