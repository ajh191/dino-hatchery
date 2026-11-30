package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 트리케라톱스 (네 발 · 뿔) 도트 스프라이트 — 명세 11-3.
 * 색: 메인 #E07B39 / 배·목덜미 판 안쪽 #F5B27A / 포인트1 = 뿔 #FFF4DE / 포인트2 = 목덜미 판 테두리 #8E3B1A. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다(결정 D-189).
 * 얼굴(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선)은 모든 공룡 공통 규칙(D-190). 볼터치는 그리지 않는다(D-194).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 * 레이어 좌표(x, y)는 64×64 칸 안의 왼쪽 위 위치이고, 포즈는 "어떤 변형을 몇 픽셀 옮겨 놓을지"만 정한다.
 */
internal object TriceratopsSprite : DinoSprite {
    override val speciesId: String = "triceratops"

    override val palette: DinoPalette = DinoPalette(main = 0xFFE07B39, belly = 0xFFF5B27A, accent1 = 0xFFFFF4DE, accent2 = 0xFF8E3B1A)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 31, y = 18, size = 32)

    /** 몸통+머리(목덜미 판·뿔 3개 포함) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 13,
            y = 19,
            rows = """
                ........................OO......................
                ........................OCO..OO.................
                ...................OOOOOCCCOOCO.................
                ...................OCCCCCCCCCCO.................
                ..................OCCCCCBBBCCCCO........OO......
                ................OOCCCBBBBBBBBBCCOOO....OAO......
                ...............OCCCCBBBBBBBBBBCCCCO...OAO.......
                ...............OCCCBBBBBBBBBBBBCCCO..OAAO.......
                ...............OCCCBBBBBBBBBBBBBCCO.OAAO........
                ...............OCCCBBBBBBBBBBBBBCCCOAAO.........
                ...............OCCBBBBBBBBBBBBBBBCOAAAO.......OO
                ...............OCCBBBBBBBBBBBBBBBOAAAO.....OOOAO
                ...............OCCBBBBBBBBBBBBBBOAAAAO..OOOAAAO.
                ...............OCCBBBBBBBBBBBBBOAAAAOOOOAAAAOO..
                ...............OCCCBBBBBBBBBBBOAAAAAOAAAAAOO....
                ............OOOOOCCBBBBBBBBBOOAAAAAOOOAAAO.OO...
                ........OOOOMMMMOCCBBBBBBBBOMOAAAAOMMMOOO.OAO...
                .....OOOMMMMMMMMMOCCBBBBBBOMMOAAAAOMMMMO.OAAO...
                ....OMMMMMMMMMMMMMOCCBBBBBOMMMOOOOMMMMMMOAAAO...
                ...OMMMMMMMMMMMMMMMOCCCCBOMMMMOWWWOMMMMOAAAO....
                ..OMMMMMMMMMMMMMMMMMOOCCCOMMMMOWPWOMMMMOAAAO....
                .OMMMMMMMMMMMMMMMMMMMMOOOOMMMMOWPPOMMMMOAAAOO...
                .OMMMMMMMMMMMMMMMMMMMMMMMOMMMMMOOOMMMMMMOOOMO...
                OMMMMMMMMMMMMMMMMMMMMMMMMOMMMMMMMMMMMMMMMMSSSO..
                OMMMMMMMMMMMMMMMMMMMMMMMMSOMMMMMMMMOMMMMMSSSOO..
                OMMMMMMMMMMMMMMMMMMMMMMMSSOBBBBBBBBBOOOOOOOO....
                .OMMMMMMMMMMMMMMMMMMMMMSSSSOOBBBBBBBBBBBBOO.....
                .OMMMMMMMMMMMMMMMMMMMMSSSSSO.OOOBBOOOOOOO.......
                ..OMMMMMMMMMMMMMMMMMMSSSSSO.....OO..............
                ..OSMMMMMMMMMMMMMMMSSSSSSO......................
                ...OOBBBBBBBBBBBBBBBBBBBO.......................
                .....OOBBBBBBBBBBBBBBBOO........................
                .......OOOBBBBBBBBBOOO..........................
                ..........OOOOOOOOO.............................
            """,
        )
        val slide = PixelLayer(
            x = 13,
            y = 36,
            rows = """
                ..........................OO......................
                .........................OCO..OO..................
                .....................OOOOCCCOOCO........OOO.......
                .....................OCCCCCCCCCO......OOAAO.......
                .....................OCCCBBBBCCCOOO..OAAAO........
                ..................OOOCCCBBBBBBCCCCOOOAAAO.....OOOO
                ..................OCCCCBBBBBBBBCCOOAAAAO..OOOOAAAO
                ...................OCCBBBBBBBBBBOAAAAAOOOOAAAAOOO.
                ...................OCCBBBBBBBBOOAAAAAAOAAAAAOO....
                .........OOOOOOOOOOOCBBBBBBBBOMOAAAAAOMOOAOOOOO...
                .....OOOOMMMMMMMMMMOCBBBBBBBOMMOAAAAOMMMOO.OAAO...
                ...OOMMMMMMMMMMMMMMOCBBBBBBOMMMMOOOOMMMMMOOAAO....
                .OOMMMMMMMMMMMMMMMMOCCBBBBBOMMMMOWWWOMMMMOAAAO....
                OMMMMMMMMMMMMMMMMMMOCCBBBBBOMMMMOWPWOMMMMOAAAO....
                OMMMMMMMMMMMMMMMMMMMOCCCBBBOMMMMOWPPOMMMMOAAOO....
                OMMMMMMMMMMMMMMMMMMMOCCCCBBOMMMMMOOOMMMMMMOOOMO...
                OMMMMMMMMMMMMMMMMMMMMOOCCCCOMMMMMMMMMMMMMMMMSSSO..
                .OSMMMMMMMMMMMMMMMMMSSSOOCCOMMMMMMMMOMMMMMMSSSOO..
                ..OSSBBBBBBBBBBBBBBBBBBBBOOOOBBBBBBBBOOOOOOOOO....
                ...OOOBBBBBBBBBBBBBBBBBOO....OBBBBBBBBBBBBBOO.....
                ......OOOOOBBBBBBBOOOOO.......OOOBBBBOOOOOO.......
                ...........OOOOOOO...............OOOO.............
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 6,
            y = 39,
            rows = """
                ..........OM....
                ........OOMMMM..
                .......OMMMMMMM.
                ......OMMMMMMMMM
                .....OMMMMMMMMMM
                ....OMMMMMMMMMMM
                ...OMMMMMMMMMMMS
                ..OMMMMMMMMMMMSS
                ..OMMMMMMMMSSSS.
                .OMMMSSSSSSSSS..
                OMSSSOOOOOO.....
                OSOOO...........
                OO..............
            """,
        )
        val up = PixelLayer(
            x = 6,
            y = 39,
            rows = """
                .........OOMMM..
                ......OOOMMMMMM.
                ..OOOOMMMMMMMMMM
                OOMMMMMMMMMMMMMM
                OSSMMMMMMMMMMMMM
                .OOSSMMMMMMMMMMS
                ...OOSSSMMMMMMMS
                .....OOOSSMMMSS.
                ........OOSSSSS.
                ..........OSS...
            """,
        )
        val slide = PixelLayer(
            x = 6,
            y = 48,
            rows = """
                .........OOMM..
                .......OOMMMMM.
                .....OOMMMMMMMM
                ...OOMMMMMMMMMM
                ..OMMMMMMMMMMMM
                .OMMMMMMMMMMMMS
                OMMSSSSSSSSSSSS
                OSSOOOOOOOOOOO.
                OOO............
            """,
        )
    }

    /** 앞다리(가까운 쪽) */
    private object FrontLegNear {
        val stand = PixelLayer(
            x = 33,
            y = 43,
            rows = """
                ..MMMSO...
                .MMMMMSO..
                .MMMMMSO..
                .MMMMMSO..
                .MMMMMSO..
                .MMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                ..OMMMSO..
                ..OMMSO...
                ..OMMSO...
                OOMMMMMOOO
                OMMMMMAMAO
                OOOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 34,
            y = 43,
            rows = """
                .MMMSO........
                MMMMMSO.......
                MMMMMSO.......
                MMMMMSO.......
                MMMMMMSO......
                .OMMMMSO......
                .OMMMMSO......
                ..OMMMMSO.....
                ..OMMMMSO.....
                ...OMMMMSO....
                ...OMMMMSO....
                ....OMMMMSO...
                .....OMMMSO...
                .....OMMMMSO..
                ....OMMMMMMMOO
                ....OMMMMMAMAO
                ....OOOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 28,
            y = 43,
            rows = """
                .......MMMSO.
                ......MMMMMSO
                ......MMMMMSO
                ......MMMMMSO
                ......MMMMMSO
                .....MMMMMMSO
                .....OMMMMSO.
                .....OMMMMSO.
                .....OMMMMSO.
                ....OMMMMSO..
                ..OOMMMMMSO..
                ..OMMMMMMSO..
                ..OMMMMMSO...
                OOMMMMMMSO...
                OMMMMMAMAO...
                OOOOOOOOOO...
            """,
        )
        val tuck = PixelLayer(
            x = 34,
            y = 43,
            rows = """
                .MMMSO....
                MMMMMSO...
                MMMMMSO...
                MMMMMMSO..
                MMMMMMMSO.
                .OMMMMMSO.
                ..OMMMMMSO
                ..OMMMMMSO
                ..OMMMMMSO
                ..OMMMMSSO
                .OMMMMMMSO
                .OMMMMAMAO
                .OOOOOOOOO
            """,
        )
        val crouch = PixelLayer(
            x = 35,
            y = 50,
            rows = """
                ..MOO......
                .MMMSO.....
                MMMMMSO....
                MMMMMMSO...
                OMMMMMSO...
                OMMMMMMSO..
                .OMMMMMSO..
                ..OMMMMMMOO
                ..OMMMMAMAO
                ..OOOOOOOOO
            """,
        )
    }

    /** 앞다리(먼 쪽, 그림자 색) */
    private object FrontLegFar {
        val stand = PixelLayer(
            x = 33,
            y = 43,
            rows = """
                ..OOOOO...
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                ..OSSSSO..
                ..OSSSO...
                ..OSSSO...
                OOSSSSSOOO
                OSSSSSASAO
                OOOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 34,
            y = 43,
            rows = """
                .OOOOO........
                OSSSSSO.......
                OSSSSSO.......
                OSSSSSO.......
                OSSSSSSO......
                .OSSSSSO......
                .OSSSSSO......
                ..OSSSSSO.....
                ..OSSSSSO.....
                ...OSSSSSO....
                ...OSSSSSO....
                ....OSSSSSO...
                .....OSSSSO...
                .....OSSSSSO..
                ....OSSSSSSSOO
                ....OSSSSSASAO
                ....OOOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 28,
            y = 43,
            rows = """
                .......OOOOO.
                ......OSSSSSO
                ......OSSSSSO
                ......OSSSSSO
                ......OSSSSSO
                .....OSSSSSSO
                .....OSSSSSO.
                .....OSSSSSO.
                .....OSSSSSO.
                ....OSSSSSO..
                ..OOSSSSSSO..
                ..OSSSSSSSO..
                ..OSSSSSSO...
                OOSSSSSSSO...
                OSSSSSASAO...
                OOOOOOOOOO...
            """,
        )
        val tuck = PixelLayer(
            x = 34,
            y = 43,
            rows = """
                .OOOOO....
                OSSSSSO...
                OSSSSSO...
                OSSSSSSO..
                OSSSSSSSO.
                .OSSSSSSO.
                ..OSSSSSSO
                ..OSSSSSSO
                ..OSSSSSSO
                ..OSSSSSSO
                .OSSSSSSSO
                .OSSSSASAO
                .OOOOOOOOO
            """,
        )
        val crouch = PixelLayer(
            x = 35,
            y = 50,
            rows = """
                ..OOO......
                .OSSSO.....
                OSSSSSO....
                OSSSSSSO...
                OSSSSSSO...
                OSSSSSSSO..
                .OSSSSSSO..
                ..OSSSSSSOO
                ..OSSSSASAO
                ..OOOOOOOOO
            """,
        )
    }

    /** 뒷다리(가까운 쪽) */
    private object HindLegNear {
        val stand = PixelLayer(
            x = 15,
            y = 42,
            rows = """
                ...MSS....
                ..MMMMSS..
                .MMMMMSS..
                .OMMMMMSS.
                .OMMMMMSS.
                .OMMMMMSS.
                .OMMMMMSS.
                .OMMMMSS..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                .OMMMMSO..
                OMMMMMMMOO
                OMMMMMAMAO
                OOOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 16,
            y = 42,
            rows = """
                ..MSS.........
                .MMMMSS.......
                MMMMMSS.......
                OMMMMMSS......
                OMMMMMSS......
                OMMMMMMSS.....
                OMMMMMMSS.....
                .OMMMMMMSS....
                ..OMMMMMSS....
                ..OMMMMMSO....
                ...OMMMMMSO...
                ....OMMMMSO...
                ....OMMMMMSO..
                .....OMMMMSO..
                .....OMMMMSO..
                .....OMMMMMMOO
                .....OMMMMAMAO
                .....OOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 9,
            y = 42,
            rows = """
                .........MSS...
                ........MMMMSS.
                .......MMMMMSS.
                .......OMMMMMSS
                ......OMMMMMMSS
                ......OMMMMMMSS
                ......OMMMMMSS.
                ......OMMMMMSS.
                .....OMMMMMSO..
                ....OMMMMMMSO..
                ...OMMMMMMSO...
                ..OMMMMMMMSO...
                ..OMMMMMMSO....
                ..OMMMMMSO.....
                OOMMMMMMSO.....
                OMMMMMAMAO.....
                OOOOOOOOOO.....
            """,
        )
        val tuck = PixelLayer(
            x = 16,
            y = 42,
            rows = """
                ..MSS......
                .MMMMSS....
                MMMMMSS....
                OMMMMMSS...
                OMMMMMMSS..
                OMMMMMMMSS.
                OMMMMMMMMSS
                .OMMMMMMMSS
                ..OMMMMMMSS
                ..OMMMMMMSO
                ..OMMMMMMSO
                .OMMMMMMSO.
                .OMMMMAMAO.
                .OOOOOOOOO.
            """,
        )
        val crouch = PixelLayer(
            x = 15,
            y = 50,
            rows = """
                ..MMSS.....
                .MMMMSS....
                OMMMMMSS...
                OMMMMMMSS..
                OMMMMMMMSS.
                OMMMMMMMSO.
                .OMMMMMMMSO
                ..OMMMMMMSO
                ..OMMMMAMAO
                ..OOOOOOOOO
            """,
        )
    }

    /** 뒷다리(먼 쪽, 그림자 색) */
    private object HindLegFar {
        val stand = PixelLayer(
            x = 15,
            y = 42,
            rows = """
                ...OOO....
                ..OSSSOO..
                .OSSSSSO..
                .OSSSSSSO.
                .OSSSSSSO.
                .OSSSSSSO.
                .OSSSSSSO.
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                .OSSSSSO..
                OSSSSSSSOO
                OSSSSSASAO
                OOOOOOOOOO
            """,
        )
        val fwd = PixelLayer(
            x = 16,
            y = 42,
            rows = """
                ..OOO.........
                .OSSSOO.......
                OSSSSSO.......
                OSSSSSSO......
                OSSSSSSO......
                OSSSSSSSO.....
                OSSSSSSSO.....
                .OSSSSSSSO....
                ..OSSSSSSO....
                ..OSSSSSSO....
                ...OSSSSSSO...
                ....OSSSSSO...
                ....OSSSSSSO..
                .....OSSSSSO..
                .....OSSSSSO..
                .....OSSSSSSOO
                .....OSSSSASAO
                .....OOOOOOOOO
            """,
        )
        val back = PixelLayer(
            x = 9,
            y = 42,
            rows = """
                .........OOO...
                ........OSSSOO.
                .......OSSSSSO.
                .......OSSSSSSO
                ......OSSSSSSSO
                ......OSSSSSSSO
                ......OSSSSSSO.
                ......OSSSSSSO.
                .....OSSSSSSO..
                ....OSSSSSSSO..
                ...OSSSSSSSO...
                ..OSSSSSSSSO...
                ..OSSSSSSSO....
                ..OSSSSSSO.....
                OOSSSSSSSO.....
                OSSSSSASAO.....
                OOOOOOOOOO.....
            """,
        )
        val tuck = PixelLayer(
            x = 16,
            y = 42,
            rows = """
                ..OOO......
                .OSSSOO....
                OSSSSSO....
                OSSSSSSO...
                OSSSSSSSO..
                OSSSSSSSSO.
                OSSSSSSSSSO
                .OSSSSSSSSO
                ..OSSSSSSSO
                ..OSSSSSSSO
                ..OSSSSSSSO
                .OSSSSSSSO.
                .OSSSSASAO.
                .OOOOOOOOO.
            """,
        )
        val crouch = PixelLayer(
            x = 15,
            y = 50,
            rows = """
                ..OOOO.....
                .OSSSSO....
                OSSSSSSO...
                OSSSSSSSO..
                OSSSSSSSSO.
                OSSSSSSSSO.
                .OSSSSSSSSO
                ..OSSSSSSSO
                ..OSSSSASAO
                ..OOOOOOOOO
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
