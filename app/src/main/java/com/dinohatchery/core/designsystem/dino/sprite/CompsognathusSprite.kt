package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 콤프소그나투스 도트 스프라이트 — 명세 11-3.
 * 콤프소그나투스: 닭만 한 아주 작은 몸 + (몸에 비해) 큰 눈 + 긴 꼬리(고리 무늬, 포인트1). 장난꾸러기: 꼬리를 치켜든 깡충 자세.
 * 눈 크기는 모든 공룡 공통(3×3)이라, 머리·몸을 작게 그려 눈이 상대적으로 크게 보이게 했다.
 * 색: 메인 #F2C14E / 배 #FFF8E6 / 포인트1 #B07A2A (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(SlenderBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object CompsognathusSprite : DinoSprite {
    override val speciesId: String = "compsognathus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFF2C14E, belly = 0xFFFFF8E6, accent1 = 0xFFB07A2A, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). 얼굴이 또렷하게 앞다리는 빼고 그린다. */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 32, y = 22, size = 18, hiddenSlots = ProfileCrop.FRONT_LEGS)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 24,
            y = 26,
            rows = """
                .............OOOOO......
                ...........OOWWWOMOO....
                ...........OOWPWOMMO....
                ..........OMOWPPOMMMO...
                ..........OMMOOOMMMMMOO.
                ..........OMMMMMMOMMMMO.
                ..........OMMBBBBBOOOOOO
                .........OMMBBBBBBSWSWO.
                ........OMMBBBBOOOOOOO..
                .......OMMMBBBO.........
                ....OOOMMMBBBBO.........
                ..OOMMMMMMBBBO..........
                .OMMMMMMMMBBBO..........
                .OMMMMMMMMBBO...........
                OMMMMMMMMBBBO...........
                OMMMMMMMMBBBO...........
                OMMMMMMMBBBBO...........
                OMMMMMBBBBBO............
                OBBBBBBBBBSO............
                .OBBBBBBBOO.............
                ..OOOOOOO...............
            """,
        )
        val slide = PixelLayer(
            x = 25,
            y = 40,
            rows = """
                ...............OOOOO......
                .............OOWWWOMOO....
                .............OOWPWOMMO....
                ............OMOWPPOMMMO...
                ........OOOOMMMOOOMMMMMOO.
                ....OOOOMMMMMMMMMMMOMMMMO.
                ..OOMMMMMMMMMMBBBBBBOOOOOO
                .OMMMMMMMMMBBBBBBBBBSWSWO.
                .OMMMMMMMMBBBBBBOOOOOOOO..
                OMMMMMMMMBBBBOOO..........
                OMMMMMMMMBBBO.............
                OMMMMMMMBBBBO.............
                OMMMMMBBBBBO..............
                OBBBBBBBBBBO..............
                .OBBBBBBBOO...............
                ..OOOOOOO.................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 27,
            rows = """
                OO..........................
                OSO.........................
                .OO.........................
                .OAO........................
                ..OMO.......................
                ..OSAOO.....................
                ...OAAMO....................
                ....OSMMO...................
                .....OSMAOO.................
                ......OAAAMO................
                .......OAMMAOOO.............
                ........OSAAAMMOOO..........
                .........OAAMMMMAAOOOOOOOMM.
                ..........OASMMMAAMMMMMMMMMM
                ...........OOSSAAAMMMMMMMMMM
                .............OOAAMMMMMMMMMMM
                ...............OOSSSMMMMMMMM
                .................OOOSSSSSSSM
                ....................OOOOOOO.
            """,
        )
        val up = PixelLayer(
            x = 7,
            y = 20,
            rows = """
                OO....................
                OO....................
                OAO...................
                OAO...................
                .OMO..................
                .OSO..................
                ..OAO.................
                ..OAAO................
                ..OAMO................
                ...OMMO...............
                ...OSMAO..............
                ....OAAAO.............
                ....OAAMMO............
                .....OMMAAO...........
                .....OSAAAAO..........
                ......OAAMMMO.........
                .......OSMMMMOO.......
                ........OMMMAAAOOO....
                ........OSMAAAMMMMOOO.
                .........OAAAMMMMMMMMM
                ..........OASMMMMMMMMM
                ...........OOSMMMMMMMM
                .............OSSMMMMMM
                ..............OOSSSMMM
                ................OOOMM.
            """,
        )
        val slide = PixelLayer(
            x = 2,
            y = 43,
            rows = """
                OO.........................
                OAOO.......................
                .OAMOO.....................
                ..OSAAOO...................
                ...OAAMMOOOO.......OOOOOOO.
                ....OOSAAAMAOOOOOOOMMMMMMMM
                ......OAAMAAMMMAAMMMMMMMMMM
                .......OOSAAMMMAAMMMMMMMMMM
                .........OOOSSSAAMMMMMMMMMM
                ............OOOAASSSSSSSSMM
                ...............OOOOOOOOOOM.
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 33,
            y = 36,
            rows = """
                ......O.
                ...MMO.O
                .MMMMO..
                MMMMO...
                MMMO....
                MMO.....
            """,
        )
        val idleB = PixelLayer(
            x = 33,
            y = 35,
            rows = """
                ......O.
                ...MMO.O
                ..MMMO..
                .MMMMO..
                MMMMO...
                MMMO....
                MMO.....
            """,
        )
        val run = PixelLayer(
            x = 33,
            y = 39,
            rows = """
                MMO.....
                MMMOO...
                MMMMMO..
                ..OOMO.O
                ....OOO.
            """,
        )
        val jump = PixelLayer(
            x = 33,
            y = 34,
            rows = """
                .......O.
                ....MMO.O
                ...MMMO..
                .MMMMO...
                MMMMO....
                MMMO.....
                MMO......
            """,
        )
        val slide = PixelLayer(
            x = 35,
            y = 49,
            rows = """
                MMO.....
                MMMOO...
                MOMMMO..
                ..OOMO.O
                ....OOO.
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.standFar, dx = -2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.standNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.standFar, dx = -2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.standNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.backFar, dx = 1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.fwdNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.fwdFar, dx = 1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.backNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.tuckFar, dx = -1, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.tuckNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SlenderBipedLegs.crouchFar, dx = -2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SlenderBipedLegs.crouchNear, dx = 1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
