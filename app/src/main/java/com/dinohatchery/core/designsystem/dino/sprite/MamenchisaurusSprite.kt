package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 마멘키사우루스 도트 스프라이트 — 명세 11-3.
 * 마멘키사우루스: 몸 길이의 절반쯤 되는 엄청 긴 목(디플로도쿠스보다 목이 더 길고 꼬리는 짧게). 얼룩(포인트1).
 * 높은 나뭇잎을 바라보는 모습: 목을 오른쪽 위 대각선으로 길게 뻗고 머리를 들어 위를 본다.
 * 디플로도쿠스(수평 목·긴 꼬리)와 브라키오사우루스(세로로 선 목·긴 앞다리)와 실루엣이 겹치지 않게 대각선 목으로 그렸다.
 * 색: 메인 #D9A35C / 배 #FBEBD0 / 포인트1 #8E5A28 (포인트2 없음). 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194).
 * 다리는 공유 레이어(SauropodLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object MamenchisaurusSprite : DinoSprite {
    override val speciesId: String = "mamenchisaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFFD9A35C, belly = 0xFFFBEBD0, accent1 = 0xFF8E5A28, accent2 = null)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 44, y = 2, size = 18)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 15,
            y = 6,
            rows = """
                ..................................OOOOOO.....
                .................................OWWWOMMO....
                .................................OWPWOMMMOOO.
                .................................OWPPOMMMMMMO
                .................................OOOOMMMMMOSO
                .................................OMMMMOMOOSO.
                ................................OMMMMMMOSSOO.
                ................................OMMBBBSSOO...
                ...............................OMMBBBOOO.....
                ...............................OMMBBO........
                ..............................OMMBBO.........
                .............................OAAMBBO.........
                ............................OMAMBBO..........
                ............................OMMMBBO..........
                ...........................OMMMBBO...........
                ..........................OMMMMBBO...........
                ..........................OMMMBBO............
                .........................OAMMBBBO............
                ........................OMMMMBBO.............
                .......................OMMMMBBO..............
                ......................OMMMMMBBO..............
                ......................OMMMMBBO...............
                .....................OMMMMBBBO...............
                ....................OAMMMMBBO................
                ...................OMMMMMBBO.................
                ..................OMMMMMBBBO.................
                .................OMMMMMBBBO..................
                ................OMMMMMMBBO...................
                ...............OMMMMMMBBO....................
                ......OOOOOOOOOMAAMMMBBBO....................
                ....OOMMMMAAMMMMAMMMBBBO.....................
                ..OOAAMMMMAMMMMMMMMBBBO......................
                .OMMAMMMMMMMMMMMMMMBBO.......................
                .OMMMMMMMMMMMMMMMMBBO........................
                OMMMMMMMMMMMMMMMMBBBO........................
                OMMMMMMAAMMMMMMMMBBO.........................
                OMMMMMMAMMMMMMMMMBO..........................
                OMMMMMMMMMMMMMMMMBO..........................
                OBMMMMMMMMMMMMMMMBO..........................
                OBBMMMMMMMMMMMMBBO...........................
                .OBBBMMMMMMMMBBBBO...........................
                ..OBBBBBBBBBBBBOO............................
                ...OOBBBBBBBBOO..............................
                .....OOOOOOOO................................
            """,
        )
        val slide = PixelLayer(
            x = 15,
            y = 29,
            rows = """
                ...................................OOOOOO.....
                ..................................OWWWOMMO....
                ..................................OWPWOMMMOO..
                ..................................OWPPOMMMMMOO
                ..................................OOOOMMMMMOMO
                .................................OMMMMMOMOOSSO
                ................................OMMMMMMMOSSOO.
                ..............................OOMMMBBBBSSOO...
                .............................OMMMMBBBOOOO.....
                ...........................OOMMMMBBBO.........
                .........................OOMAMMMBBBO..........
                .......................OOMMMMMBBBBO...........
                ....................OOOMMMMMMBBBOO............
                .................OOOMMAMMMMMBBBO..............
                ..............OOOMMMMMMMMMBBBBO...............
                ............OOMMMMMMMMMMMBBBOO................
                .....OOOOOOOMMMMAAMMMMMBBBBO..................
                ...OOMMMMMAMMMMMAMMMMMBBBOO...................
                ..OMAMMMMMMMMMMMMMMMBBBBO.....................
                .OMMMMMMMMMMMMMMMMBBBBOO......................
                OMMMMMMAAMMMMMMMMBBBOO........................
                OMMMMMMAMMMMMMMMBBBO..........................
                OMMMMMMMMMMMMMMMBBO...........................
                OBBMMMMMMMMMMMBBBO............................
                OBBBBBBBBBBBBBBBO.............................
                .OOBBBBBBBBBBBOO..............................
                ...OOOOOOOOOOO................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 3,
            y = 38,
            rows = """
                ...........OOOOO..
                .........OOMMMMMM.
                OOOO...OOMMMMMMMMM
                OMMMOOOMMMMMMMMMMM
                OSMMMMMMMMMMMMMMMM
                .OSSMMMMMMMMMMMMMM
                ..OOSSMMMMMMMMMMMM
                ....OOSSSSSSSSSMM.
                ......OOOOOOOOOM..
            """,
        )
        val up = PixelLayer(
            x = 4,
            y = 33,
            rows = """
                OO...............
                OMO..............
                OMMOO............
                OSMMMOO..........
                .OMMMMMOOOOOOOO..
                .OSMMMMMMMMMMMMM.
                ..OSMMMMMMMMMMMMM
                ...OSMMMMMMMMMMMM
                ....OSMMMMMMMMMMM
                .....OSSMMMMMMMMM
                ......OOSSMMMMMMM
                ........OOSSSMMM.
                ..........OOOMM..
            """,
        )
        val slide = PixelLayer(
            x = 2,
            y = 46,
            rows = """
                ............OOOOO..
                ..........OOMMMMMO.
                ........OOMMMMMMMMM
                OOOOOOOOMMMMMMMMMMM
                OSMMMMMMMMMMMMMMMMM
                .OSSMMMMMMMMMMMMMMM
                ..OOSSMMMMMMMMMMMMM
                ....OOSSSSSSSSSSSM.
                ......OOOOOOOOOOO..
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontStandFar, dx = -8),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindStandFar, dx = 2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindStandNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontStandNear, dx = -10),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontStandFar, dx = -8),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindStandFar, dx = 2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindStandNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontStandNear, dx = -10),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontBackFar, dx = -8),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindFwdFar, dx = 2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindBackNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontFwdNear, dx = -10),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontFwdFar, dx = -8),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindBackFar, dx = 2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindFwdNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontBackNear, dx = -10),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontTuckFar, dx = -8, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindTuckFar, dx = 2, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindTuckNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontTuckNear, dx = -10),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.FRONT_LEG_FAR, SauropodLegs.frontCrouchFar, dx = -8),
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, SauropodLegs.hindCrouchFar, dx = 2),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, SauropodLegs.hindCrouchNear),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, SauropodLegs.frontCrouchNear, dx = -10),
        ),
    )
}
