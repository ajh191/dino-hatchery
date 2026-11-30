package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 스테고사우루스 도트 스프라이트 — 명세 11-3.
 * 스테고사우루스: 등에 두 줄로 엇갈려 솟은 큰 오각형 골판(포인트1) + 꼬리 끝 가시 4개(포인트2).
 * 뒷다리가 앞다리보다 길어 등이 둥글게 솟고, 머리는 아주 작다. 수줍은 덩치(살짝 미소).
 * 색: 메인 #4FB3A5 / 배 #E2F5EF / 포인트1 #F29A4A / 포인트2 #FFF4E0. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리·꼬리 바탕은 공유 레이어(PlatedQuadLegs, PlatedTail, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object StegosaurusSprite : DinoSprite {
    override val speciesId: String = "stegosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF4FB3A5, belly = 0xFFE2F5EF, accent1 = 0xFFF29A4A, accent2 = 0xFFFFF4E0)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 42, y = 38, size = 20)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 14,
            y = 18,
            rows = """
                ...........OOO...............................
                ...........OAO...............................
                ..........OAAAO..............................
                .........OAAAAAOOO...........................
                ......OOOOAAAAAAOAO..........................
                ......OAOAAAAAAAAOO.OOO......................
                .....OAOAAAAAAAAAOAOAAAO.....................
                ....OAAAOAAAAAAAAOAOAAAAO....................
                ....OAAAOAAAAAAAAOOAAAAAAO...................
                ...OOAAAOAAAAAAAAOAAAAAAAAO..................
                ..OAOAAAOAAAAAAAAOAAAAAAAAO..................
                .OAAAOAAOAAAAAAAAOAAAAAAAAO..................
                OAAAAAOAOAAAAAAAAOOAAAAAAOAO.................
                OAAAAAAOOAAAAAAAOAOAAAAAAOAAO................
                OAAAAAAOAOAAAAAAOAOAAAAAAOAAO................
                OAAAAAAOAOAAAAAAOAOAAAAAAOAO.................
                OAAAAAAOAOOOOOOOOOOAAAAAAOAO.................
                OAAAAAAOOOOMMMMMMMOOOOOOOOAO.................
                OAAAAAOMMMMMMMMMMMMMMMOAAAAO.................
                .OAAAAOMMMMMMMMMMMMMMMOOOOOO.................
                .OOOOOOMMMMMMMMMMMMMMMMMMMMMO................
                ...OMMMMMMMMMMMMMMMMMMMMMMMMO................
                ...OMMMMMMMMMMMMMMMMMMMMMMMMMO...............
                ...OMMMMMMMMMMMMMMMMMMMMMMMMMMO..............
                ...OSMMMMMMMMMMMMMMMMMMMMMMMMMMO.............
                ....OMMMMMMMMMMMMMMMMMMMMMMMMMMMOO...........
                ....OSMMMMMMMMMMMMMMMMMMMMMMMMMMMMOOOOO......
                .....OSMBBMMMMMMMMMMMMMMMMMMMMMMMMOWWWOOO....
                ......OSBBBBBMMMMMMMMMMBBBMMMMMMMMOWPWOMMO...
                .......OBBBBBBBBBBBBBBBBBBBBBBBBMMOWPPOMMMO..
                ........OOBBBBBBBBBBBBBBBBBBBBBBBMMOOOMMMMMOO
                ..........OOOBBBBBBBBBBOOOBBBBBBBMMMMMOMMMMMO
                .............OOOOOOOOOO...OOOOOOBSSSMMMOOOOOO
                ................................OOOOSSSOOSSOO
                ....................................OOO..OO..
            """,
        )
        val slide = PixelLayer(
            x = 14,
            y = 35,
            rows = """
                ...........OOO...............................
                ..........OAAAO..............................
                .........OAAAAAOOO...........................
                ......OOOAAAAAAAOAO.OOO......................
                .....OAAOAAAAAAAAOAOAAAOO....................
                ....OAAAOAAAAAAAAOOAAAAAAO...................
                ...OOAAAOAAAAAAAAOOAAAAAAO...................
                ..OAOOAAAOAAAAAAOAOAAAAAAOOO.................
                .OAAAAOAAOAAAAAAOAOAAAAAAOAO.................
                OAAAAAAOAOAAAAAAOAOAAAAAAOAO.................
                OAAAAAAOAOAAAAAAOAOAAAAAAOAO.................
                .OAAAAOAAOOOOOOOOOOOAAAAOAAOO................
                .OAAAAOOOOOMMMMMMMMOOOOOOAOMMOOO.............
                .OAAAAOMMMMMMMMMMMMMMMMOOOOMMMMMOOOOOOO......
                .OOOOOOMMMMMMMMMMMMMMMMMMMMMMMMMMMOWWWOOO....
                ...OMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMOWPWOMMO...
                ...OSMMMBMMMMMMMMMMMMMMMMMMMMMMMMMOWPPOMMMO..
                ....OSSMBBBBMMMMMMMMMMMBBBMMMBBBBMMOOOMMMMMOO
                .....OOSBBBBBBBBBBBBBBBBBBBBBBBBBMMMMMOMMMMMO
                .......OOBBBBBBBBBBBBBBBBBBBBBBBBSSSMMMOOOOOO
                .........OOOBBBBBBBBBBBOOOBBBOOOOOOOSSSOOSSOO
                ............OOOOOOOOOOO...OOO.......OOO..OO..
            """,
        )
    }

    /** 꼬리 끝 가시 4개 — 공유 꼬리 바탕(PlatedTail) 위 같은 TAIL 칸에 얹는다 */
    private object Spikes {
        val normal = PixelLayer(
            x = 0,
            y = 24,
            rows = """
                ........O.......O
                ........O.......O
                ........O......OO
                ........OO.....OO
                ........OO....OCO
                ........OCO...OCO
                ..OO....OCO..OCCO
                ..OCO...OCO..OCCO
                ...OO...OCCO.OCCO
                ...OCO..OCCOOCCCO
                ...OCCOOOOOOOOOOO
                OO.OOOOO.........
                .OOO.............
                .OOOOO...........
            """,
        )
        val up = PixelLayer(
            x = 2,
            y = 18,
            rows = """
                ........O.......O
                ........O.......O
                ........O......OO
                ........OO.....OO
                ........OO....OCO
                ........OCO...OCO
                ..OO....OCO..OCCO
                ..OCO...OCO..OCCO
                ...OO...OCCO.OCCO
                ...OCO..OCCOOCCCO
                ...OCCOOOOOOOOOOO
                OO.OOOOO.........
                .OOO.............
                .OOOOO...........
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 38,
            rows = """
                ......O......O
                ......O......O
                ......OO....OO
                ......OO...OCO
                .O....OCO..OCO
                .OO...OCO.OCCO
                ..OOO.OCCOCCCO
                ..OCCOOOOOOOOO
                OOOOOOO.......
                OOOOO.........
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontStandFar, dx = 2),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 2),
            LayerPlacement(DinoLayerSlot.TAIL, Spikes.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontStandNear, dx = -2),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontStandFar, dx = 2),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 2, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Spikes.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontStandNear, dx = -2),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontBackFar, dx = 2),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindFwdFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 2),
            LayerPlacement(DinoLayerSlot.TAIL, Spikes.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindBackNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontFwdNear, dx = -2),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontFwdFar, dx = 2),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindBackFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.normal, dx = 2, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Spikes.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindFwdNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontBackNear, dx = -2),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontTuckFar, dx = 2, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindTuckFar, dx = 6, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.up, dx = 2),
            LayerPlacement(DinoLayerSlot.TAIL, Spikes.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindTuckNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontTuckNear, dx = -2),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, PlatedQuadLegs.frontCrouchFar, dx = 2),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, PlatedQuadLegs.hindCrouchFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, PlatedTail.slide, dx = 2),
            LayerPlacement(DinoLayerSlot.TAIL, Spikes.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, PlatedQuadLegs.hindCrouchNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, PlatedQuadLegs.frontCrouchNear, dx = -2),
        ),
    )
}
