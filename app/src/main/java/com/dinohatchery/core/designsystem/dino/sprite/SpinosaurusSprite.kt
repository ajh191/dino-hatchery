package com.dinohatchery.core.designsystem.dino.sprite

import com.dinohatchery.core.designsystem.dino.DinoLayerSlot
import com.dinohatchery.core.designsystem.dino.DinoPalette
import com.dinohatchery.core.designsystem.dino.DinoPose
import com.dinohatchery.core.designsystem.dino.DinoSprite
import com.dinohatchery.core.designsystem.dino.LayerPlacement
import com.dinohatchery.core.designsystem.dino.PixelLayer
import com.dinohatchery.core.designsystem.dino.ProfileCrop

/**
 * 스피노사우루스 도트 스프라이트 — 명세 11-3.
 * 스피노사우루스: 등의 큰 돛(2단 색 띠 #F28C38 / #E5533D, 경계에 체크무늬 디더링 — 전설 등급이라 허용) + 악어처럼 길고 좁은 주둥이 + 지느러미처럼 납작한 꼬리.
 * 짧은 뒷다리(짧은 네 발 다리의 뒷다리를 같이 씀), 물가에 선 자세. 수영 선수: IDLE 은 입에 작은 물고기(배 색)를 문 모습.
 * 색: 메인 #3E9C9A / 배 #E1F4F2 / 포인트1 #F28C38 / 포인트2 #E5533D. 외곽선·그림자는 [DinoPalette] 가 메인 색에서 계산한다.
 * 얼굴은 공통 규칙(눈 3×3 + 눈동자 2×2 + 반짝이, 미소선, D-190), 볼터치 없음(D-194). 이빨은 미소선 아래 1픽셀 2개(무섭지 않게).
 * 다리는 공유 레이어(ShortQuadLegs, SharedSpriteLayers.kt)를 쓴다(D-195).
 *
 * 격자 문자: '.' 투명, O 외곽선, M 메인, S 그림자, B 배, A 포인트1, C 포인트2, W 눈 흰자, P 눈동자, K 볼터치.
 * 격자는 손으로 고쳐도 되는 정본이다(D-193). 고친 뒤 DinoSpritesTest 로 도트 규칙을 확인한다.
 */
internal object SpinosaurusSprite : DinoSprite {
    override val speciesId: String = "spinosaurus"

    override val palette: DinoPalette = DinoPalette(main = 0xFF3E9C9A, belly = 0xFFE1F4F2, accent1 = 0xFFF28C38, accent2 = 0xFFE5533D)

    /** 프로필 얼굴 (FN-SYS-006). */
    override val profileCrop: ProfileCrop = ProfileCrop(x = 34, y = 20, size = 28)

    /** 몸통+머리 (stand: 서기·달리기·점프, slide: 낮춘 자세) */
    private object BodyHead {
        val stand = PixelLayer(
            x = 13,
            y = 22,
            rows = """
                ......OOOOOOOOO..............................
                .....OCCCCOCCCCO.............................
                ....OCCCCCOCCCCCO............................
                ...OOCCCCCOCCCCCOO...........................
                ..OCOCCCCCOCCCCCOCO..........................
                .OCCOCCCCCOCCCCCOCCO.........................
                .OACOCACACOCACACOCAO.........................
                OACAOACACAOACACAOACAO...OOOOOO...............
                OAAAOAAAAAOAAAAAOAAAO..OWWWOMMO..............
                OAAAOAAAAAOAAAAAOAAAO..OWPWOMMMOO............
                OAAAOAAAAAOAAAAAOAAAAOOOWPPOMMMMMOOOO........
                OAAAOAAAAAOAAAAAOAAAAOMMOOOMMMOMMMMMMOOOO....
                OAAAOAAAAAOAAAAAOAAAAOMMMMMMMMMOOOOOOMMMMOOO.
                OAAAOAAAAAOAAAAAOAAAAOMMMBBBBMMMMMWMMOOOOOOMO
                OAAAOAAAAAOAAAAAOAAAOMMMBBBBBBSSSSSSSWSSSSSSO
                OAAAOAAAAAOOOOOAOAAOMMMBBBBOOOOOOOOOOOOOOOOO.
                OAAAOAOOOOOMMMMOOOOMMMBBBBO..................
                OAAAOOMMMMMMMMMMMMMMMMBBBBO..................
                OAOOMMMMMMMMMMMMMMMMMBBBBO...................
                OOMMMMMMMMMMMMMMMMMMBBBBO....................
                OMMMMMMMMMMMMMMMMMMBBBBBO....................
                OMMMMMMMMMMMMMMMMMBBBBBO.....................
                OMMMMMMMMMMMMMMMBBBBBBO......................
                OSMMMMMMMMMMMMBBBBBBBO.......................
                .OBBBMMMMBBBBBBBBBBOO........................
                ..OOBBBBBBBBBBBBBOO..........................
                ....OOOOBBBBOOOOO............................
                ........OOOO.................................
            """,
        )
        val slide = PixelLayer(
            x = 13,
            y = 36,
            rows = """
                ......OOOOOOOOO...............................
                ....OOCCCCOCCCCOO.............................
                ..OOOCCCCCOCCCCCOOO...........................
                .OCAOACACAOACACAOACO..........................
                OCACOCACACOCACACOCACO.........................
                OAAAOAAAAAOAAAAAOAAAO.........................
                OAAAOAAAAAOAAAAAOAAAAO...OOOOOO...............
                OAAAOAAAAAOAAAAAOAAAAO..OWWWOMMO..............
                OAAAOAAAAAOAAAAAOAAAAAOOOWPWOMMMOO............
                OAAAOAAAAAOOOAAAOAAAAOSMOWPPOMMMMMOOOO........
                OAAAOAOOOOOMMOOOOOOOOOOMMOOOMMMOMMMMMMOOOO....
                OAAOOOMMMMMMMMMMMMMMMMMMMMMMMMMMOOOOOOMMMMOOO.
                OAOMMMMMMMMMMMMMMMMMMMMMBBBBBBMMMMMWMMOOOOOOMO
                OOMMMMMMMMMMMMMMMMMMBBBBBBBBBBBSSSSSSSWSSSSSSO
                OMMMMMMMMMMMMMMMMMMBBBBBBBOOOOOOOOOOOOOOOOOOO.
                OMMMMMMMMMMMMMMMMMBBBBBOOO....................
                OMMMMMMMMMMMMMMMMBBBBBO.......................
                OBSMMMMMMMMMMMBBBBBBBO........................
                .OOBBBBMMBBBBBBBBBBBO.........................
                ...OOBBBBBBBBBBBBOOO..........................
                .....OOOOOBBOOOOO.............................
                ..........OO..................................
            """,
        )
    }

    /** 꼬리 */
    private object Tail {
        val normal = PixelLayer(
            x = 1,
            y = 36,
            rows = """
                ....OOOO.......
                ..OOMMMMOOO....
                .OMMMMMMMMMOOM.
                .OMMMMMMMMMMMMM
                OMMMMMMMMMMMMMM
                OSMMMMMMMMMMMMM
                .OSMMMMMMMMMMMM
                ..OSMMMMMMMMMMM
                ...OSSMMMMMMMMM
                ....OOSSSSSMMMM
                ......OOOOOSSSS
                ...........OOOO
            """,
        )
        val up = PixelLayer(
            x = 3,
            y = 29,
            rows = """
                .OOO.........
                .OMMO........
                OMMMMO.......
                OSMMMMO......
                .OSMMMMO.....
                ..OMMMMMO....
                ..OSMMMMMO...
                ...OMMMMMMO..
                ...OSMMMMMMM.
                ....OMMMMMMMM
                ....OSMMMMMMM
                .....OMMMMMMM
                .....OSSMMMMM
                ......OOSMMMM
                ........OSSMM
                .........OOSM
                ...........OM
            """,
        )
        val slide = PixelLayer(
            x = 1,
            y = 45,
            rows = """
                ...OOOOOOO.....
                ..OMMMMMMMOOO..
                .OMMMMMMMMMMMMM
                .OMMMMMMMMMMMMM
                OMMMMMMMMMMMMMM
                OSMMMMMMMMMMMMM
                .OSMMMMMMMMMMMM
                ..OSSMMMMMMMMMM
                ...OOSMMMMMMMMM
                .....OSSSSSSSSS
                ......OOOOOOOOO
            """,
        )
    }

    /** 앞다리(팔·손가락) */
    private object Arm {
        val idleA = PixelLayer(
            x = 32,
            y = 43,
            rows = """
                MMMO....
                MMMMO...
                OMMMMO..
                .OMMMMOO
                ..OOMMO.
                ....OOOO
                ......O.
            """,
        )
        val idleB = PixelLayer(
            x = 32,
            y = 43,
            rows = """
                MMMO....
                MMMMO...
                OMMMMOOO
                .OOOMMO.
                ....OOOO
                ......O.
            """,
        )
        val run = PixelLayer(
            x = 32,
            y = 43,
            rows = """
                MMMMO....
                MMMMMOOOO
                OMMMMMMO.
                .OOOOOOOO
                .......O.
            """,
        )
        val jump = PixelLayer(
            x = 32,
            y = 40,
            rows = """
                ....MMMOO
                .MMMMMMO.
                MMMMMMOOO
                MMMMOO.O.
                MMOO.....
            """,
        )
        val slide = PixelLayer(
            x = 33,
            y = 50,
            rows = """
                MMMM....
                MMMMO...
                MMMMMOOO
                .OOOMMO.
                ....OOOO
                ......O.
            """,
        )
    }

    /** 입에 문 작은 물고기 (IDLE 만, FRONT_LEG_NEAR 칸) */
    private object Fish {
        val a = PixelLayer(
            x = 45,
            y = 38,
            rows = """
                OOO..OOOOOOO
                OBBO.OBBBBBO
                OBBOOBBBBPBO
                OOO..OBBBBBO
                .....OOOOOOO
            """,
        )
        val b = PixelLayer(
            x = 45,
            y = 38,
            rows = """
                OOO..OOOOOOO
                OBBO.OBBBBBO
                OBBOOBBBBPBO
                OOO..OBBBBBO
                .....OOOOOOO
            """,
        )
    }

    override val poses: Map<DinoPose, List<LayerPlacement>> = mapOf(
        DinoPose.IDLE_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 7),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleA),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Fish.a),
        ),
        DinoPose.IDLE_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindStandFar),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindStandNear, dx = 7),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.idleB, dy = -1),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Fish.b, dy = -1),
        ),
        DinoPose.RUN_A to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindBackFar, dx = 7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindFwdNear, dx = 7),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run),
        ),
        DinoPose.RUN_B to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindFwdFar, dx = 7),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand, dy = -1),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.normal, dy = -1),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindBackNear, dx = 7),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.run, dy = -1),
        ),
        DinoPose.JUMP to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindTuckFar, dx = 1, dy = -1),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.stand),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.up),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindTuckNear, dx = 7),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.jump),
        ),
        DinoPose.SLIDE to listOf(
            LayerPlacement(DinoLayerSlot.HIND_LEG_FAR, ShortQuadLegs.hindCrouchFar),
            LayerPlacement(DinoLayerSlot.BODY_HEAD, BodyHead.slide),
            LayerPlacement(DinoLayerSlot.TAIL, Tail.slide),
            LayerPlacement(DinoLayerSlot.HIND_LEG_NEAR, ShortQuadLegs.hindCrouchNear, dx = 7),
            LayerPlacement(DinoLayerSlot.FRONT_LEG_NEAR, Arm.slide),
        ),
    )
}
