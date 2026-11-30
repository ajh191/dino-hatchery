package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 티라노사우루스 도트 스프라이트 — 명세 11-3.
 * 티라노사우루스: 아주 큰 머리(깊고 네모난 주둥이) + 아주 짧은 두 손가락 팔 + 굵은 다리. 꼬리를 뒤로 뻗어 균형, 피부는 비늘(그림자 색 점).
 * 위엄 있지만 웃는 왕: IDLE 은 짧은 팔을 들어 인사. 주의: 손가락은 2개, 몸 전체를 깃털로 덮지 않는다.
 * 기가노토사우루스와 구분: 몸을 세우고 머리를 높이, 머리는 높고 뭉툭(기가노토는 낮고 길쭉).
 * 색: 메인 #5E7B4A / 배 #EFE6C8 / 포인트1 #3E5530 (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(HeavyBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object TyrannosaurusSprite : DinoSprite {
    override val speciesId: String = "tyrannosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF5E7B4A, belly = 0xFFEFE6C8, accent1 = 0xFF3E5530, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). 얼굴이 또렷하게 앞다리는 빼고 그린다. */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 33, y = 8, size = 28, hiddenSlots = ProfileCrop.FRONT_LEGS)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 13,
            y = 12,
            rows = """
                ..........................OOOOO................
                ........................OOMMMMMOO..............
                ......................OOMOOOMMMMMOO............
                .....................OMMOWWWOMMMMMMO...........
                ....................OAAMOWPWOMMMMMMMO..........
                ....................OAAMOWPPOMMMMMMMMOOO.......
                ...................OAAMMMOOOMMMMMMMMMMMMOOO....
                ...................OMMMMMMMMMMMMMMMMMMMMMMMOO..
                ...................OMMMMMMMMMMMMMMMMMMMMMMMMMO.
                ...................OMMMMMMMMMMMMMMMMMMMMMMMMMO.
                ...................OMMMMMMMMMMMMMMMMMMMMMMMMMMO
                ..................OMMMMMMMMMMMMMMMMMMMMMMMMMMMO
                .................OMMMMMMMMMMMMMOMMMMMMMMMMMMMSO
                ................OAAMMMMMMMMBBBBBOOOOOOOOOOOOMO.
                ...............OMAAMMMMMMMBBBBBBBBBMWMMMWMMSSO.
                ..............OMAAMMMMMMBBBBBBBBBBBSSSSSSSSOO..
                .............OMMMMMMMMMBBBBBBOOOOOOOOOOOOOO....
                ...........OOMMMMMMMMMBBBBBBO..................
                ........OOOMAAMMMMMMMBBBBBBO...................
                ......OOMMMMAAMMMMMMBBBBBBO....................
                ....OOMAAMMAAMMMMMMBBBBBBBO....................
                ...OMMMAAMMMMMMMMMBBBBBBBO.....................
                ..OMMMAAMMMMMMMMMBBBBBBBO......................
                ..OAMMMMMMMMMMMMBBBBBBBO.......................
                .OAAMMMSMMMSMMMSBBBBBBO........................
                .OAMMMMMMMMMMMMBBBBBBO.........................
                OMMMMMMMMMMMMMMBBBBBO..........................
                OMMMMSMMMSMMMSBBBBBO...........................
                OMMMMMMMMMMMMBBBBBBO...........................
                OMMMMMMMMMMBBBBBBBO............................
                OSMSMMMSMBBBBBBBBBO............................
                .OBMMMBBBBBBBBBBBO.............................
                .OBBBBBBBBBBBBBOO..............................
                ..OOBBBBBBBBBOO................................
                ....OOOBBBOOO..................................
                .......OOO.....................................
            """,
        )
        val slide = PixelLayer(
            x = 14,
            y = 32,
            rows = """
                ............................OOOOO................
                ..........................OOMMMMMOO..............
                ........................OOMOOOMMMMMOO............
                .......................OMMOWWWOMMMMMMO...........
                ......................OMMMOWPWOMMMMMMMO..........
                ......................OMMMOWPPOMMMMMMMMOOO.......
                ...............OOOOOOOMMMMMOOOMMMMMMMMMMMMOOO....
                ..............OMAAMMMAAMMMMMMMMMMMMMMMMMMMMMMOO..
                .............OMMAAMMMAAMMMMMMMMMMMMMMMMMMMMMMMMO.
                .......OOOOOOMMAAMMMAAMMMMMMMMMMMMMMMMMMMMMMMMMO.
                .....OOMMMMAAMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMO
                ...OOMAAMMMAAMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMO
                ..OMMMAAMMAAMMMMMMMMMMMMMMMMMMMMMOMMMMMMMMMMMMMSO
                .OMMMAAMMMMMMMMMMMMMMMMMMMMBBBBBBBOOOOOOOOOOOMMO.
                OAAMMMMMMMMMMMMMMMMMMMMMBBBBBBBBBBBBBMWMMMWMMSSO.
                OAAMMMMMMMMMMMMMMBBBBBBBBBBBBBBBBBBBBSSSSSSSSOO..
                OAMSMMMSMMMSMMMSMBBBBBBBBBBBBBBOOOOOOOOOOOOOO....
                OMMMMMMMMMMMMMMMBBBBBBBBBBBBOOO..................
                OMMMMMMMMMMMMMMBBBBBBOOOOOOO.....................
                OMMMMSMMMSMMMSBBBBBBO............................
                OSMMMMMMMMMMBBBBBBBBO............................
                .OMMMMMMMMBBBBBBBBBO.............................
                .OBBBBBBBBBBBBBBBBO..............................
                ..OOBBBBBBBBBBBBOO...............................
                ....OOBBBBBBBBOO.................................
                ......OOOOOOOO...................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 35,
            rows = """
                ............OOOMM....
                ...........OMMMMMM...
                .........OOMMMMMMMM..
                ........OMMMMMMMMMMM.
                .......OMMMMMMMMMMMMM
                .....OOAAMMMMMMMMMMMM
                ...OOMMAMMMMMMMMMMMMM
                OOOAAMMMMMMMMMMMMMMMM
                OMMAMMMMMMMMMMMMMMMMM
                OSMMMMMMMMMMMMMMMMSM.
                .OSSSMMMMMMMMMMMSSO..
                ..OOOSSSSSSSSSSSOO...
                .....OOOOOOOOOOO.....
            """,
        )
        val up = PixelLayer(
            x = 2,
            y = 25,
            rows = """
                OOO.................
                OSAO................
                .OAMO...............
                .OMMMO..............
                .OMMMMO.............
                .OSMMMAO............
                ..OMMMAMOOO.........
                ..OMMMMMMMMOOOO.....
                ..OSMMMMMMMMMMMOO...
                ...OMMMMMMMMMMMMMM..
                ...OSMMMMMMMMMMMMMM.
                ....OMMMMMMMMMMMMMMM
                ....OSMMMMMMMMMMMMMM
                .....OSMMMMMMMMMMMMM
                ......OMMMMMMMMMMMMM
                ......OSMMMMMMMMMMMM
                .......OSSMMMMMMMMM.
                ........OOSMMMMMMM..
                ..........OSSSSMM...
                ...........OOOOM....
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 44,
            rows = """
                .............OOOO....
                ..........OOOMMMMM...
                ......OOOOMMMMMMMMM..
                OOOOOOMAAMMMMMMMMMMM.
                OMMAAMMAMMMMMMMMMMMMM
                OSMAMMMMMMMMMMMMMMMMM
                .OSMMMMMMMMMMMMMMMMMM
                ..OSSMMMMMMMMMMMMMMMM
                ...OOSMMMMMMMMMMMMMMM
                .....OSSSMMMMMMMMMMM.
                ......OOOSSSMMMMMSM..
                .........OOOSSSSSO...
                ............OOOOO....
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val waveA = PixelLayer(
            x = 34,
            y = 31,
            rows = """
                .........O.O
                .........O.O
                ........OOO.
                ......OOMMO.
                ....OOMMMMO.
                ..OOMMMMOO..
                .OMMMMMO....
                OMMMMOO.....
                OMMMO.......
                OOOO........
            """,
        )
        val waveB = PixelLayer(
            x = 34,
            y = 32,
            rows = """
                ..........O.O
                ..........O.O
                ........OOOO.
                ......OOMMMO.
                ...OOOMMMMOO.
                .OOMMMMMOO...
                OMMMMMOO.....
                OMMMOO.......
                OOOO.........
            """,
        )
        val run = PixelLayer(
            x = 34,
            y = 38,
            rows = """
                OOOOO.......
                OMMMMOOO....
                OMMMMMMMOO..
                .OOOOMMMMOOO
                .....OOOOO..
                ..........OO
            """,
        )
        val jump = PixelLayer(
            x = 34,
            y = 35,
            rows = """
                .....OOOOO..
                .MOOOMMMMOOO
                MMMMMMMMOO..
                OMMMMOOO..OO
                OOOOO.......
            """,
        )
        val slide = PixelLayer(
            x = 37,
            y = 49,
            rows = """
                MMMMO......
                OMMMMOO....
                OMMMMMMOO..
                .OOOMMMMOOO
                ....OOOOO..
                .........OO
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.standFar, dx = -9),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.standNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.waveA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.standFar, dx = -9),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.standNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.waveB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.backFar, dx = -5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.fwdNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.fwdFar, dx = -5),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.backNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.tuckFar, dx = -8, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.tuckNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HeavyBipedLegs.crouchFar, dx = -9),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HeavyBipedLegs.crouchNear, dx = -5),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
