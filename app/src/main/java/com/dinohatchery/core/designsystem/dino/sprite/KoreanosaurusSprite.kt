package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 코리아노사우루스 도트 스프라이트 — 명세 11-3.
 * 코리아노사우루스 (우리나라 공룡): 작은 몸에 비해 튼튼한 앞다리와 넓은 어깨. 등의 흰 점(포인트1).
 * 부지런한 땅 파기 대장: 몸을 앞으로 숙이고 굵은 앞발을 앞아래로 내민 자세(굴을 팠을 것으로 추정). 코에 흙이 살짝 묻음(외곽선 색 점 2개).
 * 색: 메인 #8B5E3C / 배 #F6D365 / 포인트1 #F5E6D3 (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object KoreanosaurusSprite : DinoSprite {
    override val speciesId: String = "koreanosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF8B5E3C, belly = 0xFFF6D365, accent1 = 0xFFF5E6D3, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 36, y = 26, size = 20)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 18,
            y = 31,
            rows = """
                .......................OOOOOOO.....
                ......................OWWWOMMMO....
                .....................OOWPWOMMMMO...
                ....................OMOWPPOMMMMO...
                .............OOOOOOOMMMOOOMMMMMOOO.
                ......OOOOOOOMMMMMMMMMMMMMMMMMMMMOO
                ...OOOMMMMMMMMMMAAMMAABMBBBOBMMMMMO
                ..OMMMMMAAMMMMMMMMMMBBBBBBBBOOOOOSO
                .OMMMMMMMMMMMMMMMMMBBBBBBOOOOOOOOO.
                OMMMMMMMMMMMAAMMMMBBBBBOO..........
                OMMMAAMMMMMMMMMMMMBBBBO............
                OAMMMMMMMMMMMMMMMBBBBO.............
                OMMMMMMMMMMMMMMMBBBBO..............
                OMBBMMMMMMMBBBBBBBBBO..............
                OSBBBBBBBBBBBBBBBBBO...............
                .OBBBBBBBBBBBBBBBBO................
                ..OOBBBBBBBOOOOOOO.................
                ....OOOOOOO........................
            """,
        )
        val slide = PixelLayer(
            x = 19,
            y = 42,
            rows = """
                ........................OOOOOOO.....
                .............OOOOOOOO..OWWWOMMMO....
                .....OOOOOOOOMMMMMMMMOOOWPWOMMMMO...
                ...OOMMMMMMMMMMMAAMMMMMOWPPOMMMMO...
                ..OMMMMMAAMMMMMMMMMMAAMMOOOMMMMMOOO.
                .OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMOO
                OMMMMMMMMMMMAAMMMMBBBBBBBBBBOBBBBBBO
                OMMMAAMMMMMMMMMMMMBBBBBBBBBBBOOOOOBO
                OAMMMMMMMMMMMMMMMBBBBOOOOOOOOOOOOOO.
                OMBMMMMMMMMMMMMMBBBBO...............
                OMBBBMMMMMMMBBBBBBBBO...............
                OSBBBBBBBBBBBBBBBBBO................
                .OOBBBBBBBBBBBBBBBO.................
                ...OOBBBBBBBOOOOOO..................
                .....OOOOOOO........................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 2,
            y = 37,
            rows = """
                OOO...................
                OSMOO.................
                .OMMMOOO.....OOOOOOM..
                .OSMMMMMOOOOOMMMMMMMM.
                ..OSMMMMMMMMMMMMMMMMMM
                ...OSSMMMMMMMMMMMMMMMM
                ....OOSMMMMMMMMMMMMMMM
                ......OSSSMMMMMMMMMMMM
                .......OOOSSSMMMMMMMMM
                ..........OOOSSSSSSSM.
                .............OOOOOOO..
            """,
        )
        val up = PixelLayer(
            x = 4,
            y = 29,
            rows = """
                OO..................
                OMO.................
                OSMO................
                .OMMOO..............
                .OSMMMO.............
                ..OMMMMO............
                ..OSMMMMOO..........
                ...OSMMMMMOO........
                ....OMMMMMMMOOO.....
                ....OSMMMMMMMMMOOO..
                .....OSMMMMMMMMMMMM.
                ......OSMMMMMMMMMMMM
                .......OSMMMMMMMMMMM
                ........OSMMMMMMMMMM
                .........OSMMMMMMMMM
                ..........OSSMMMMMMM
                ...........OOSSSSSM.
                .............OOOOO..
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 47,
            rows = """
                ...............OOOOOO..
                OOOOOOOOOOOOOOOMMMMMMM.
                OSSMMMMMMMMMMMMMMMMMMMM
                .OOSMMMMMMMMMMMMMMMMMMM
                ...OSSSMMMMMMMMMMMMMMMM
                ....OOOSSMMMMMMMMMMMMMM
                .......OOSSSSMMMMMMMMSM
                .........OOOOSSSSSSSSO.
                .............OOOOOOOO..
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val digA = PixelLayer(
            x = 33,
            y = 39,
            rows = """
                .MMMMM.............
                MMMMMMM............
                MMMMMMMO...........
                MMMMMMMMO..........
                MMMMMMMMMO.........
                MMMMMMMMMMO........
                .MMMMMMMMMMO.......
                ...OMMMMMMMMO......
                ....OMMMMMMMO......
                .....OOMMMMMMO.....
                .......OMMMMMMO....
                ........OMMMMMMOOO.
                .........OMMMMMO..O
                ..........OMMMMOOO.
                ..........OMMMMO..O
                ...........OOOOOOO.
                ..................O
            """,
        )
        val digB = PixelLayer(
            x = 33,
            y = 39,
            rows = """
                .MMMMM..............
                MMMMMMM.............
                MMMMMMMO............
                MMMMMMMMOO..........
                MMMMMMMMMMO.........
                MMMMMMMMMMMO........
                .MMMMMMMMMMMO.......
                ...OOMMMMMMMMO......
                .....OOMMMMMMMOO....
                .......OMMMMMMMMOOO.
                ........OOMMMMMMO..O
                ..........OMMMMMOOO.
                ...........OMMMMO..O
                ............OOOOOOO.
                ...................O
            """,
        )
        val run = PixelLayer(
            x = 33,
            y = 39,
            rows = """
                .MMMMM...........
                MMMMMMM..........
                MMMMMMMO.........
                MMMMMMMMO........
                MMMMMMMMMO.......
                MMMMMMMMMMO......
                .MMMMMMMMMMO.....
                ...OMMMMMMMMO....
                ....OOMMMMMMMOOO.
                ......OMMMMMMO..O
                .......OMMMMMOOO.
                ........OMMMMO..O
                .........OOOOOOO.
                ................O
            """,
        )
        val jump = PixelLayer(
            x = 33,
            y = 38,
            rows = """
                .MMMMMM............
                MMMMMMMMMMO........
                MMMMMMMMMMMO.......
                MMMMMMMMMMMMOO.....
                MMMMMMMMMMMMMMOOOO.
                MMMMMMMMMMMMMMMO..O
                .MMMOOOMMMMMMMMOOO.
                .......OOOOMMMMO..O
                ...........OOOOOOO.
                ..................O
            """,
        )
        val slide = PixelLayer(
            x = 34,
            y = 47,
            rows = """
                .MMMMM.............
                MMMMMMM............
                MMMMMMMMM..........
                MMMMMMMMMMO........
                MMMMMMMMMMMOOO.....
                MMMMMMMMMMMMMMOOOO.
                .MMMMMMMMMMMMMMO..O
                ...OOOMMMMMMMMMOOO.
                ......OOMMMMMMMO..O
                ........OOOOOOOOOO.
                ..................O
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -9),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.digA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -9),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.digB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.backFar, dx = -5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.fwdNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.fwdFar, dx = -5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.backNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.tuckFar, dx = -8, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.tuckNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.crouchFar, dx = -9),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.crouchNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
