package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 파라사우롤로푸스 도트 스프라이트 — 명세 11-3.
 * 파라사우롤로푸스: 머리 뒤로 길게 뻗은 관 모양 볏(포인트1 #2F5E9E + 배 색 흰 줄) + 오리 부리. 노래하는 공룡.
 * 두 발로 서되 앞발을 몸 앞에 내린 자세. 볏에서 나오는 음표 연출은 몸에서 떨어진 픽셀이 생겨 그리지 않았다(D-191 과 같은 이유).
 * 색: 메인 #7FB8E6 / 배 #EEF6FD / 포인트1 #2F5E9E (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(StrongBipedLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object ParasaurolophusSprite : DinoSprite {
    override val speciesId: String = "parasaurolophus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF7FB8E6, belly = 0xFFEEF6FD, accent1 = 0xFF2F5E9E, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 30, y = 9, size = 26)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 15,
            y = 10,
            rows = """
                ........OOO..........................
                .......OAAAOO........................
                .......OAABAAOO......................
                .......OAAABBAAO.....................
                ........OOAAABBAOO...................
                ..........OOAAABBAOO.................
                ............OAAAABBAOO...............
                .............OOAAAABBAOO.............
                ...............OOAAAABBAOO...........
                .................OAAAAABBAO..........
                ..................OOAAAAABAOOO.......
                ....................OOAOOOAOMMO......
                ......................OWWWOOMMO......
                .....................OOWPWOMMMMO.....
                .....................OOWPPOMMMMMOO...
                .....................OMOOOMMMMMMMMOO.
                ....................OMMMMBBMOMMMMMMMO
                ...................OMMMBBBBBBOOOOOOOO
                ..................OMMMMBBBBOOOSSSSOO.
                .................OMMMMBBBBO...OOOO...
                ................OMMMMBBBBO...........
                ...............OMMMMMBBBBO...........
                .......OOOOOOOOMMMMMBBBBO............
                .....OOMMMMMMMMMMMMBBBBO.............
                ...OOMMMMMMMMMMMMMMBBBBO.............
                ..OMMMMMMMMMMMMMMMBBBBO..............
                .OMMMMMMMMMMMMMMMMBBBO...............
                .OMMMMMMMMMMMMMMMMBBBO...............
                OMMMMMMMMMMMMMMMMBBBO................
                OMMMMMMMMMMMMMMMMBBBO................
                OMMMMMMMMMMMMMMMBBBSO................
                OMMMMMMMMMMMMMMBBBMO.................
                OMMMMMMMMMMMMBBBBMSO.................
                OSMMMMMMMMMBBBBMSSO..................
                .OBBBBBBBBBBBBSSOO...................
                ..OOBBBBBBBBBSOO.....................
                ....OOOOOOOOOO.......................
            """,
        )
        val slide = PixelLayer(
            x = 16,
            y = 31,
            rows = """
                ...........OOO.........................
                ..........OAAAOOO......................
                ..........OAABBAAOOOO..................
                ..........OAAAABBBBAAOOO...............
                ...........OOOAAAAABBBAAOOO............
                ..............OOOAAAAABBBBAOO..........
                .................OOAAAAAAABBAOOO.......
                ...................OOOAAAOOOAOMMO......
                ......................OOOWWWOOMMO......
                .....................OMMOWPWOMMMMO.....
                ...............OOOOOOMMMOWPPOMMMMMOO...
                .......OOOOOOOOMMMMMMMMMMOOOMMMMMMMMOO.
                ....OOOMMMMMMMMMMMMMMMMMMMBBBMOMMMMMMMO
                ...OMMMMMMMMMMMMMMMMMMMBBBBBBBBOOOOOOOO
                .OOMMMMMMMMMMMMMMMMMBBBBBBBBBOOOSSSSOO.
                .OMMMMMMMMMMMMMMMMBBBBBBBBOOO...OOOO...
                OMMMMMMMMMMMMMMMMMBBBBBOOO.............
                OMMMMMMMMMMMMMMMMMBBBOO................
                OMMMMMMMMMMMMMMMMBBBO..................
                OMMMMMMMMMMMMMMMMBBBO..................
                OMMMMMMMMMMMMMMBBBBBO..................
                OSMMMMMMMMMMMMBBBBBO...................
                .OBMMMMMMMMBBBBBBBOO...................
                ..OBBBBBBBBBBBBBBO.....................
                ...OOOBBBBBBBBOOO......................
                ......OOOOOOOO.........................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 35,
            rows = """
                OOO............OOOO...
                OMMOO.......OOOMMMMM..
                OSMMMOOOOOOOMMMMMMMMM.
                .OSMMMMMMMMMMMMMMMMMMM
                ..OSMMMMMMMMMMMMMMMMMM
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
            y = 27,
            rows = """
                OO..................
                OMO.................
                OMMO................
                OSMMO...............
                .OMMMO..............
                .OMMMMOO............
                .OSMMMMMOO..........
                ..OSMMMMMMOOOOOOO...
                ...OMMMMMMMMMMMMMM..
                ...OSMMMMMMMMMMMMMM.
                ....OSMMMMMMMMMMMMMM
                .....OSMMMMMMMMMMMMM
                ......OSMMMMMMMMMMMM
                .......OSMMMMMMMMMMM
                ........OSSMMMMMMMMM
                .........OOSSMMMMMM.
                ...........OOSSSMM..
                .............OOOM...
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 45,
            rows = """
                ...............OOOO...
                ...........OOOOMMMMM..
                OOOOOOOOOOOMMMMMMMMMM.
                OSMMMMMMMMMMMMMMMMMMMM
                .OSMMMMMMMMMMMMMMMMMMM
                ..OSSMMMMMMMMMMMMMMMMM
                ...OOSSMMMMMMMMMMMMMMM
                .....OOSSMMMMMMMMMMMMM
                .......OOSSSSMMMMMMSM.
                .........OOOOSSSSSSO..
                .............OOOOOO...
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 31,
            y = 38,
            rows = """
                .MMO.......
                MMMMO......
                MMMMMO.....
                MMMMMMO....
                .MMMMMMO...
                ..OMMMMO...
                ...OMMMMO..
                ....OOMMMO.
                ......OMMO.
                .......OOOO
                .........O.
            """,
        )
        val idleB = PixelLayer(
            x = 31,
            y = 38,
            rows = """
                .MMO.......
                MMMMO......
                MMMMMO.....
                MMMMMMO....
                .MMMMMMO...
                ..OOMMMMO..
                ....OMMMMO.
                .....OOMMO.
                .......OOOO
                .........O.
            """,
        )
        val run = PixelLayer(
            x = 31,
            y = 38,
            rows = """
                .MMO........
                MMMMOO......
                MMMMMMOO....
                MMMMMMMMOO..
                .MOMMMMMMMO.
                ...OOOMMMMO.
                ......OOOOOO
                ..........O.
            """,
        )
        val jump = PixelLayer(
            x = 31,
            y = 37,
            rows = """
                .MMMMOOOOO.
                MMMMMMMMMO.
                MMMMMMMMOOO
                MMMMMOOO.O.
                .MMOO......
            """,
        )
        val slide = PixelLayer(
            x = 33,
            y = 48,
            rows = """
                .MMO......
                MMMMO.....
                MMMMMOO...
                MMMMMMMO..
                .OOMMMMMO.
                ...OOMMMO.
                .....OOOOO
                ........O.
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
