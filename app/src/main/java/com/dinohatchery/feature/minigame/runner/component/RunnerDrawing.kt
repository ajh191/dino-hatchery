package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.dinohatchery.core.config.GameConfig.Runner.Size as World
import com.dinohatchery.domain.logic.runner.Obstacle
import com.dinohatchery.domain.logic.runner.ObstacleKind
import com.dinohatchery.domain.logic.runner.ObstacleState
import com.dinohatchery.domain.logic.runner.RunnerPlayerView
import com.dinohatchery.domain.logic.runner.RunnerPose
import com.dinohatchery.domain.logic.runner.RunnerViewport
import com.dinohatchery.domain.logic.runner.RunnerWorldView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * 공룡 러닝 그리기 (FN-GAME-001). 결정: 장애물·코인·배경은 알처럼 Canvas 로 직접 그린다(그림 파일 불필요).
 * 공룡만 도트 스프라이트(RUN_A/RUN_B/JUMP/SLIDE, 명세 11-2)를 쓴다. 프레임마다 불리므로 새 객체를 거의 만들지 않는다.
 *
 * 화면 변환: [RunnerViewport] — 도트 1픽셀이 정수 × 정수 화면 픽셀이 되는 배율이고, 화면 가로에 [World.VIEW_WIDTH] m 이상이
 * 보인다(결정 D-209). 땅은 화면 높이의 [GROUND_LEVEL] 위치. 위쪽 빈 하늘에는 해·구름·언덕이 천천히 지나간다.
 */

/** 화면 높이 대비 땅 위치. */
internal const val GROUND_LEVEL = 0.68f

internal fun skyBrush(height: Float): Brush =
    Brush.verticalGradient(listOf(Palette.SkyTop, Palette.SkyBottom), startY = 0f, endY = height * GROUND_LEVEL)

/**
 * 월드 하나를 그린다.
 * @param alpha 직전 스텝 → 현재 스텝 보간 비율(0~1).
 * @param frames 공룡 도트 프레임. null 이면 공룡을 그리지 않는다(불러오는 중).
 * @param path 재사용하는 Path(프레임마다 만들지 않는다).
 */
internal fun DrawScope.drawRunnerWorld(
    world: RunnerWorldView,
    alpha: Float,
    viewport: RunnerViewport,
    frames: Map<RunnerPose, ImageBitmap>?,
    sky: Brush,
    path: Path,
) {
    val ppm = viewport.pixelsPerMeter
    // 땅 줄을 정수 픽셀에 맞춘다 → 공룡 발바닥(바닥줄)이 흐린 줄 없이 땅에 닿는다.
    val groundY = (size.height * GROUND_LEVEL).roundToInt().toFloat()
    val camera = lerp(world.prevDistance, world.distance, alpha)
    val time = world.elapsedSeconds.toFloat()

    drawRect(brush = sky)
    drawSun()
    drawClouds(camera, ppm)
    drawHills(camera, ppm, groundY)
    drawGround(camera, ppm, groundY, viewport.viewWidthMeters)

    for (i in world.coins.indices) {
        val coin = world.coins[i]
        if (coin.collected) continue
        // 자석(MAGNET)으로 끌려올 때도 부드럽게 보이도록 보간한다.
        val cx = ((lerp(coin.prevCenterX, coin.centerX, alpha) - camera) * ppm).toFloat()
        val cy = groundY - lerp(coin.prevCenterY, coin.centerY, alpha).toFloat() * ppm
        drawCoin(Offset(cx, cy), World.COIN_DIAMETER.toFloat() / 2 * ppm, spin = time * COIN_SPIN_SPEED + coin.id)
    }
    drawBonusItems(world, camera, groundY, ppm)

    for (i in world.obstacles.indices) {
        val o = world.obstacles[i]
        val left = ((lerp(o.prevX, o.x, alpha) - camera) * ppm).toFloat()
        if (o.state == ObstacleState.KNOCKED) {
            // 능력으로 부서진 장애물: 앞쪽 위로 날아가며 빙글빙글 돈다(익룡은 높이를 스스로 그린다).
            val bottom = lerp(o.prevBottom, o.bottom, alpha).toFloat() * ppm
            val lift = if (o.kind.flies) 0f else bottom
            val pivotBottom = if (o.kind.flies) bottom else 0f
            val pivot = Offset(left + o.kind.width.toFloat() * ppm / 2, groundY - pivotBottom - o.kind.height.toFloat() * ppm / 2)
            val angle = ((world.realSeconds - o.knockedAtSeconds) * KNOCK_SPIN_DEGREES).toFloat()
            withTransform({
                translate(top = -lift)
                rotate(angle, pivot)
            }) { drawObstacle(o, left, groundY, ppm, time, alpha, path) }
        } else {
            drawObstacle(o, left, groundY, ppm, time, alpha, path)
        }
    }
    drawObstacleWarning(world, groundY, ppm)
    drawSlowTimeTint(world)

    drawPlayer(world, alpha, viewport, groundY, frames, path)
    drawAbilityEffects(world, camera, groundY, ppm, viewport.spriteScale.toFloat())
}

private fun DrawScope.drawObstacle(o: Obstacle, left: Float, groundY: Float, ppm: Float, time: Float, alpha: Float, path: Path) {
    when (o.kind) {
        ObstacleKind.METEOR -> drawMeteor(o, left, groundY, ppm, alpha)
        ObstacleKind.TREE -> drawTree(left, groundY, ppm, path)
        ObstacleKind.PTEROSAUR -> drawPterosaur(o, left, groundY, ppm, time, alpha, path)
    }
}

// ─── 배경 ───

private fun DrawScope.drawSun() {
    val center = Offset(size.width * SUN_X, size.height * SUN_Y)
    val r = size.width * SUN_RADIUS
    drawCircle(Palette.Sun.copy(alpha = HALO_ALPHA), radius = r * HALO_SCALE, center = center)
    drawCircle(Palette.Sun, radius = r, center = center)
}

/** 구름: 아주 천천히 지나간다(먼 배경). */
private fun DrawScope.drawClouds(camera: Double, ppm: Float) {
    val spacing = size.width * CLOUD_SPACING
    val span = spacing * CLOUD_COUNT
    val shift = (camera * ppm * CLOUD_PARALLAX).toFloat()
    val r = size.width * CLOUD_RADIUS
    for (i in 0 until CLOUD_COUNT) {
        val x = floorMod(i * spacing - shift, span) - r * 2
        val y = size.height * (CLOUD_TOP + CLOUD_ROW_STEP * (i % 2))
        drawCircle(Palette.Cloud, radius = r, center = Offset(x, y))
        drawCircle(Palette.Cloud, radius = r * 1.2f, center = Offset(x + r, y - r * 0.5f))
        drawCircle(Palette.Cloud, radius = r * 0.9f, center = Offset(x + r * 2.1f, y))
    }
}

/** 언덕: 땅보다 느리게 지나가 깊이감을 준다. 아래 절반은 땅이 덮는다. */
private fun DrawScope.drawHills(camera: Double, ppm: Float, groundY: Float) {
    val spacing = size.width * HILL_SPACING
    val width = size.width * HILL_WIDTH
    val height = size.width * HILL_HEIGHT
    val shift = floorMod((camera * ppm * HILL_PARALLAX).toFloat(), spacing * 2)
    var x = -shift - width / 2
    var index = 0
    while (x < size.width + width) {
        val color = if (index % 2 == 0) Palette.HillLight else Palette.HillDark
        drawOval(color, topLeft = Offset(x, groundY - height / 2), size = Size(width, height))
        x += spacing
        index++
    }
}

private fun DrawScope.drawGround(camera: Double, ppm: Float, groundY: Float, viewWidth: Double) {
    drawRect(Palette.Dirt, topLeft = Offset(0f, groundY), size = Size(size.width, size.height - groundY))
    drawRect(Palette.Grass, topLeft = Offset(0f, groundY), size = Size(size.width, GRASS_DEPTH * ppm))
    // 땅의 돌멩이: 땅과 같은 속도로 지나가 달리는 속도가 느껴진다.
    val first = floor(camera / PEBBLE_SPACING).toInt()
    val last = first + (viewWidth / PEBBLE_SPACING).toInt() + 2
    for (k in first..last) {
        val x = ((k * PEBBLE_SPACING - camera) * ppm).toFloat()
        val row = if (k % 2 == 0) PEBBLE_ROW_1 else PEBBLE_ROW_2
        drawRoundRect(
            Palette.Pebble,
            topLeft = Offset(x, groundY + row * ppm),
            size = Size(PEBBLE_WIDTH * ppm, PEBBLE_HEIGHT * ppm),
            cornerRadius = CornerRadius(PEBBLE_HEIGHT * ppm),
        )
    }
}

// ─── 코인·장애물 ───

/** 코인은 빙글빙글 돈다(가로로 좁아졌다 넓어졌다). */
private fun DrawScope.drawCoin(center: Offset, radius: Float, spin: Float) {
    val squeeze = COIN_MIN_WIDTH + (1f - COIN_MIN_WIDTH) * abs(cos(spin))
    val rx = radius * squeeze
    drawOval(Palette.CoinRim, topLeft = Offset(center.x - rx, center.y - radius), size = Size(rx * 2, radius * 2))
    val inner = COIN_INNER
    drawOval(
        Palette.CoinFace,
        topLeft = Offset(center.x - rx * inner, center.y - radius * inner),
        size = Size(rx * 2 * inner, radius * 2 * inner),
    )
}

/** 굴러오는 운석: 불빛을 달고 굴러온다(구멍 무늬가 굴러가는 방향으로 돈다). */
private fun DrawScope.drawMeteor(o: Obstacle, left: Float, groundY: Float, ppm: Float, alpha: Float) {
    val r = o.kind.width.toFloat() / 2 * ppm
    val center = Offset(left + r, groundY - r)
    drawCircle(Palette.MeteorGlow, radius = r * 1.25f, center = Offset(center.x + r * 0.45f, center.y))
    drawCircle(Palette.MeteorGlow, radius = r * 0.5f, center = Offset(center.x + r * 1.5f, center.y + r * 0.2f))
    drawCircle(Palette.Meteor, radius = r, center = center)
    // 땅 위를 굴러간 거리만큼 돈다 → 왼쪽으로 굴러오면 시계 반대 방향.
    val angle = (lerp(o.prevX, o.x, alpha) / o.kind.width * 2).toFloat()
    for (i in METEOR_CRATERS.indices) {
        val (distance, offset, craterSize) = METEOR_CRATERS[i]
        val a = angle + offset
        drawCircle(
            Palette.MeteorCrater,
            radius = r * craterSize,
            center = Offset(center.x + cos(a) * r * distance, center.y + sin(a) * r * distance),
        )
    }
}

/** 쓰러진 나무: 통나무 + 나이테가 보이는 단면(공룡 쪽) + 잎 몇 개. */
private fun DrawScope.drawTree(left: Float, groundY: Float, ppm: Float, path: Path) {
    val w = World.TREE_WIDTH.toFloat() * ppm
    val h = World.TREE_HEIGHT.toFloat() * ppm
    val top = groundY - h
    // 잎은 통나무 뒤에.
    drawCircle(Palette.Leaf, radius = h * 0.34f, center = Offset(left + w - h * 0.45f, top + h * 0.05f))
    drawCircle(Palette.LeafDark, radius = h * 0.26f, center = Offset(left + w - h * 0.95f, top + h * 0.02f))
    drawRoundRect(Palette.Bark, topLeft = Offset(left, top), size = Size(w, h), cornerRadius = CornerRadius(h / 2))
    val barkLine = h * BARK_LINE
    drawLine(Palette.BarkDark, Offset(left + h * 0.8f, top + h * 0.33f), Offset(left + w - h * 0.4f, top + h * 0.33f), barkLine, StrokeCap.Round)
    drawLine(Palette.BarkDark, Offset(left + h * 1.1f, top + h * 0.66f), Offset(left + w - h * 0.6f, top + h * 0.66f), barkLine, StrokeCap.Round)
    // 부러진 가지
    path.reset()
    path.moveTo(left + w * 0.55f, top + h * 0.1f)
    path.lineTo(left + w * 0.62f, top - h * 0.35f)
    path.lineTo(left + w * 0.68f, top + h * 0.1f)
    path.close()
    drawPath(path, Palette.BarkDark)
    // 단면: 나이테
    val ringCenter = Offset(left + h / 2, top + h / 2)
    drawCircle(Palette.WoodFace, radius = h / 2, center = ringCenter)
    drawCircle(Palette.WoodRing, radius = h * 0.32f, center = ringCenter, style = Stroke(barkLine))
    drawCircle(Palette.WoodRing, radius = h * 0.14f, center = ringCenter, style = Stroke(barkLine))
}

/** 날아오는 익룡: 날개를 퍼덕이며 부리를 공룡 쪽(왼쪽)으로 향한다. 공룡이 뛰면 따라 오르내린다(D-220). */
private fun DrawScope.drawPterosaur(
    o: Obstacle,
    left: Float,
    groundY: Float,
    ppm: Float,
    time: Float,
    alpha: Float,
    path: Path,
) {
    val w = o.kind.width.toFloat() * ppm
    val h = o.kind.height.toFloat() * ppm
    val top = groundY - (lerp(o.prevBottom, o.bottom, alpha) + o.kind.height).toFloat() * ppm
    val cy = top + h / 2
    val flap = (sin(time * WING_FLAP_SPEED + o.id) + 1f) / 2f // 0(내림) ~ 1(올림)
    val wingTipY = cy - h * (WING_LOW + (WING_HIGH - WING_LOW) * flap)

    // 뒷날개(진하게) → 몸 → 앞날개 순서로 겹친다.
    drawWing(path, left + w * 0.55f, cy, left + w * 0.95f, wingTipY + h * 0.15f, left + w * 0.75f, Palette.PteroWingBack)
    drawOval(Palette.Ptero, topLeft = Offset(left + w * 0.15f, cy - h * 0.22f), size = Size(w * 0.65f, h * 0.44f))
    drawWing(path, left + w * 0.3f, cy, left + w * 0.55f, wingTipY, left + w * 0.62f, Palette.PteroWing)
    // 머리·볏·부리·눈
    val head = Offset(left + w * 0.2f, cy - h * 0.06f)
    val headR = h * 0.22f
    path.reset()
    path.moveTo(head.x, head.y - headR * 0.6f)
    path.lineTo(head.x + headR * 2.2f, head.y - headR * 1.4f)
    path.lineTo(head.x + headR * 0.7f, head.y)
    path.close()
    drawPath(path, Palette.PteroWing)
    path.reset()
    path.moveTo(head.x - headR * 0.3f, head.y - headR * 0.35f)
    path.lineTo(left - w * 0.12f, head.y + headR * 0.2f)
    path.lineTo(head.x - headR * 0.3f, head.y + headR * 0.5f)
    path.close()
    drawPath(path, Palette.Beak)
    drawCircle(Palette.Ptero, radius = headR, center = head)
    drawCircle(Color.White, radius = headR * 0.38f, center = Offset(head.x - headR * 0.25f, head.y - headR * 0.15f))
    drawCircle(Palette.Eye, radius = headR * 0.18f, center = Offset(head.x - headR * 0.32f, head.y - headR * 0.15f))
}

private fun DrawScope.drawWing(path: Path, rootX: Float, rootY: Float, tipX: Float, tipY: Float, backX: Float, color: Color) {
    path.reset()
    path.moveTo(rootX, rootY)
    path.lineTo(tipX, tipY)
    path.lineTo(backX, rootY)
    path.close()
    drawPath(path, color)
}

// ─── 공룡 ───

/**
 * 공룡: 지금 프레임(엔진의 [RunnerPlayerView.pose])을 정수 배율·정수 위치에 흐림 없이 그린다.
 * 스프라이트 칸 왼쪽 = [World.PLAYER_X], 바닥줄(y=59 줄의 아래 경계) = 발 높이. 히트박스도 같은 프레임에서 나온다(결정 D-212).
 * 달리는 발걸음의 들썩임은 RUN_A/RUN_B 프레임에 들어 있어 따로 흔들지 않는다.
 */
private fun DrawScope.drawPlayer(
    world: RunnerWorldView,
    alpha: Float,
    viewport: RunnerViewport,
    groundY: Float,
    frames: Map<RunnerPose, ImageBitmap>?,
    path: Path,
) {
    val p = world.player
    val ppm = viewport.pixelsPerMeter
    val scale = viewport.spriteScale
    val y = lerp(p.prevY, p.y, alpha).toFloat()
    val box = p.box
    val boxLeft = ((box.left - world.distance) * ppm).toFloat()
    val boxWidth = (box.width * ppm).toFloat()

    // 그림자: 지금 프레임 폭만큼, 높이 뛸수록 작아진다.
    val shadowScale = 1f - SHADOW_SHRINK * min(1f, y / JUMP_APEX_METERS)
    val shadowW = boxWidth * SHADOW_WIDTH * shadowScale
    drawOval(
        Palette.Shadow,
        topLeft = Offset(boxLeft + (boxWidth - shadowW) / 2, groundY - SHADOW_HEIGHT * ppm / 2),
        size = Size(shadowW, SHADOW_HEIGHT * ppm),
    )

    // 능력 연출(명세 12-2)은 지금 그리는 위치(보간한 높이)의 그림 상자에 맞춘다.
    val screenBox = ScreenBox.of(box.copy(bottom = box.bottom - p.y + y, top = box.top - p.y + y), world.distance, groundY, ppm)
    val px = scale.toFloat()
    drawAbilityBehindPlayer(world, screenBox, px)

    frames?.get(p.pose)?.let { image ->
        val left = (World.PLAYER_X * ppm).roundToInt()
        val footY = (groundY - y * ppm).roundToInt()
        // 땅굴(DIG): 몸이 바닥 아래로 내려가고 땅 위로 나온 부분만 보인다.
        val sink = digSinkPx(world, screenBox.height).roundToInt()
        val draw = {
            drawImage(
                image = image,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(image.width, image.height),
                dstOffset = IntOffset(left, footY - World.SPRITE_FOOT_LINE * scale + sink),
                dstSize = IntSize(image.width * scale, image.height * scale),
                alpha = playerAlpha(world),
                filterQuality = FilterQuality.None,
            )
        }
        if (sink > 0) clipRect(bottom = groundY) { draw() } else draw()
    }
    drawAbilityOverPlayer(world, screenBox, groundY, px)

    if (world.crashedObstacleId != null) {
        val centerY = groundY - ((box.bottom + box.top) / 2 * ppm).toFloat()
        drawBump(Offset(boxLeft + boxWidth, centerY), BUMP_RADIUS * ppm, path)
    }
}

/** 부딪힌 자리의 "쿵!" 별. */
private fun DrawScope.drawBump(center: Offset, radius: Float, path: Path) {
    path.reset()
    val points = BUMP_POINTS * 2
    for (i in 0 until points) {
        val r = if (i % 2 == 0) radius else radius * BUMP_INNER
        val a = (i.toFloat() / points) * 2f * PI.toFloat() - PI.toFloat() / 2
        val x = center.x + cos(a) * r
        val y = center.y + sin(a) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, Palette.Bump)
    drawPath(path, Palette.BumpEdge, style = Stroke(radius * BUMP_EDGE))
}

// ─── 도우미 ───

private fun lerp(from: Double, to: Double, t: Float): Double = from + (to - from) * t

private fun floorMod(value: Float, m: Float): Float = ((value % m) + m) % m

private object Palette {
    val SkyTop = Color(0xFFBDE6FF)
    val SkyBottom = Color(0xFFFFF6DC)
    val Sun = Color(0xFFFFD54F)
    val Cloud = Color(0xE6FFFFFF)
    val HillLight = Color(0xFFC5E8C1)
    val HillDark = Color(0xFFA9DBA6)
    val Grass = Color(0xFF7CC576)
    val Dirt = Color(0xFFEBCB91)
    val Pebble = Color(0xFFD7B47A)
    val CoinRim = Color(0xFFF4B400)
    val CoinFace = Color(0xFFFFE07A)
    val Meteor = Color(0xFF8D6E63)
    val MeteorCrater = Color(0xFF6D4C41)
    val MeteorGlow = Color(0x59FFA726)
    val Bark = Color(0xFF9C5F2C)
    val BarkDark = Color(0xFF6D3F18)
    val WoodFace = Color(0xFFE6B87E)
    val WoodRing = Color(0xFFB5824A)
    val Leaf = Color(0xFF66BB6A)
    val LeafDark = Color(0xFF43A047)
    val Ptero = Color(0xFF9575CD)
    val PteroWing = Color(0xFF7E57C2)
    val PteroWingBack = Color(0xFF5E35B1)
    val Beak = Color(0xFFFFB74D)
    val Eye = Color(0xFF3B2F2A)
    val Shadow = Color(0x26000000)
    val Bump = Color(0xFFFFE082)
    val BumpEdge = Color(0xFFFF7A2F)
}

// 배경 배치(화면 크기 대비 비율)
private const val SUN_X = 0.8f
private const val SUN_Y = 0.14f
private const val SUN_RADIUS = 0.08f
private const val HALO_SCALE = 1.5f
private const val HALO_ALPHA = 0.25f
private const val CLOUD_COUNT = 4
private const val CLOUD_SPACING = 0.45f
private const val CLOUD_RADIUS = 0.05f
private const val CLOUD_TOP = 0.08f
private const val CLOUD_ROW_STEP = 0.07f
private const val CLOUD_PARALLAX = 0.12
private const val HILL_SPACING = 0.5f
private const val HILL_WIDTH = 0.8f
private const val HILL_HEIGHT = 0.36f
private const val HILL_PARALLAX = 0.35

// 땅(m)
private const val GRASS_DEPTH = 0.16f
private const val PEBBLE_SPACING = 1.6
private const val PEBBLE_ROW_1 = 0.5f
private const val PEBBLE_ROW_2 = 1.0f
private const val PEBBLE_WIDTH = 0.3f
private const val PEBBLE_HEIGHT = 0.08f

// 코인·장애물 모양
private const val COIN_SPIN_SPEED = 5f
private const val COIN_MIN_WIDTH = 0.35f
private const val COIN_INNER = 0.62f
private const val BARK_LINE = 0.08f
private const val WING_FLAP_SPEED = 12f
private const val WING_LOW = 0.1f
private const val WING_HIGH = 1.1f

/** 운석 구멍 무늬: (중심에서 거리, 각도, 크기) — 반지름 대비. */
private val METEOR_CRATERS = listOf(
    Triple(0.45f, 0f, 0.2f),
    Triple(0.5f, 2.3f, 0.15f),
    Triple(0.3f, 4.2f, 0.12f),
)

// 공룡 그림자(m)
private const val JUMP_APEX_METERS = 1.6f
private const val SHADOW_WIDTH = 0.9f
private const val SHADOW_SHRINK = 0.5f
private const val SHADOW_HEIGHT = 0.14f
private const val BUMP_RADIUS = 0.45f
private const val BUMP_POINTS = 8
private const val BUMP_INNER = 0.5f
private const val BUMP_EDGE = 0.08f

/** 능력으로 부서진 장애물이 1초에 도는 각도. */
private const val KNOCK_SPIN_DEGREES = 540.0
