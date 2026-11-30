package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 켄트로사우루스 도트 스프라이트 — 명세 11-3.
 * 켄트로사우루스: 앞쪽(목·어깨)은 작은 판, 뒤쪽(허리·꼬리)은 길고 뾰족한 가시, 어깨 옆 긴 가시 1쌍.
 * 스테고사우루스보다 몸이 작고 낮으며, 가시가 꼬리 끝까지 빗처럼 줄지어 있다(둘이 헷갈리지 않게 가시를 과장).
 * 어깨 가시는 뒤아래로 길게 뻗어 배 아래로 튀어나오게 그렸다(실루엣에서 바로 보이게).
 * 색: 메인 #D8954F / 배 #FBE9D4 / 포인트1 #F4E6C8 (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리·꼬리 바탕은 공유 레이어(PlatedQuadLegs, PlatedTail, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object KentrosaurusSprite : DinoSprite {
    override val speciesId: String = "kentrosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFD8954F, belly = 0xFFFBE9D4, accent1 = 0xFFF4E6C8, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 43, y = 41, size = 18)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 18,
            y = 25,
            rows = """
                .......O.................................
                .......O.................................
                .......O.................................
                .......OO.....O..........................
                O......OO.....O..........................
                O......OO.....O..........................
                O......OAO....OO.........................
                OO.....OAO....OO.........................
                OO.....OAO...OAO.........................
                OAO....OAAO..OAAO........................
                OAO....OAAO..OAAOOOO.....................
                OAAO...OAAO..OAAOAAAO....................
                OAAO...OAAAO.OAAAOAAAOO..................
                OAAO...OAAAO.OAAAOAAAOAO.................
                .OAAO..OAAAO.OAAAOAAAOAAO................
                .OAAO..OAAAAOOAAAAOAAOAAAO...............
                .OAAAOOOOOOOOOOOOOOAAOAAAOOO.............
                .OAAAOMMMMMMMMMMOOOOOOAAOOAAO............
                .OAAAAOMMMMMMMMMMMMMMOAAOAAAAO...........
                .OOOOOOMMMMMMMMMMMMMMOOOOAAAAO...........
                ...OMMMMMMMMMMMMMMMMMMMMMOAAO............
                ...OMMMMMMMMMMMMMMMMMMMMMOOOOOOOOOO......
                ...OSMMMMMMMMMMMMMMMMMMMMMMMMMOWWWOOO....
                ....OSMMMMMMMMMMMMMMMMMMMMMMMMOWPWOMMO...
                .....OSSBBBMMMMMMMMMBMMMMMMMMMOWPPOMMO...
                ......OOBBBBBBBBBBBBBBBBBBBMMMMOOOMMMMOO.
                ........OOOBBBBBBBBBOBBBBBBBBBBMMMOMMMMMO
                ...........OOOOOOOOO.OOOOOOBBBBSMMMOOOOOO
                ...........................OOOOOSSSOOOOO.
                ................................OOO......
            """,
        )
        val slide = PixelLayer(
            x = 16,
            y = 37,
            rows = """
                .......O...................................
                .......O......O............................
                .......OO.....O............................
                O......OAO....OO...........................
                OO.....OAO....OAO..........................
                .OO....OAAO...OAO...OO.....................
                .OO....OAAO...OAAO.OAAO....................
                .OAO....OAAO..OAAOOAAAAOOO.................
                .OAAO...OAAAO.OAAAOAAAAOAAO................
                .OAAAO..OAAAOOOAAAOAAAAOAAAOOO.............
                .OAAAOOOOOOOOOOOOOOOAAOAAAAOAAO............
                ..OAAAOMMMMMMMMMMMMOOOOOAAOOAAO............
                ..OOOOOOMMMMMMMMMMMMMMMOOOOOAAOO.OOOO......
                ...OMMMMMMMMMMMMMMMMMMMMMMMOOOOMOWWWOOO....
                ...OMMMMMMMMMMMMMMMMMMMMMMMMMMMMOWPWOMMO...
                ...OSSMMMMMMMMMMMMMMMMMMMMMMMMMMOWPPOMMO...
                ....OOSSMBBMMMMMMMMMMMBMMMMMMMMMMOOOMMMMOO.
                ......OOSBBBBBBBBBBBBBBBBBBBBBBBMMMMOMMMMMO
                ........OOOBBBBBBBBBBBOBBBBBBBBBSSMMMOOOOOO
                ...........OOOOOOOOOOO.OOOOOOOOOOOSSSOOOOO.
                ..................................OOO......
            """,
        )
    }

    /** 꼬리 가시 — 공유 꼬리 바탕(PlatedTail) 위 같은 TAIL 칸에 얹는다 */
    private object TailSpikes {
        val normal = PixelLayer(
            x = 0,
            y = 29,
            rows = """
                O...............
                .O.....O........
                .OOO....O.......
                ..OAO...OO......
                ..OAAO...OO.....
                ...OAAOO..OOO...
                ...OOOOOO.OAAO..
                ......OAAO.OAAO.
                .......OAAOOAAAO
                .......OOOOOOOOO
            """,
        )
        val up = PixelLayer(
            x = 4,
            y = 26,
            rows = """
                O............
                .OO..........
                .OAO.........
                .OAAOO.......
                ..OAAOO......
                ..OOOOOO.....
                ....OAAOOO...
                .....OAAOAO..
                .....OOOOOAO.
                .........OAAO
                .........OOOO
            """,
        )
        val slide = PixelLayer(
            x = 2,
            y = 43,
            rows = """
                O........O.....
                .OO..O....OO...
                .OAO.OOO..OAO..
                .OAAO.OAO.OAAO.
                .OOOOOOAAO.OAAO
                ......OOOOOOOOO
            """,
        )
    }

    /** 어깨 가시(가까운 쪽) — 앞다리 위에 그린다(FRONT_LEG_NEAR 칸, 다리 다음) */
    private object Shoulder {
        val stand = PixelLayer(
            x = 29,
            y = 46,
            rows = """
                ...........OO
                .........OOAO
                ........OAAAO
                ......OOAAAAO
                ....OOAAAOOOO
                ..OOAOOOO....
                OOOOO........
                OO...........
            """,
        )
        val slide = PixelLayer(
            x = 26,
            y = 50,
            rows = """
                ..............OO
                ...........OOOAO
                .........OOAAAAO
                .......OOAAAAAAO
                .....OOAAOOOOOOO
                ..OOOOOOO.......
                OO..............
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontStandFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 3),
            LayerPlacement(DinoLayerSlot.TAIL, TailSpikes.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindStandNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontStandNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Shoulder.stand),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontStandFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 3, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, TailSpikes.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindStandNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontStandNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Shoulder.stand, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontBackFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindFwdFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 3),
            LayerPlacement(DinoLayerSlot.TAIL, TailSpikes.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindBackNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontFwdNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Shoulder.stand),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontFwdFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindBackFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 3, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, TailSpikes.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindFwdNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontBackNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Shoulder.stand, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontTuckFar, dx = 1, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindTuckFar, dx = 6, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.up, dx = 3),
            LayerPlacement(DinoLayerSlot.TAIL, TailSpikes.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindTuckNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontTuckNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Shoulder.stand),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontCrouchFar, dx = 1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindCrouchFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.slide, dx = 3),
            LayerPlacement(DinoLayerSlot.TAIL, TailSpikes.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindCrouchNear, dx = 3),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontCrouchNear, dx = -2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Shoulder.slide),
        ),
    )
}
