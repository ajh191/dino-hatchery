package com.dinohatchery.core.designsystem.dino

import com.dinohatchery.core.designsystem.dino.sprite.HeavyBipedLegs
import com.dinohatchery.core.designsystem.dino.sprite.PlatedQuadLegs
import com.dinohatchery.core.designsystem.dino.sprite.PlatedTail
import com.dinohatchery.core.designsystem.dino.sprite.SauropodLegs
import com.dinohatchery.core.designsystem.dino.sprite.ShortQuadLegs
import com.dinohatchery.core.designsystem.dino.sprite.SlenderBipedLegs
import com.dinohatchery.core.designsystem.dino.sprite.StrongBipedLegs
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.domain.model.Diet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 등록된 도트 스프라이트가 명세 11-1·11-2 규칙을 지키는지 (공룡을 추가하면 자동으로 함께 검사된다). */
class DinoSpritesTest {

    private companion object {
        /** 눈 하나의 흰 픽셀 수: 3×3 흰자 - 눈동자 3칸(2×2 중 반짝이 1칸은 흰색). */
        const val EYE_WHITE_PIXELS = 6

        /** 실제 assets/dinosaurs.json (Gradle 은 모듈 폴더에서, 루트에서 돌려도 찾게 둘 다 본다). */
        val catalog by lazy {
            val path = "src/main/assets/dinosaurs.json"
            val file = listOf(File(path), File("app", path)).first { it.exists() }
            DinosaurCatalogParser.parse(file.readText())
        }
    }

    private val sprites = DinoSprites.all

    private fun frame(sprite: DinoSprite, pose: DinoPose) = DinoSpriteComposer.compose(sprite, pose)
    private fun bounds(sprite: DinoSprite, pose: DinoPose) = requireNotNull(DinoSpriteComposer.opaqueBounds(frame(sprite, pose)))

    private fun sprite(id: String) = requireNotNull(DinoSprites.find(id)) { id }

    @Test
    fun `도감 30종 모두 도감 번호 순서로 등록돼 있다`() {
        assertEquals(catalog.map { it.id }, sprites.map { it.speciesId })
    }

    @Test
    fun `모든 공룡의 6프레임이 도트 규칙을 지킨다`() {
        val problems = sprites.flatMap { DinoSpriteValidator.validateSprite(it) }
        assertTrue(problems.take(20).joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `합친 프레임은 64줄 64글자다`() {
        sprites.forEach { sprite ->
            DinoPose.entries.forEach { pose ->
                val grid = frame(sprite, pose)
                assertEquals(DinoSpriteSpec.SIZE, grid.size)
                assertTrue(grid.all { it.length == DinoSpriteSpec.SIZE })
            }
        }
    }

    @Test
    fun `서 있거나 달리거나 숙일 때 발이 바닥줄 y=59 에 닿는다`() {
        val grounded = DinoPose.entries - DinoPose.JUMP
        sprites.forEach { sprite ->
            grounded.forEach { pose ->
                assertEquals("${sprite.speciesId} $pose", DinoSpriteSpec.BASELINE_Y, bounds(sprite, pose).bottom)
            }
        }
    }

    @Test
    fun `점프는 발이 바닥에서 떨어진다`() {
        sprites.forEach { sprite ->
            assertTrue(sprite.speciesId, bounds(sprite, DinoPose.JUMP).bottom < DinoSpriteSpec.BASELINE_Y)
        }
    }

    @Test
    fun `공룡이 칸의 약 80퍼센트를 채운다`() {
        // 긴 쪽 길이가 64 의 70~92% (45~59px).
        sprites.forEach { sprite ->
            val b = bounds(sprite, DinoPose.IDLE_A)
            val longSide = maxOf(b.width, b.height)
            assertTrue("${sprite.speciesId} 긴 쪽 $longSide", longSide in 45..59)
        }
    }

    @Test
    fun `슬라이딩 높이는 IDLE 의 약 60퍼센트다`() {
        sprites.forEach { sprite ->
            val ratio = bounds(sprite, DinoPose.SLIDE).height.toDouble() / bounds(sprite, DinoPose.IDLE_A).height
            assertTrue("${sprite.speciesId} 비율 $ratio", ratio in 0.5..0.7)
        }
    }

    @Test
    fun `애니메이션 두 프레임은 서로 다르다`() {
        sprites.forEach { sprite ->
            DinoAnimation.entries.forEach { animation ->
                val (a, b) = animation.frames.map { frame(sprite, it) }
                assertNotEquals("${sprite.speciesId} $animation", a, b)
            }
        }
    }

    @Test
    fun `실루엣만 봐도 서로 구분된다`() {
        // 불투명 영역끼리 겹치는 비율(IoU)이 낮아야 한다 → 모양이 충분히 다르다.
        val masks = sprites.associate { s -> s.speciesId to mask(frame(s, DinoPose.IDLE_A)) }
        val ids = masks.keys.toList()
        for (i in ids.indices) {
            for (j in i + 1 until ids.size) {
                val a = masks.getValue(ids[i])
                val b = masks.getValue(ids[j])
                val iou = (a intersect b).size.toDouble() / (a union b).size
                assertTrue("${ids[i]} vs ${ids[j]} IoU $iou", iou < 0.75)
            }
        }
    }

    @Test
    fun `헷갈리기 쉬운 쌍은 실루엣 포인트를 과장해 더 확실히 다르다`() {
        // 체형이 같은 쌍은 일반 기준(0.75)보다 엄격하게: 골판↔가시, 수평 목↔대각선 목, 중간 크기 두 발 육식 셋.
        val pairs = listOf(
            "stegosaurus" to "kentrosaurus",
            "diplodocus" to "mamenchisaurus",
            "mamenchisaurus" to "brachiosaurus",
            "herrerasaurus" to "dilophosaurus",
            "herrerasaurus" to "allosaurus",
            "dilophosaurus" to "allosaurus",
            // Step 13: 벨로키랍토르 ↔ 데이노니쿠스, 티라노 ↔ 기가노토, 프로토 ↔ 코리아케라톱스, 목 긴 공룡 넷
            "velociraptor" to "deinonychus",
            "tyrannosaurus" to "giganotosaurus",
            "protoceratops" to "koreaceratops",
            "protoceratops" to "triceratops",
            "argentinosaurus" to "brachiosaurus",
            "argentinosaurus" to "mamenchisaurus",
            "argentinosaurus" to "diplodocus",
        )
        pairs.forEach { (a, b) ->
            val ma = mask(frame(sprite(a), DinoPose.IDLE_A))
            val mb = mask(frame(sprite(b), DinoPose.IDLE_A))
            val iou = (ma intersect mb).size.toDouble() / (ma union mb).size
            assertTrue("$a vs $b IoU $iou", iou < 0.70)
        }
    }

    @Test
    fun `육식 공룡 이빨은 1픽셀 2~3개, 초식 공룡은 이빨을 그리지 않는다`() {
        // 눈 하나 = 흰자 6픽셀(3×3 에서 눈동자 3칸 뺌, 반짝이 포함). 나머지 흰 픽셀이 이빨. 식성은 dinosaurs.json 그대로.
        // 잡식은 부리만 있는 공룡(오비랍토르·갈리미무스 = 0)과 이빨이 있는 공룡(에오랍토르 = 2)이 섞여 있어 3개 이하만 본다.
        DinoPose.entries.forEach { pose ->
            catalog.forEach { species ->
                val n = teeth(species.id, pose)
                when (species.diet) {
                    Diet.CARNIVORE -> assertTrue("${species.id} $pose 이빨 $n", n in 2..3)
                    Diet.HERBIVORE -> assertEquals("${species.id} $pose", 0, n)
                    Diet.OMNIVORE -> assertTrue("${species.id} $pose 이빨 $n", n in 0..3)
                }
            }
        }
        listOf("oviraptor", "gallimimus").forEach { assertEquals("$it 은 이빨 없는 부리", 0, teeth(it, DinoPose.IDLE_A)) }
    }

    @Test
    fun `이구아노돈 엄지 가시는 앞발에만 있다 - 코 위 뿔 아님`() {
        // 명세 11-3 주의: 엄지 가시를 코 위 뿔로 그리지 않는다. 엄지 가시 색(포인트1)은 몸통·머리 레이어에 없고 가까운 앞다리 칸에만 있다.
        val iguanodon = sprite("iguanodon")
        DinoPose.entries.forEach { pose ->
            iguanodon.poses.getValue(pose).forEach { p ->
                val hasSpike = p.layer.rows.any { DinoPixel.ACCENT1 in it }
                if (p.slot == DinoLayerSlot.FRONT_LEG_NEAR) return@forEach
                assertTrue("$pose ${p.slot} 에 엄지 가시 색", !hasSpike)
            }
            assertTrue("$pose 엄지 가시가 보인다", frame(iguanodon, pose).any { DinoPixel.ACCENT1 in it })
        }
    }

    @Test
    fun `테리지노사우루스 발톱은 휘두르지 않고 잎을 향해 위로 든다`() {
        // 명세 11-3 주의: 발톱을 무기처럼 휘두르지 않는다 → IDLE 에서 발톱(포인트2) 맨 위가 눈보다 위(머리 위의 잎을 끌어당김).
        val claws = frame(sprite("therizinosaurus"), DinoPose.IDLE_A).withIndex().filter { (_, line) -> DinoPixel.ACCENT2 in line }.map { it.index }
        val eyeTop = frame(sprite("therizinosaurus"), DinoPose.IDLE_A).indexOfFirst { DinoPixel.PUPIL in it }
        assertTrue("발톱 맨 위 ${claws.minOrNull()} < 눈 $eyeTop", claws.min() < eyeTop)
    }

    @Test
    fun `플라테오사우루스는 앞발이 땅에 닿지 않는다 - 두 발 보행`() {
        // 명세 11-3 주의: 네 발로 걷는 모습으로 그리지 않는다. 앞발(잎사귀를 쥔 손)은 어느 포즈에서도 바닥줄보다 5픽셀 이상 위.
        val plateo = sprite("plateosaurus")
        DinoPose.entries.forEach { pose ->
            plateo.poses.getValue(pose).filter { it.slot == DinoLayerSlot.FRONT_LEG_NEAR || it.slot == DinoLayerSlot.FRONT_LEG_FAR }.forEach { p ->
                val bottom = p.layer.y + p.dy + p.layer.height - 1
                assertTrue("$pose 앞발 아래끝 y=$bottom", bottom <= DinoSpriteSpec.BASELINE_Y - 5)
            }
        }
    }

    @Test
    fun `비슷한 체형은 다리와 꼬리 레이어를 같이 쓴다`() {
        // 결정 D-195: 격자는 같고 색만 팔레트로 바뀐다.
        fun layerOf(id: String, pose: DinoPose, slot: DinoLayerSlot) = sprite(id).poses.getValue(pose).first { it.slot == slot }.layer
        listOf("eoraptor", "coelophysis", "archaeopteryx", "compsognathus", "oviraptor").forEach {
            assertSame(it, SlenderBipedLegs.fwdNear, layerOf(it, DinoPose.RUN_A, DinoLayerSlot.HIND_LEG_NEAR))
        }
        listOf(
            "plateosaurus", "herrerasaurus", "dilophosaurus", "allosaurus", "pachycephalosaurus", "koreanosaurus", "parasaurolophus",
            "therizinosaurus", "deinonychus",
        ).forEach {
            assertSame(it, StrongBipedLegs.fwdNear, layerOf(it, DinoPose.RUN_A, DinoLayerSlot.HIND_LEG_NEAR))
        }
        listOf("tyrannosaurus", "giganotosaurus").forEach {
            assertSame(it, HeavyBipedLegs.fwdNear, layerOf(it, DinoPose.RUN_A, DinoLayerSlot.HIND_LEG_NEAR))
        }
        listOf("protoceratops", "ankylosaurus", "koreaceratops").forEach {
            assertSame(it, ShortQuadLegs.frontFwdNear, layerOf(it, DinoPose.RUN_A, DinoLayerSlot.FRONT_LEG_NEAR))
        }
        assertSame(ShortQuadLegs.hindFwdNear, layerOf("spinosaurus", DinoPose.RUN_A, DinoLayerSlot.HIND_LEG_NEAR))
        assertSame(PlatedQuadLegs.frontFwdNear, layerOf("iguanodon", DinoPose.RUN_A, DinoLayerSlot.FRONT_LEG_NEAR))
        listOf("stegosaurus", "kentrosaurus").forEach {
            assertSame(it, PlatedQuadLegs.frontFwdNear, layerOf(it, DinoPose.RUN_A, DinoLayerSlot.FRONT_LEG_NEAR))
            assertSame(it, PlatedTail.normal, layerOf(it, DinoPose.IDLE_A, DinoLayerSlot.TAIL))
        }
        listOf("diplodocus", "mamenchisaurus").forEach {
            assertSame(it, SauropodLegs.frontFwdNear, layerOf(it, DinoPose.RUN_A, DinoLayerSlot.FRONT_LEG_NEAR))
        }
    }

    @Test
    fun `팔레트 문자를 모두 색으로 바꿀 수 있고 투명 외에는 불투명이다`() {
        sprites.forEach { sprite ->
            DinoPose.entries.forEach { pose ->
                val pixels = DinoSpriteComposer.toArgb(frame(sprite, pose), sprite.palette)
                assertEquals(DinoSpriteSpec.SIZE * DinoSpriteSpec.SIZE, pixels.size)
                assertTrue(pixels.all { it == 0 || (it ushr 24) == 0xFF })
            }
        }
    }

    @Test
    fun `볼터치는 그리지 않는다`() {
        // 결정 D-194: 사용자 피드백으로 볼터치를 없앴다. 팔레트 규칙('K')은 남아 있지만 격자에서는 쓰지 않는다.
        sprites.forEach { sprite ->
            DinoPose.entries.forEach { pose ->
                assertTrue("${sprite.speciesId} $pose", frame(sprite, pose).none { DinoPixel.BLUSH in it })
            }
        }
    }

    private fun teeth(id: String, pose: DinoPose): Int = frame(sprite(id), pose).sumOf { line -> line.count { it == DinoPixel.EYE_WHITE } } - EYE_WHITE_PIXELS

    private fun mask(grid: List<String>): Set<Int> = buildSet {
        grid.forEachIndexed { y, line -> line.forEachIndexed { x, c -> if (c != DinoPixel.TRANSPARENT) add(y * DinoSpriteSpec.SIZE + x) } }
    }
}
