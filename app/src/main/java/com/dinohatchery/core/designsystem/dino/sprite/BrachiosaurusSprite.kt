package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 브라키오사우루스 (목 긴 네 발) 도트 스프라이트 — 명세 11-3.
 * 색: 메인 #8FD3E8 / 배 #FFFDE8 / 포인트1 = 반점 #5FAFCB / 포인트2 = 코 혹 #6CC0DC. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다(결정 D-189).
 * 얼굴(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선)은 모든 공룡 공통 규칙(D-190). 볼터치는 그리지 않는다(D-194).
 * 전설 등급 반짝이 픽셀은 고립 픽셀 규칙 때문에 그리지 않고 카드 테두리 빛에 맡긴다(D-191).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 * 레이어 좌표(x, y)는 64×64 칸 안의 왼쪽 위 위치이고, 포즈는 "어떤 변형을 몇 픽셀 옮겨 놓을지"만 정한다.
 */
internal object BrachiosaurusSprite : DinoSprite {
    override val speciesId: String = "brachiosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF8FD3E8, belly = 0xFFFFFDE8, accent1 = 0xFF5FAFCB, accent2 = 0xFF6CC0DC)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 38, y = 6, size = 24)

    /** 몸통+목+머리(머리 위 코 혹 포함) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 13,
            y = 10,
            rows = """
                ...................................OO.........
                .................................OOCCOO.......
                ................................OCCCCCO.......
                ................................OOOOOCCO......
                ..............................OOMMMMMOOO......
                .............................OMMMMMMMMMMO.....
                ............................OMMMMMMMMMMMMO....
                ...........................OMMMMMOOOMMMMMMO...
                ...........................OMMMMOWWWOMMMMMMOO.
                ...........................OMMMMOWPWOMMMMMMMOO
                ..........................OOMMMMOWPPOMMMMMMMSO
                ..........................OMOMMMMOOOMMMMMMMSSO
                .........................OMMOMMMMMMMMOMMMMSSSO
                .........................OMMMOBBBBBBBOOOOOOOO.
                ........................OMMMMMOOOBBBBOOOOOOO..
                .......................OMMMMMMSSOOOOO.........
                .......................OMMMMBBBBO.............
                ......................OMMAAMBBBO..............
                ......................OMMAAMBBBO..............
                .....................OMMMMMMBBO...............
                ....................OMMMMMMMBBO...............
                ....................OMMMMMMMBBO...............
                ................OOOOMMMMMMMSBO................
                ..............OOMMMMMMMMMMMSBO................
                .............OMMMMMAAMMMMMSSO.................
                ............OMMMMMMAAMMMMMSSO.................
                ............OMAAMMMMMMMMMMSO..................
                .......OOOOOMMAAMMMMMMMMMMSO..................
                ....OOOMMMMMMMMMMMMMMMMMMMSO..................
                ...OMMMMMMMMMMMMMMMMMMMMMMSO..................
                .OOMMMMMAAMMMMMMMMMMMMMMMMSO..................
                .OMMMMMMAAMMMMMMMMMMMMMMMSSO..................
                OMMMMMMMMMMMMMMMMMMMMMMMMSSO..................
                OMAAMMMMMMMMMMMMMMMMMMMMSSO...................
                OMAAMMMMMMMMMMMMMMMMMMMSSSO...................
                OMMMMMMMMMMMMMMMMMMMMMSSSO....................
                OMMMMMMMMMMMMMMMMMMSSSSSO.....................
                .OBBBBBBBBBBBBBBBBBBBOOO......................
                .OBBBBBBBBBBBBBBBBBBO.........................
                ..OOBBBBBBBBBBBBBBBO..........................
                ....OOBBBBBBBBBBOOO...........................
                ......OOOOOOOOOO..............................
            """,
        )
        val slide = PixelLayer(
            x = 13,
            y = 33,
            rows = """
                ...................................OOOOO........
                ..................................OCCCCCO.......
                ..................................OCCCCCO.......
                .................................OOOOOOOO.......
                ...............................OOMMMMMMMOO......
                .............................OOMMMMMMMMMMMO.....
                ...........................OOOMMMMMOOOMMMMMO....
                .........................OOMMOMMMMOWWWOMMMMMOO..
                ..................OO...OOMMMMOMMMMOWPWOMMMMMMMO.
                ...............OOOMMOOOMMMMMMOMMMMOWPPOMMMMMMMOO
                .........OOOOOOMMMMMMMAAMMMMMOMMMMMOOOMMMMMMMSSO
                .....OOOOMMMMMMAAMMMMMAAMMMMMMOMMMMMMMMMMMMMSSSO
                ...OOMMMMAAMMMMMMMMMMMMMMMBBBBOBBBBBBBOOOOOOOOO.
                .OOMMMMMMAAMMMMMMMMMMMMMMMBBBBOOOBBBBBBBBBBBOO..
                .OMMMMMMMMMMMMMMMMMMMMMMMMBBBO...OOOOOOOOOOO....
                OMMAAMMMMMMMMMMMMMMMMMMMMSBBO...................
                OMMAAMMMMMMMMMMMMMMMMMMMMSBO....................
                OMMMMMMMMMMMMMMMMMMMMMMMSSO.....................
                OMMMMMMMMMMMMMMMMMMMMMMSSSO.....................
                .OMMMMMMMMMMMMMMMMMMMSSSSO......................
                .OOBBBBBBBBBBBBBBBBBBBBOO.......................
                ...OOBBBBBBBBBBBBBBBOOO.........................
                .....OOOOBBBBBBBOOOO............................
                .........OOOOOOO................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 6,
            y = 40,
            rows = """
                .......OOOOM..
                ......OMMMMMM.
                .....OMMMMMMMM
                ....OMMMMMMMMM
                ....OMMMMMMMMM
                ...OMMMMMMMMMS
                ..OMMMMMMMMMSS
                .OMMMMMMMSSSS.
                .OMMMSSSSOSS..
                .OMMSOOOO.....
                OMMSO.........
                OMSO..........
                OSO...........
                OO............
            """,
        )
        val up = PixelLayer(
            x = 5,
            y = 39,
            rows = """
                ........OOOOO..
                OOO..OOOMMMMMM.
                OMMOOMMMMMMMMMM
                .OMMMMMMMMMMMMM
                .OMMMMMMMMMMMMM
                .OSSMMMMMMMMMMS
                ..OOSSSMMMMMMMS
                ....OOOSSSMMSS.
                .......OOOSSSS.
                ..........OS...
            """,
        )
        val slide = PixelLayer(
            x = 5,
            y = 46,
            rows = """
                ........OOOOM..
                .......OMMMMMM.
                ......OMMMMMMMM
                .....OMMMMMMMMM
                ...OOMMMMMMMMMS
                ...OMMMMMMMMMSS
                ..OMMMMMMMSSSS.
                .OMMMSSSSSOOS..
                OMSSSOOOOO.....
                OSOOO..........
                OO.............
            """,
        )
    }

    /** 앞다리(가까운 쪽, 뒷다리보다 길다) */
    private object FrontLegNear {
        val stand = PixelLayer(
            x = 32,
            y = 41,
            rows = """
                ..MMMSO..
                .MMMMSO..
                MMMMMMSO.
                MMMMMMSO.
                MMMMMMSO.
                OMMMMMSO.
                OMMMMMSO.
                OMMMMMSO.
                .OMMMMSO.
                .OMMMSO..
                .OMMMSO..
                .OMMMSO..
                .OMMMSO..
                .OMMMSO..
                .OMMMSO..
                .OMMMSO..
                OMMMMMMOO
                OMMMMBMBO
                OOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 32,
            y = 41,
            rows = """
                ..MMMSO........
                .MMMMSO........
                MMMMMMSO.......
                MMMMMMSO.......
                MMMMMMMSO......
                .OMMMMMSO......
                .OMMMMMSO......
                ..OMMMMMSO.....
                ..OMMMMMSO.....
                ...OMMMMMSO....
                ....OMMMMSO....
                ....OMMMMSO....
                .....OMMMMSO...
                .....OMMMMSO...
                ......OMMMSO...
                ......OMMMSO...
                .....OMMMMMMOOO
                .....OMMMMMBMBO
                .....OOOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 26,
            y = 41,
            rows = """
                ........MMMSO.
                .......MMMMSO.
                ......MMMMMMSO
                ......MMMMMMSO
                ......MMMMMMSO
                .....MMMMMMMSO
                .....OMMMMMSO.
                .....OMMMMMSO.
                .....OMMMMSO..
                ....OMMMMMSO..
                ....OMMMMSO...
                ...OMMMMMSO...
                ..OMMMMMSO....
                ..OMMMMSO.....
                ..OMMMSSO.....
                OOMMMMMMSO....
                OMMMMMBMBO....
                OOOOOOOOOO....
            """,
        )
        val tuck = PixelLayer(
            x = 32,
            y = 41,
            rows = """
                ..MMMSO....
                .MMMMSO....
                MMMMMMSO...
                MMMMMMMSO..
                MMMMMMMSO..
                .OMMMMMMSO.
                .OMMMMMMSO.
                ..OMMMMMMSO
                ...OMMMMMSO
                ...OMMMMMSO
                ...OMMMMSSO
                .OOMMMMBMBO
                .OOOOOOOOOO
            """,
        )
        val crouch = PixelLayer(
            x = 33,
            y = 48,
            rows = """
                ..MMSO......
                .MMMMSO.....
                MMMMMMSO....
                MMMMMMSO....
                MMMMMMMSO...
                OMMMMMMSO...
                .OMMMMMMSO..
                ..OMMMMMSO..
                ..OMMMMMSO..
                ..OMMMMMMMOO
                ..OMMMMMBMBO
                ..OOOOOOOOOO
            """,
        )
    }

    /** 앞다리(먼 쪽, 그림자 색) */
    private object FrontLegFar {
        val stand = PixelLayer(
            x = 32,
            y = 41,
            rows = """
                ..OOOOO..
                .OSSSSO..
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                .OSSSSSO.
                .OSSSSO..
                .OSSSSO..
                .OSSSSO..
                .OSSSSO..
                .OSSSSO..
                .OSSSSO..
                .OSSSSO..
                OSSSSSSOO
                OSSSSBSBO
                OOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 32,
            y = 41,
            rows = """
                ..OOOOO........
                .OSSSSO........
                OSSSSSSO.......
                OSSSSSSO.......
                OSSSSSSSO......
                .OSSSSSSO......
                .OSSSSSSO......
                ..OSSSSSSO.....
                ..OSSSSSSO.....
                ...OSSSSSSO....
                ....OSSSSSO....
                ....OSSSSSO....
                .....OSSSSSO...
                .....OSSSSSO...
                ......OSSSSO...
                ......OSSSSO...
                .....OSSSSSSOOO
                .....OSSSSSBSBO
                .....OOOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 26,
            y = 41,
            rows = """
                ........OOOOO.
                .......OSSSSO.
                ......OSSSSSSO
                ......OSSSSSSO
                ......OSSSSSSO
                .....OSSSSSSSO
                .....OSSSSSSO.
                .....OSSSSSSO.
                .....OSSSSSO..
                ....OSSSSSSO..
                ....OSSSSSO...
                ...OSSSSSSO...
                ..OSSSSSSO....
                ..OSSSSSO.....
                ..OSSSSSO.....
                OOSSSSSSSO....
                OSSSSSBSBO....
                OOOOOOOOOO....
            """,
        )
        val tuck = PixelLayer(
            x = 32,
            y = 41,
            rows = """
                ..OOOOO....
                .OSSSSO....
                OSSSSSSO...
                OSSSSSSSO..
                OSSSSSSSO..
                .OSSSSSSSO.
                .OSSSSSSSO.
                ..OSSSSSSSO
                ...OSSSSSSO
                ...OSSSSSSO
                ...OSSSSSSO
                .OOSSSSBSBO
                .OOOOOOOOOO
            """,
        )
        val crouch = PixelLayer(
            x = 33,
            y = 48,
            rows = """
                ..OOOO......
                .OSSSSO.....
                OSSSSSSO....
                OSSSSSSO....
                OSSSSSSSO...
                OSSSSSSSO...
                .OSSSSSSSO..
                ..OSSSSSSO..
                ..OSSSSSSO..
                ..OSSSSSSSOO
                ..OSSSSSBSBO
                ..OOOOOOOOOO
            """,
        )
    }

    /** 뒷다리(가까운 쪽) */
    private object HindLegNear {
        val stand = PixelLayer(
            x = 14,
            y = 45,
            rows = """
                ..MMSS...
                .OMMMSS..
                OMMMMMSS.
                OMMMMMSS.
                OMMMMMSS.
                OMMMMMSO.
                OMMMMMSO.
                OMMMMMSO.
                OMMMMMSO.
                OMMMMMSO.
                .OMMMMSO.
                .OMMMSSO.
                OMMMMMMSO
                OMMMMBMBO
                OOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 14,
            y = 45,
            rows = """
                ..MMSS.........
                .OMMMSS........
                OMMMMMSS.......
                OMMMMMMSS......
                OMMMMMMSS......
                OMMMMMMMSO.....
                OMMMMMMMSO.....
                .OMMMMMMMSO....
                ..OMMMMMMMSO...
                ...OMMMMMMMSO..
                ....OMMMMMMSO..
                .....OMMMMMSO..
                .....OMMMMMMMOO
                .....OMMMMMBMBO
                .....OOOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 8,
            y = 45,
            rows = """
                ........MMSS..
                .......OMMMSS.
                ......OMMMMMSS
                ......OMMMMMSS
                .....OMMMMMMSS
                .....OMMMMMMSO
                ....OMMMMMMMSO
                ..OOMMMMMMMSO.
                ..OMMMMMMMSO..
                .OMMMMMMMMSO..
                .OMMMMMMMSO...
                OMMMMMMMSO....
                OMMMMMBMBO....
                OOOOOOOOOO....
            """,
        )
        val tuck = PixelLayer(
            x = 14,
            y = 45,
            rows = """
                ..MMSS......
                .OMMMMSS....
                OMMMMMMSS...
                OMMMMMMMSS..
                OMMMMMMMMSS.
                OMMMMMMMMMSO
                OMMMMMMMMMSO
                .OMMMMMMMMSO
                .OMMMMMMMMSO
                .OMMMMMBMBO.
                .OOOOOOOOOO.
            """,
        )
        val crouch = PixelLayer(
            x = 13,
            y = 48,
            rows = """
                ...SS.......
                .OOMMSS.....
                OMMMMMSS....
                OMMMMMMSS...
                OMMMMMMSS...
                OMMMMMMMSS..
                OMMMMMMMMSO.
                .OMMMMMMMSO.
                ..OMMMMMMSO.
                ..OMMMMMMMSO
                ..OMMMMMBMBO
                ..OOOOOOOOOO
            """,
        )
    }

    /** 뒷다리(먼 쪽, 그림자 색) */
    private object HindLegFar {
        val stand = PixelLayer(
            x = 14,
            y = 45,
            rows = """
                ..OOOO...
                .OSSSSO..
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                OSSSSSSO.
                .OSSSSSO.
                .OSSSSSO.
                OSSSSSSSO
                OSSSSBSBO
                OOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 14,
            y = 45,
            rows = """
                ..OOOO.........
                .OSSSSO........
                OSSSSSSO.......
                OSSSSSSSO......
                OSSSSSSSO......
                OSSSSSSSSO.....
                OSSSSSSSSO.....
                .OSSSSSSSSO....
                ..OSSSSSSSSO...
                ...OSSSSSSSSO..
                ....OSSSSSSSO..
                .....OSSSSSSO..
                .....OSSSSSSSOO
                .....OSSSSSBSBO
                .....OOOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 8,
            y = 45,
            rows = """
                ........OOOO..
                .......OSSSSO.
                ......OSSSSSSO
                ......OSSSSSSO
                .....OSSSSSSSO
                .....OSSSSSSSO
                ....OSSSSSSSSO
                ..OOSSSSSSSSO.
                ..OSSSSSSSSO..
                .OSSSSSSSSSO..
                .OSSSSSSSSO...
                OSSSSSSSSO....
                OSSSSSBSBO....
                OOOOOOOOOO....
            """,
        )
        val tuck = PixelLayer(
            x = 14,
            y = 45,
            rows = """
                ..OOOO......
                .OSSSSOO....
                OSSSSSSSO...
                OSSSSSSSSO..
                OSSSSSSSSSO.
                OSSSSSSSSSSO
                OSSSSSSSSSSO
                .OSSSSSSSSSO
                .OSSSSSSSSSO
                .OSSSSSBSBO.
                .OOOOOOOOOO.
            """,
        )
        val crouch = PixelLayer(
            x = 13,
            y = 48,
            rows = """
                ...OO.......
                .OOSSOO.....
                OSSSSSSO....
                OSSSSSSSO...
                OSSSSSSSO...
                OSSSSSSSSO..
                OSSSSSSSSSO.
                .OSSSSSSSSO.
                ..OSSSSSSSO.
                ..OSSSSSSSSO
                ..OSSSSSBSBO
                ..OOOOOOOOOO
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, FrontLegFar.stand, dx = 4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HindLegFar.stand, dx = 4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HindLegNear.stand),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, FrontLegNear.stand),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, FrontLegFar.stand, dx = 4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HindLegFar.stand, dx = 4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HindLegNear.stand),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, FrontLegNear.stand),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, FrontLegFar.back, dx = 4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HindLegFar.fwd, dx = 4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HindLegNear.back),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, FrontLegNear.fwd),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, FrontLegFar.fwd, dx = 4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HindLegFar.back, dx = 4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HindLegNear.fwd),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, FrontLegNear.back),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, FrontLegFar.tuck, dx = 4, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HindLegFar.tuck, dx = 4, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HindLegNear.tuck),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, FrontLegNear.tuck),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, FrontLegFar.crouch, dx = 4),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, HindLegFar.crouch, dx = 4),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, HindLegNear.crouch),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, FrontLegNear.crouch),
        ),
    )
}
