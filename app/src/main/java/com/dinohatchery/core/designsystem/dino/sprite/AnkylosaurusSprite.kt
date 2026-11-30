package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 안킬로사우루스 도트 스프라이트 — 명세 11-3.
 * 안킬로사우루스: 넓고 납작한 몸 + 등 전체 갑옷(포인트1, 둥근 판을 줄지어) + 꼬리 끝 곤봉(포인트2) + 머리 뒤쪽 작은 뿔.
 * 느리지만 단단함: 꼬리 곤봉을 살짝 든 자세.
 * 색: 메인 #5F7366 / 배 #DCE5DE / 포인트1 #D8B26A / 포인트2 #C99A4F. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(ShortQuadLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object AnkylosaurusSprite : DinoSprite {
    override val speciesId: String = "ankylosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF5F7366, belly = 0xFFDCE5DE, accent1 = 0xFFD8B26A, accent2 = 0xFFC99A4F)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 41, y = 38, size = 18)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 12,
            y = 39,
            rows = """
                ..........OOOOOOOOOOO.......................
                .....OOOOOOAAAOOAAAOOOOOO...................
                ....OOAAAOOAAAOOAAAOOAAAOOO.OO..............
                OOOOOOAAAOOOOOOOOOOOOOAAOOOOOOOO............
                OAAAOOOOOAAAOOAAAOOAAAOOOOAAAOMMOOOOOOOO....
                OAAAOOOMOAAAOOAAAOOAAAOMOOOAAOMMMOWWWOMMO...
                OOOOAAAOOAAAOOAAAOOAAAOOAAAOOOMMMOWPWOMMMO..
                OMMOAAAOMOOOMMOOOMMOOOMOAAAOMMMMMOWPPOMMMMO.
                OBOOAAAOOOMMMMOOMMMMOOMOAAAOMMMMMMOOOMMMMMMO
                OBOOOOOMOOMMMMOOMMMMOOMMOOOMMMMMMMMMMMMMMMMO
                .OOBBBMMOMMMMMOMMMMMOMMMMBBBBBBBBBMMMOMMMMMO
                ..OOBBBBBBMMMMMMMMMMMBBBBBBBBBBBBBSSSSOOOOOO
                ....OOBBBBBBBBBBBBBBBBBBBOOOOOOOOOOOOOOOOOO.
                ......OOOOBBBBBBBBBBBOOOO...................
                ..........OOOOOOOOOOO.......................
            """,
        )
        val slide = PixelLayer(
            x = 12,
            y = 46,
            rows = """
                .....OOOOOOOOOOOOOOOOOOOO...OO..............
                ....OOAAAOOAAAOOAAAOOAAAOOO..OOO............
                OOOOOOAAAOOAAAOOAAAOOAAAOOOOOOMMOOOOOOOO....
                OAAAOOOOOOOOOOOOOOOOOOOOOOAAAOMMMOWWWOMMO...
                OAAAOOOMOAAAOOAAAOOAAAOMOOOAAOMMMOWPWOMMMO..
                OOOOAAAOOAAAOOAAAOOAAAOOAAAOOOMMMOWPPOMMMMO.
                OBOOAAAOOOAAOOOOAOOAOOOOAAAOMMMMMMOOOMMMMMMO
                OOOOAAAOOOOOMMOOOMMOOOMOAAAOMMMMMMMMMMMMMMMO
                ..OOOOOBOBBBBBOBBBBBOBBBOOOBBBBBBBMMMOMMMMMO
                ....OOOBBBBBBBBBBBBBBBBBOBBBBBBBBBSSSSOOOOOO
                .......OOOOOOOOOOOOOOOOO.OOOOOOOOOOOOOOOOOO.
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 36,
            rows = """
                ..OOO............
                OOCCCOO..........
                OCCCCCO..........
                OCCCCCO..........
                OCCCCCO..........
                OOCCCOOO.........
                ..OOOMMMO..OOO...
                ....OMMMMOOMMMO..
                ....OSMMMMMMMMMM.
                .....OMMMMMMMMMMM
                .....OSMMMMMMMMMM
                ......OSMMMMMMMMM
                .......OSSSMMMSM.
                ........OOOSSSO..
                ...........OOO...
            """,
        )
        val up = PixelLayer(
            x = 2,
            y = 30,
            rows = """
                ..OOO...........
                OOCCCOO.........
                OCCCCCO.........
                OCCCCCO.........
                OCCCCCO.........
                OOCCCOO.........
                ..OOOMMO........
                ...OMMMO........
                ...OSMMO........
                ....OMMMO.......
                ....OMMMMO......
                ....OMMMMMOOO...
                ....OSMMMMMMMO..
                .....OMMMMMMMMM.
                .....OSMMMMMMMMM
                ......OMMMMMMMMM
                ......OSMMMMMMMM
                .......OSSMMMMM.
                ........OOSSSM..
                ..........OOO...
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 44,
            rows = """
                ..OOO............
                OOCCCOO..........
                OCCCCCO..........
                OCCCCCCO...OOO...
                OCCCCCOMOOOMMMO..
                OOCCCOOMMMMMMMMM.
                ..OOOMMMMMMMMMMMM
                ....OSMMMMMMMMMMM
                .....OSSMMMMMMMMM
                ......OOSSSMMMSM.
                ........OOOSSSO..
                ...........OOO...
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontStandFar, dx = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontStandNear, dx = -5),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontStandFar, dx = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontStandNear, dx = -5),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontBackFar, dx = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindFwdFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindBackNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontFwdNear, dx = -5),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontFwdFar, dx = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindBackFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindFwdNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontBackNear, dx = -5),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontTuckFar, dx = -1, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindTuckFar, dx = 6, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindTuckNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontTuckNear, dx = -5),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, ShortQuadLegs.frontCrouchFar, dx = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindCrouchFar, dx = 6),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindCrouchNear, dx = 2),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, ShortQuadLegs.frontCrouchNear, dx = -5),
        ),
    )
}
