package com.dinohatchery.feature.minigame.runner.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.dinohatchery.core.config.GameConfig.Runner
import com.dinohatchery.core.designsystem.ability.AbilityIcons
import com.dinohatchery.domain.ability.AbilityFx
import com.dinohatchery.domain.ability.RunnerAbilityType
import com.dinohatchery.domain.logic.runner.Box
import com.dinohatchery.domain.logic.runner.ObstacleKind
import com.dinohatchery.domain.logic.runner.RunnerWorldView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/*
 * 러닝 능력 도트 연출 (명세 12-2, 11절 도트 스타일). 모든 조각은 도트 1칸(= 화면 [px] 픽셀) 단위의 네모로 그린다.
 * 보호막 = 몸 둘레 깜빡이는 1픽셀 테두리, 돌진 = 뒤로 흩날리는 속도선, 포효 = 퍼지는 고리, 땅굴 = 튀는 흙 + 몸이 바닥 아래로,
 * 활공 = 날개 편 그림 + 천천히 내려옴, 거품 = 동그란 물방울. 결정(D-222): 이 파일만 능력 종류를 보고 그림을 고른다
 * (게임 루프·엔진은 능력 종류로 갈리지 않는다).
 */

/** 공룡 뒤(먼저)에 그리는 것: 활공 날개, 돌진 속도선. [box] = 공룡 그림 상자(화면 px). */
internal fun DrawScope.drawAbilityBehindPlayer(world: RunnerWorldView, box: ScreenBox, px: Float) {
    val a = world.abilities
    val t = world.realSeconds.toFloat()
    if (a.isGliding) {
        // 펼친 날개를 등 위에 크게(도트 2칸 = 날개 1칸) 겹쳐 그린다 → 작은 공룡도 "날개를 폈다" 가 잘 보인다.
        val cell = px * WING_SCALE
        drawGrid(WING, WingColors, Offset(box.centerX - WING_COLS * cell * WING_X, box.top + box.height * WING_Y), cell)
    }
    if (a.runningType == RunnerAbilityType.CHARGE) drawSpeedLines(box, px, t)
}

/** 공룡 앞(나중)에 그리는 것: 보호막 테두리, 땅굴 흙, 부활 무적 물방울. */
internal fun DrawScope.drawAbilityOverPlayer(world: RunnerWorldView, box: ScreenBox, groundY: Float, px: Float) {
    val a = world.abilities
    val t = world.realSeconds.toFloat()
    val timedShield = a.runningType == RunnerAbilityType.TIMED_SHIELD
    if ((a.shields > 0 || timedShield) && blink(t, SHIELD_BLINK_HZ, SHIELD_ON)) {
        val color = if (timedShield) Fx.TimedShield else Fx.Shield
        val inset = px * SHIELD_GAP
        drawRect(
            color,
            topLeft = Offset(box.left - inset, box.top - inset),
            size = Size(box.width + inset * 2, box.height + inset * 2),
            style = Stroke(px),
        )
    }
    if (a.runningType == RunnerAbilityType.DIG && world.player.isOnGround) drawDirtSpray(box, groundY, px, t)
    if (a.isInvincible) drawBubbleRing(box, px, t)
}

/** 공룡 그림을 땅 아래로 얼마나 내릴지(px). 땅굴 중이고 땅에 있을 때만. */
internal fun digSinkPx(world: RunnerWorldView, spriteHeightPx: Float): Float =
    if (world.abilities.runningType == RunnerAbilityType.DIG && world.player.isOnGround) floor(spriteHeightPx * DIG_SINK) else 0f

/** 부활 직후 무적: 깜빡이며 반투명. */
internal fun playerAlpha(world: RunnerWorldView): Float =
    if (world.abilities.isInvincible && !blink(world.realSeconds.toFloat(), INVINCIBLE_BLINK_HZ, BLINK_ON)) INVINCIBLE_ALPHA else 1f

/** 느리게(SLOW_TIME) 중에는 화면 전체를 살짝 파랗게. */
internal fun DrawScope.drawSlowTimeTint(world: RunnerWorldView) {
    if (world.abilities.runningType == RunnerAbilityType.SLOW_TIME) drawRect(Fx.SlowTint)
}

/** WARNING: 곧 나올 장애물 자리(화면 오른쪽)에 깜빡이는 느낌표. */
internal fun DrawScope.drawObstacleWarning(world: RunnerWorldView, groundY: Float, ppm: Float) {
    val kind = world.upcomingObstacle ?: return
    if (!blink(world.realSeconds.toFloat(), WARNING_BLINK_HZ, BLINK_ON)) return
    val sizePx = WARNING_SIZE * ppm
    val cell = floor(sizePx / ICON_GRID).coerceAtLeast(1f)
    val heightMeters = if (kind == ObstacleKind.PTEROSAUR) WARNING_FLY_Y else WARNING_GROUND_Y
    val left = floor(size.width - cell * ICON_GRID - WARNING_MARGIN * ppm)
    val top = floor(groundY - heightMeters * ppm - cell * ICON_GRID)
    AbilityIcons.Warning.draw(this, Offset(left, top), cell)
}

/** 특별 아이템(나뭇잎·알): 위아래로 살짝 둥실. */
internal fun DrawScope.drawBonusItems(world: RunnerWorldView, camera: Double, groundY: Float, ppm: Float) {
    val items = world.bonusItems
    if (items.isEmpty()) return
    val cell = floor(Runner.Size.BONUS_ITEM_SIZE.toFloat() * ppm / ICON_GRID).coerceAtLeast(1f)
    val half = cell * ICON_GRID / 2
    val bob = floor(sin(world.realSeconds.toFloat() * ITEM_BOB_SPEED) * cell * ITEM_BOB_CELLS)
    for (i in items.indices) {
        val item = items[i]
        if (item.collected) continue
        val cx = ((item.centerX - camera) * ppm).toFloat()
        val cy = groundY - item.centerY.toFloat() * ppm + bob
        AbilityIcons.forBonusItem(item.kind).draw(this, Offset(floor(cx - half), floor(cy - half)), cell)
    }
}

/** 잠깐 보이는 연출들(포효 고리·흙·물방울·보호막 조각·부서짐 별). */
internal fun DrawScope.drawAbilityEffects(world: RunnerWorldView, camera: Double, groundY: Float, ppm: Float, px: Float) {
    val effects = world.effects
    for (i in effects.indices) {
        val fx = effects[i]
        val t = ((world.realSeconds - fx.startSeconds) / Runner.EFFECT_SECONDS).toFloat().coerceIn(0f, 1f)
        val center = Offset(((fx.x - camera) * ppm).toFloat(), groundY - fx.y.toFloat() * ppm)
        val fade = 1f - t
        when (fx.kind) {
            AbilityFx.ROAR -> {
                for (ring in 0 until ROAR_RINGS) {
                    val rt = (t - ring * ROAR_RING_DELAY).coerceIn(0f, 1f)
                    if (rt <= 0f) continue
                    drawDotRing(center, (ROAR_START + rt * ROAR_GROW) * ppm, ROAR_DOTS, px * 2, Fx.Roar, 1f - rt)
                }
            }
            AbilityFx.DIRT -> drawBurst(center, px, t, DIRT_COUNT, Fx.Dirt, spread = DIRT_SPREAD, up = true, distance = DIRT_DISTANCE * ppm)
            AbilityFx.BUBBLES -> {
                for (k in 0 until BUBBLE_COUNT) {
                    val x = center.x + (k - BUBBLE_COUNT / 2f) * px * BUBBLE_SPACING + sin(t * BUBBLE_WOBBLE + k) * px * 2
                    val y = center.y - t * BUBBLE_RISE * ppm - (k % 3) * px * 3
                    drawCircle(Fx.Bubble, radius = px * (2 + k % 3), center = Offset(x, y), alpha = fade, style = Stroke(px))
                }
            }
            AbilityFx.SHIELD_BREAK -> drawBurst(center, px, t, SHARD_COUNT, Fx.Shield, spread = FULL_TURN, up = false, distance = SHARD_DISTANCE * ppm)
            AbilityFx.SMASH -> drawBurst(center, px, t, SMASH_COUNT, Fx.Smash, spread = FULL_TURN, up = false, distance = SMASH_DISTANCE * ppm)
        }
    }
}

/** 화면 px 상자(공룡 그림). */
internal class ScreenBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2

    companion object {
        fun of(box: Box, camera: Double, groundY: Float, ppm: Float) = ScreenBox(
            left = ((box.left - camera) * ppm).toFloat(),
            top = groundY - (box.top * ppm).toFloat(),
            right = ((box.right - camera) * ppm).toFloat(),
            bottom = groundY - (box.bottom * ppm).toFloat(),
        )
    }
}

// ─── 조각 그리기 ───

private fun blink(t: Float, hz: Float, on: Float): Boolean = (t * hz) % 1f < on

private fun DrawScope.dot(x: Float, y: Float, sizePx: Float, color: Color, alpha: Float = 1f) {
    drawRect(color, topLeft = Offset(floor(x), floor(y)), size = Size(sizePx, sizePx), alpha = alpha)
}

private fun DrawScope.drawDotRing(center: Offset, radius: Float, dots: Int, dotPx: Float, color: Color, alpha: Float) {
    for (k in 0 until dots) {
        val a = k * FULL_TURN / dots
        dot(center.x + cos(a) * radius - dotPx / 2, center.y + sin(a) * radius - dotPx / 2, dotPx, color, alpha)
    }
}

/** 가운데에서 바깥으로 튀는 도트. [up] 이면 위쪽 반원으로 튀고 떨어진다(흙). */
private fun DrawScope.drawBurst(
    center: Offset,
    px: Float,
    t: Float,
    count: Int,
    color: Color,
    spread: Float,
    up: Boolean,
    distance: Float,
) {
    for (k in 0 until count) {
        // 조각마다 정해진 각도·거리(같은 연출은 늘 같은 모양).
        val jitter = ((k * JITTER_PRIME) % JITTER_MOD) / JITTER_MOD.toFloat()
        val a = if (up) -PI.toFloat() / 2 + (k / (count - 1f) - 0.5f) * spread else k * spread / count
        val d = distance * (BURST_MIN + jitter * (1 - BURST_MIN)) * t
        val fall = if (up) t * t * distance * GRAVITY_LOOK else 0f
        val size = px * (if (k % 2 == 0) 2 else 1)
        dot(center.x + cos(a) * d, center.y + sin(a) * d + fall, size, color, 1f - t)
    }
}

private fun DrawScope.drawSpeedLines(box: ScreenBox, px: Float, t: Float) {
    for (k in 0 until SPEED_LINES) {
        val y = box.top + box.height * (k + 1) / (SPEED_LINES + 1)
        val phase = (t * SPEED_LINE_HZ + k * SPEED_LINE_OFFSET) % 1f
        val length = px * (SPEED_LINE_MIN + (k % 3) * 2)
        val x = box.left - px * 2 - phase * px * SPEED_LINE_TRAVEL - length
        drawRect(Fx.Speed, topLeft = Offset(floor(x), floor(y)), size = Size(length, px), alpha = 1f - phase)
    }
}

private fun DrawScope.drawDirtSpray(box: ScreenBox, groundY: Float, px: Float, t: Float) {
    for (k in 0 until DIRT_SPRAY) {
        val phase = (t * DIRT_SPRAY_HZ + k / DIRT_SPRAY.toFloat()) % 1f
        val dir = if (k % 2 == 0) -1f else 1f
        val x = box.centerX + dir * (box.width * 0.3f + phase * px * DIRT_SPRAY_TRAVEL)
        val y = groundY - px * 2 - sin(phase * PI.toFloat()) * px * DIRT_SPRAY_HEIGHT
        dot(x, y, px * 2, Fx.Dirt, 1f - phase)
    }
}

private fun DrawScope.drawBubbleRing(box: ScreenBox, px: Float, t: Float) {
    val center = Offset(box.centerX, (box.top + box.bottom) / 2)
    val radius = maxOf(box.width, box.height) * BUBBLE_RING
    for (k in 0 until BUBBLE_RING_COUNT) {
        val a = k * FULL_TURN / BUBBLE_RING_COUNT + t * BUBBLE_RING_SPEED
        drawCircle(
            Fx.Bubble,
            radius = px * (2 + k % 2),
            center = Offset(center.x + cos(a) * radius, center.y + sin(a) * radius),
            style = Stroke(px),
        )
    }
}

/** 작은 도트 격자: '.' 투명, 그 밖의 문자는 [colors] 에서 찾는다. */
private fun DrawScope.drawGrid(rows: List<String>, colors: Map<Char, Color>, topLeft: Offset, cell: Float) {
    val x0 = floor(topLeft.x)
    val y0 = floor(topLeft.y)
    val size = Size(cell, cell)
    for (y in rows.indices) {
        val row = rows[y]
        for (x in row.indices) {
            val c = colors[row[x]] ?: continue
            drawRect(c, topLeft = Offset(x0 + x * cell, y0 + y * cell), size = size)
        }
    }
}

/** 활공 날개(펼친 깃털): 공룡 등 위에 겹쳐 보인다. */
private val WING = listOf(
    "......OOOO......",
    "....OOMMMMOO....",
    "..OOMMMMMMMMOO..",
    ".OMMMLLMMLLMMMO.",
    "OMMLLOOLLOOLLMMO",
    "OOO..O..O..O.OOO",
)
private const val WING_COLS = 16

/** 날개를 공룡 그림 가운데보다 조금 뒤(왼쪽), 등 높이에 둔다. */
private const val WING_X = 0.6f
private const val WING_SCALE = 2f
private const val WING_Y = 0.12f

private val WingColors = mapOf(
    'O' to Color(0xFF26262E),
    'M' to Color(0xFF5A5A6A),
    'L' to Color(0xFFA9A9B8),
)

private object Fx {
    val Shield = Color(0xFF5B9BE6)
    val TimedShield = Color(0xFFF2B33D)
    val Speed = Color(0xFFFFFFFF)
    val Roar = Color(0xFFF28C38)
    val Dirt = Color(0xFF8B5E3C)
    val Bubble = Color(0xFF52C3D6)
    val Smash = Color(0xFFFFD54F)
    val SlowTint = Color(0x262F5E9E)
}

private const val ICON_GRID = 12
private const val FULL_TURN = (2 * PI).toFloat()
private const val BLINK_ON = 0.5f
private const val SHIELD_BLINK_HZ = 3f
private const val SHIELD_ON = 0.7f
private const val SHIELD_GAP = 2f
private const val INVINCIBLE_BLINK_HZ = 8f
private const val INVINCIBLE_ALPHA = 0.35f
private const val DIG_SINK = 0.65f
private const val WARNING_BLINK_HZ = 4f
private const val WARNING_SIZE = 0.7f
private const val WARNING_MARGIN = 0.2f
private const val WARNING_GROUND_Y = 0.2f
private const val WARNING_FLY_Y = 1.2f
private const val ITEM_BOB_SPEED = 4f
private const val ITEM_BOB_CELLS = 1.5f
private const val ROAR_RINGS = 2
private const val ROAR_RING_DELAY = 0.25f
private const val ROAR_START = 0.5f
private const val ROAR_GROW = 6f
private const val ROAR_DOTS = 20
private const val DIRT_COUNT = 10
private const val DIRT_SPREAD = 2.4f
private const val DIRT_DISTANCE = 1.2f
private const val GRAVITY_LOOK = 0.8f
private const val BUBBLE_COUNT = 7
private const val BUBBLE_SPACING = 5f
private const val BUBBLE_WOBBLE = 9f
private const val BUBBLE_RISE = 1.5f
private const val SHARD_COUNT = 12
private const val SHARD_DISTANCE = 1.0f
private const val SMASH_COUNT = 8
private const val SMASH_DISTANCE = 0.7f
private const val BURST_MIN = 0.6f
private const val JITTER_PRIME = 37
private const val JITTER_MOD = 17
private const val SPEED_LINES = 5
private const val SPEED_LINE_HZ = 3f
private const val SPEED_LINE_OFFSET = 0.37f
private const val SPEED_LINE_MIN = 6
private const val SPEED_LINE_TRAVEL = 14f
private const val DIRT_SPRAY = 6
private const val DIRT_SPRAY_HZ = 2.5f
private const val DIRT_SPRAY_TRAVEL = 10f
private const val DIRT_SPRAY_HEIGHT = 8f
private const val BUBBLE_RING = 0.6f
private const val BUBBLE_RING_COUNT = 6
private const val BUBBLE_RING_SPEED = 3f
