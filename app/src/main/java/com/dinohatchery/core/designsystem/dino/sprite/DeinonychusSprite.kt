package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 데이노니쿠스 도트 스프라이트 — 명세 11-3.
 * 데이노니쿠스: 벨로키랍토르보다 크고 다부진 몸 + 뒷발 두 번째 발가락의 큰 갈고리 발톱 + 팔 날개깃(끝 포인트2). 줄무늬(포인트1).
 * 진지한 형. 벨로키랍토르와 헷갈리지 않게: 칸을 더 크게 채우고, 몸을 수평으로 길게, 꼬리는 곧고 뻣뻣하게 뒤로, 회색 + 빨간 깃털 끝.
 * 색: 메인 #7A7F8C / 배 #E6E8EC / 포인트1 #2F323A / 포인트2 #D9483B. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object DeinonychusSprite : DinoSprite {
    override val speciesId: String = "deinonychus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF7A7F8C, belly = 0xFFE6E8EC, accent1 = 0xFF2F323A, accent2 = 0xFFD9483B)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 35, y = 14, size = 26)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 16,
            y = 21,
            rows = """
                .......................OOOOOOO............
                ......................OOOOMMMMO...........
                .....................OOWWWOMMMMO..........
                ....................OMOWPWOMMMMMO.........
                ....................OMOWPPOMMMMMMOO.......
                ....................OMMOOOMMMMMMMMMOOOO...
                ....................OMMMMMMMMOMMMMMMMMMOO.
                ...................OMMMMMMMMMMOOOOMMMMMMMO
                .................OOMMMMMBBBBBBMMMWOOOOOMMO
                ................OAAMMMBBBBBBBBBSSSSSWSSSSO
                ..........OOOO.OMAAMMBBBBBOOOOOOOOOOOOOOO.
                ......OOOOMMAAOMMAMMMBBBBO................
                ....OOMAAMMMAAMMMMMMBBBBO.................
                ..OOMMMAAMMMAMMMMMMBBBBO..................
                .OAAMMMAMMMMMMMMMMBBBBBO..................
                OMAAMMMMMMMMMMMMMMBBBBO...................
                OMAMMMMMMMMMMMMMMMBBBO....................
                OMMMMMMMMMMMMMMMMBBBO.....................
                OMMMMMMMMMMMMMMMBBBBO.....................
                OMMMMMMMMMMMMMBBBBBBO.....................
                OSMMMMMMMMMMBBBBBBBO......................
                .OBBMMMMBBBBBBBBBOO.......................
                ..OOBBBBBBBBBBBOO.........................
                ....OOOBBBBOOOO...........................
                .......OOOO...............................
            """,
        )
        val slide = PixelLayer(
            x = 16,
            y = 37,
            rows = """
                ........................OOOOOOO............
                .......................OOOOMMMMO...........
                ......................OOWWWOMMMMO..........
                .....................OMOWPWOMMMMMO.........
                ...................OOMMOWPPOMMMMMMOO.......
                ..........OO...OOOOMMMMMOOOMMMMMMMMMOOOO...
                .....OOOOOMMOOOMMAAMMMMMMMMMMMOMMMMMMMMMOO.
                ...OOMMAAMMMAAMMMAAMMMMMMMMMMMMOOOOMMMMMMMO
                ..OMMMMAAMMMAAMMMAMMMMMBBBBBBBBMMMWOOOOOMMO
                .OAAMMMAMMMMAMMMMMMMBBBBBBBBBBBBSSSSSWSSSSO
                OMAAMMMMMMMMMMMMMMBBBBBBBBOOOOOOOOOOOOOOOO.
                OMAMMMMMMMMMMMMMMMBBBBBOOO.................
                OMMMMMMMMMMMMMMMMBBBBOO....................
                OMMMMMMMMMMMMMMMBBBBO......................
                OMMMMMMMMMMMMMMBBBBBO......................
                OSMMMMMMMMMMMBBBBBBO.......................
                .OBBBBMMBBBBBBBBBBO........................
                ..OOBBBBBBBBBBBBOO.........................
                ....OOOOOBBOOOOO...........................
                .........OO................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 30,
            rows = """
                OO....................
                OSOOOOOOO.............
                OOSMMMAAMOOOOOOO......
                ..OSSMAMMMMAAMMMOOOO..
                ...OOSSMMMMAMMMMMMMMO.
                .....OOSMMMMMMMMMMMMMM
                .......OSSMMMMMMMMMMMM
                ........OOSSMMMMMMMMMM
                ..........OOSMMMMMMMMM
                ............OSSMMMMMMM
                .............OOSSMMMM.
                ...............OOMMM..
            """,
        )
        val up = PixelLayer(
            x = 3,
            y = 24,
            rows = """
                OOO.................
                OSMOO...............
                .OSMAOO.............
                ..OMAMMOO...........
                ..OSMMMMMOO.........
                ...OSMMMMAAO........
                ....OSMMMAMMOO......
                .....OSMMMMMMMOO....
                ......OSMMMMMMMMOO..
                .......OSMMMMMMMMMO.
                ........OMMMMMMMMMMM
                ........OSMMMMMMMMMM
                .........OSMMMMMMMMM
                ..........OSMMMMMMMM
                ...........OSMMMMMMM
                ............OSMMMMM.
                .............OMMMM..
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 44,
            rows = """
                OOOOOOOOOOOOOOOOOOOO..
                OSMMMMAAMMMAAMMMMMMMM.
                OOSSSMAMMMMAMMMMMMMMMM
                ..OOOSSMMMMMMMMMMMMMMM
                .....OOSSSMMMMMMMMMMMM
                .......OOOSSMMMMMMMMMM
                ..........OOSSSMMMMMMM
                ............OOOSSMMMM.
                ...............OOMMM..
            """,
        )
    }

    /** 뒷발 두 번째 발가락의 들린 갈고리 발톱 — 가까운 뒷다리 위(HIND_LEG_NEAR 칸, 다리 다음). 공유 다리 변형마다 발 위치에 맞춤 */
    private object Claw {
        val stand = PixelLayer(
            x = 30,
            y = 51,
            rows = """
                ...OO.
                ..O..O
                .O...O
                OO....
                OO....
            """,
        )
        val fwd = PixelLayer(
            x = 38,
            y = 51,
            rows = """
                ...OO.
                ..O..O
                .O...O
                OO....
                OO....
            """,
        )
        val back = PixelLayer(
            x = 20,
            y = 51,
            rows = """
                ...OO.
                ..O..O
                .O...O
                OO....
                OO....
            """,
        )
        val tuck = PixelLayer(
            x = 33,
            y = 44,
            rows = """
                ...OO.
                ..O..O
                .O...O
                OO....
                OO....
            """,
        )
        val crouch = PixelLayer(
            x = 31,
            y = 51,
            rows = """
                ...OO.
                ..O..O
                .O...O
                OO....
                OO....
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 34,
            y = 35,
            rows = """
                .MMM........
                MMMMO.......
                CMMMMO......
                CMMMMMOO....
                .MMMMMMMO...
                .MMMMMMMO.O.
                .CMMMMMMO.O.
                .OCCMMMMO..O
                ..OOCMMO....
                ....OCCO....
                .....OOO....
            """,
        )
        val idleB = PixelLayer(
            x = 34,
            y = 35,
            rows = """
                .MMM........
                MMMMMO......
                CMMMMMOO....
                CMMMMMMMO...
                .MMMMMMMO.O.
                .MMMMMMMO.O.
                .CMMMMMMO..O
                .OCCMMMO....
                ..OOCCCO....
                ....OOOO....
            """,
        )
        val run = PixelLayer(
            x = 34,
            y = 35,
            rows = """
                .MMM.........
                MMMMMOOO.....
                CMMMMMMMOO...
                CMMMMMMMMO.O.
                .MMMMMMMMO.O.
                .CCMMMMMO...O
                .OOCCCCMO....
                ...OOOOCO....
                .......OO....
            """,
        )
        val jump = PixelLayer(
            x = 34,
            y = 33,
            rows = """
                .....MMOOO...
                .MMMMMMMMO.O.
                MMMMMMMMMO.O.
                CMMMMMMMO...O
                CMMMMMMMO....
                .MMMMCCCO....
                .CCCCOOOO....
                .OOOO........
            """,
        )
        val slide = PixelLayer(
            x = 35,
            y = 47,
            rows = """
                .MMM........
                MMMMMMO.....
                CMMMMMMOO...
                CMMMMMMMO.O.
                .CCMMMMMO.O.
                .OOCCCMO...O
                ...OOOCO....
                ......OO....
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -3),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, Claw.stand),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.standFar, dx = -7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.standNear, dx = -3),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, Claw.stand),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.backFar, dx = -3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.fwdNear, dx = -3),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, Claw.fwd),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.fwdFar, dx = -3),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.backNear, dx = -3),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, Claw.back),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.tuckFar, dx = -6, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.tuckNear, dx = -3),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, Claw.tuck),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, StrongBipedLegs.crouchFar, dx = -7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, StrongBipedLegs.crouchNear, dx = -3),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, Claw.crouch),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
