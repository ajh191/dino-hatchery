package com.dinohatchery.core.designsystem.ability

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dinohatchery.core.designsystem.DinoDimens
import com.dinohatchery.domain.ability.BonusItemKind
import com.dinohatchery.domain.ability.RunnerAbilityType
import kotlin.math.floor
import kotlin.math.min

/**
 * 12×12 도트 아이콘 (명세 12-2: 능력 아이콘, 11절 도트 스타일). 격자 문자 → 색:
 * '.' 투명, 'O' 외곽선, 'M' 메인, 'L' 밝은 면(빛은 왼쪽 위), 'A' 포인트.
 * 결정(D-224): 능력 아이콘도 공룡처럼 코드 격자로 그린다 → 그림 파일 없이 흐림 없는 정수 픽셀로 보이고,
 * 러닝 화면(버튼·보호막 개수·특별 아이템)과 나중의 캐릭터 선택·도감이 같은 그림을 쓴다.
 */
class PixelIcon(
    private val rows: List<String>,
    private val outline: Color,
    private val main: Color,
    private val light: Color,
    private val accent: Color,
) {
    init {
        require(rows.size == GRID && rows.all { it.length == GRID }) { "도트 아이콘은 ${GRID}×$GRID 이어야 해요" }
    }

    private fun color(c: Char): Color? = when (c) {
        'O' -> outline
        'M' -> main
        'L' -> light
        'A' -> accent
        else -> null
    }

    /** [topLeft] 에서 시작해 한 칸 = [cell] px 로 그린다. [cell] 은 정수 px 를 권장(도트가 고르게). */
    fun draw(scope: DrawScope, topLeft: Offset, cell: Float, alpha: Float = 1f) {
        val size = Size(cell, cell)
        for (y in 0 until GRID) {
            val row = rows[y]
            for (x in 0 until GRID) {
                val c = color(row[x]) ?: continue
                scope.drawRect(c, topLeft = Offset(topLeft.x + x * cell, topLeft.y + y * cell), size = size, alpha = alpha)
            }
        }
    }

    companion object {
        const val GRID = 12
    }
}

/** 칸 안에 들어가는 가장 큰 정수 배율로 가운데에 그린다(명세 11-2 와 같은 규칙). */
fun DrawScope.drawPixelIcon(icon: PixelIcon, alpha: Float = 1f) {
    val cell = floor(min(size.width, size.height) / PixelIcon.GRID).coerceAtLeast(1f)
    val drawn = cell * PixelIcon.GRID
    val left = floor((size.width - drawn) / 2)
    val top = floor((size.height - drawn) / 2)
    icon.draw(this, Offset(left, top), cell, alpha)
}

/**
 * 능력 아이콘 하나. [bonusItem] 을 주면 BONUS_ITEM 은 그 아이템(나뭇잎·알) 그림으로 보인다.
 * @param contentDescription null 이면 읽어 주지 않는다(옆 글자가 같은 내용을 읽을 때).
 */
@Composable
fun AbilityIcon(
    type: RunnerAbilityType,
    modifier: Modifier = Modifier,
    bonusItem: BonusItemKind? = null,
    contentDescription: String? = null,
    alpha: Float = 1f,
) {
    val icon = AbilityIcons.forType(type, bonusItem)
    PixelIconImage(icon, modifier, contentDescription, alpha)
}

/** 도트 아이콘을 그대로 그리는 Composable. */
@Composable
fun PixelIconImage(icon: PixelIcon, modifier: Modifier = Modifier, contentDescription: String? = null, alpha: Float = 1f) {
    val semantics = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Canvas(modifier = modifier.then(semantics)) { drawPixelIcon(icon, alpha) }
}

/** 능력 종류별 도트 아이콘 + 보호막·부활 개수 아이콘 + 특별 아이템. */
object AbilityIcons {

    private val Outline = Color(0xFF3B2F2A)
    private val White = Color(0xFFFFFFFF)

    val Coin = PixelIcon(
        listOf(
            "...OOOOOO...",
            "..OMMMMMMO..",
            ".OMLLMMMMMO.",
            "OMLMMAAMMMMO",
            "OMLMMAAMMMMO",
            "OMMAAAAAAMMO",
            "OMMAAAAAAMMO",
            "OMMMMAAMMMMO",
            "OMMMMAAMMMMO",
            ".OMMMMMMMMO.",
            "..OMMMMMMO..",
            "...OOOOOO...",
        ),
        outline = Color(0xFF8A5A00), main = Color(0xFFF4B400), light = Color(0xFFFFE07A), accent = White,
    )

    val HighJump = PixelIcon(
        listOf(
            ".....OO.....",
            "....OMMO....",
            "...OMLMMO...",
            "..OMLMMMMO..",
            ".OMLMMMMMMO.",
            "OOOOMMMMOOOO",
            "...OLMMMO...",
            "...OLMMMO...",
            "...OLMMMO...",
            "...OLMMMO...",
            "...OOOOOO...",
            "............",
        ),
        outline = Color(0xFF0D5C82), main = Color(0xFF4FC3F7), light = Color(0xFFB3E5FC), accent = White,
    )

    val DoubleJump = PixelIcon(
        listOf(
            ".....OO.....",
            "....OLMO....",
            "...OLMMMO...",
            "..OLMOOMMO..",
            ".OLMO..OMMO.",
            ".OOO.OO.OOO.",
            "....OLMO....",
            "...OLMMMO...",
            "..OLMOOMMO..",
            ".OLMO..OMMO.",
            ".OOO....OOO.",
            "............",
        ),
        outline = Color(0xFF8E3B1A), main = Color(0xFFF28C28), light = Color(0xFFFFC98A), accent = White,
    )

    val Glide = PixelIcon(
        listOf(
            "............",
            "OO..........",
            "OMOO........",
            "OMMMOOO.....",
            ".OMMMMMOOO..",
            ".OMLLMMMMMOO",
            "..OMMLLMMMMO",
            "..OAOMMLLMO.",
            "...OAOAOMO..",
            "....O.O.O...",
            "............",
            "............",
        ),
        outline = Color(0xFF26262E), main = Color(0xFF5A5A6A), light = Color(0xFFA9A9B8), accent = Color(0xFF8C7B6B),
    )

    val SmallBody = PixelIcon(
        listOf(
            "............",
            "OO........OO",
            "OMO......OMO",
            ".OMO....OMO.",
            "..OMOOOOMO..",
            "...OOAAOO...",
            "...OOAAOO...",
            "..OMOOOOMO..",
            ".OMO....OMO.",
            "OMO......OMO",
            "OO........OO",
            "............",
        ),
        outline = Color(0xFF6D4C00), main = Color(0xFFF2C14E), light = Color(0xFFFFF0B3), accent = Color(0xFFB07A2A),
    )

    val Shield = PixelIcon(
        listOf(
            "OOOOOOOOOOOO",
            "OMMMMMMMMMMO",
            "OMLLMMMMMMMO",
            "OMLMMMAAMMMO",
            "OMLMMAAAAMMO",
            "OMMMMMAAMMMO",
            ".OMMMMMMMMO.",
            ".OMMMMMMMMO.",
            "..OMMMMMMO..",
            "...OMMMMO...",
            "....OMMO....",
            ".....OO.....",
        ),
        outline = Color(0xFF1F4E8C), main = Color(0xFF5B9BE6), light = Color(0xFFBFDBFF), accent = White,
    )

    val TimedShield = PixelIcon(
        listOf(
            "OOOOOOOOOOOO",
            "OMMMMMMMMMMO",
            "OMLLMAAAMMMO",
            "OMLMAMAMAMMO",
            "OMLMAMAAAMMO",
            "OMMMAMMMAMMO",
            ".OMMMAAAMMO.",
            ".OMMMMMMMMO.",
            "..OMMMMMMO..",
            "...OMMMMO...",
            "....OMMO....",
            ".....OO.....",
        ),
        outline = Color(0xFF7A5200), main = Color(0xFFF2B33D), light = Color(0xFFFFE4A0), accent = White,
    )

    /** 부활 = 물방울 거품. */
    val Bubble = PixelIcon(
        listOf(
            "...OOOOOO...",
            "..OMMMMMMO..",
            ".OMAAMMMMMO.",
            "OMAAMMMMMMMO",
            "OMAMMMMMMMMO",
            "OMMMMMMMMMMO",
            "OMMMMMMMMMMO",
            "OMMMMMMMMLMO",
            "OMMMMMMMMLMO",
            ".OMMMMMMLLO.",
            "..OMMMMMMO..",
            "...OOOOOO...",
        ),
        outline = Color(0xFF1C7C8C), main = Color(0xFF8FE3F0), light = Color(0xFF52C3D6), accent = White,
    )

    val Reach = PixelIcon(
        listOf(
            "........OOO.",
            ".......OAAAO",
            "..OOO..OAAAO",
            ".OMMMO..OOO.",
            ".OMLAOO.....",
            "..OOMMO.....",
            "...OLMO.....",
            "...OLMO.....",
            "...OLMO.....",
            "..OLMMMOO...",
            ".OLMMMMMMO..",
            ".OOOOOOOOO..",
        ),
        outline = Color(0xFF4A4790), main = Color(0xFFA9A6D6), light = Color(0xFFE0DEF5), accent = Color(0xFFF4B400),
    )

    val Horn = PixelIcon(
        listOf(
            "..........OO",
            "........OOLO",
            "......OOLMO.",
            "....OOLMMMO.",
            "...OLMMMMO..",
            "..OLMMMMMO..",
            ".OLMMMMMO...",
            ".OMMMMMO....",
            "OMMMMMO.....",
            "OMMMMO......",
            "OOOOO.......",
            "............",
        ),
        outline = Color(0xFF8A6A3A), main = Color(0xFFF2E3C2), light = Color(0xFFFFFFFF), accent = White,
    )

    val Stomp = PixelIcon(
        listOf(
            "....OOOO....",
            "....OLMO....",
            "....OLMO....",
            "..OOOLMOOO..",
            "..OLMMMMMO..",
            "...OLMMMO...",
            "....OMMO....",
            ".....OO.....",
            "OOOOOOOOOOOO",
            "OAAOAAOAAOAO",
            "OOOOOOOOOOOO",
            "............",
        ),
        outline = Color(0xFF2F323A), main = Color(0xFFD9483B), light = Color(0xFFFF9C8F), accent = Color(0xFFC9A27E),
    )

    val SandShield = PixelIcon(
        listOf(
            "OOOOOOOOOOOO",
            "OMMMMMMMMMMO",
            "OMLLMMMAMMMO",
            "OMLMMMMMMMMO",
            "OMLMAMMMMAMO",
            "OMMMMMMAMMMO",
            ".OMMAMMMMMO.",
            ".OMMMMMAMMO.",
            "..OMMMMMMO..",
            "...OMAMMO...",
            "....OMMO....",
            ".....OO.....",
        ),
        outline = Color(0xFF8A5A2C), main = Color(0xFFE9C79A), light = Color(0xFFFFF4E6), accent = Color(0xFFB8894F),
    )

    val SlideCoin = PixelIcon(
        listOf(
            "....OOOO....",
            "...OAAAAO...",
            "...OALAAO...",
            "....OOOO....",
            "........O...",
            "........OO..",
            "OOOOOOOOOLO.",
            "OLLLLLLLLMMO",
            "OMMMMMMMMMMO",
            "OOOOOOOOOMO.",
            "........OO..",
            "........O...",
        ),
        outline = Color(0xFF1F5655), main = Color(0xFF3E9C9A), light = Color(0xFFE1F4F2), accent = Color(0xFFF4B400),
    )

    val Flag = PixelIcon(
        listOf(
            "OO..........",
            "OMOOOOOOO...",
            "OMOAALLAAO..",
            "OMOAALLAALO.",
            "OMOLLAALLAAO",
            "OMOLLAALLAAO",
            "OMOOOOOOOOOO",
            "OMO.........",
            "OMO.........",
            "OMO.........",
            "OMO.........",
            "OOO.........",
        ),
        outline = Color(0xFF2B2B2B), main = Color(0xFF9C8B7A), light = White, accent = Color(0xFF2B2B2B),
    )

    val Leaf = PixelIcon(
        listOf(
            "..........OO",
            ".......OOOMO",
            ".....OOMMMO.",
            "...OOMMMLMO.",
            "..OMMMMLMMO.",
            ".OMMMMLMMMO.",
            ".OMMMLMMMO..",
            "OMMMLMMMO...",
            "OMMLMMOO....",
            "OMLOOO......",
            "OLO.........",
            "OO..........",
        ),
        outline = Color(0xFF2E6B30), main = Color(0xFF66BB6A), light = Color(0xFFC8EBC9), accent = White,
    )

    val Egg = PixelIcon(
        listOf(
            "....OOOO....",
            "...OMMMMO...",
            "..OMLMMMMO..",
            "..OLMMAMMO..",
            ".OMLMMMMMMO.",
            ".OMMMAMMMMO.",
            ".OMMMMMMAMO.",
            ".OMMMMMMMMO.",
            ".OMMAMMMMMO.",
            "..OMMMMMMO..",
            "...OMMMMO...",
            "....OOOO....",
        ),
        outline = Color(0xFF8A6A3A), main = Color(0xFFFFF4DC), light = White, accent = Color(0xFFF28C38),
    )

    val Gift = PixelIcon(
        listOf(
            "...OO..OO...",
            "..OAAOOAAO..",
            "...OOAAOO...",
            "OOOOOAAOOOOO",
            "OLMMMAAMMMMO",
            "OOOOOAAOOOOO",
            ".OLMMAAMMMO.",
            ".OLMMAAMMMO.",
            ".OMMMAAMMMO.",
            ".OMMMAAMMMO.",
            ".OMMMAAMMMO.",
            ".OOOOOOOOOO.",
        ),
        outline = Color(0xFF7A2E4A), main = Color(0xFFF49AB0), light = Color(0xFFFFD6E0), accent = Color(0xFFF4B400),
    )

    val Warning = PixelIcon(
        listOf(
            ".....OO.....",
            "....OMMO....",
            "....OMMO....",
            "...OMAAMO...",
            "...OMAAMO...",
            "..OMMAAMMO..",
            "..OMMAAMMO..",
            ".OMMMMMMMMO.",
            ".OMMMAAMMMO.",
            "OMMMMAAMMMMO",
            "OMMMMMMMMMMO",
            "OOOOOOOOOOOO",
        ),
        outline = Color(0xFF8C1F12), main = Color(0xFFE5533D), light = Color(0xFFFF9C8F), accent = White,
    )

    val Smash = PixelIcon(
        listOf(
            ".....OO.....",
            "..O..OMO..O.",
            "..OO.OMO.OO.",
            "..OMOOMMOMO.",
            "OOOMMMMMMMOO",
            "OMMMMAAMMMMO",
            "OMMMMAAMMMMO",
            "OOOMMMMMMMOO",
            "..OMOMMOOMO.",
            "..OO.OMO.OO.",
            "..O..OMO..O.",
            ".....OO.....",
        ),
        outline = Color(0xFF9A4A00), main = Color(0xFFFFB74D), light = Color(0xFFFFE0B2), accent = White,
    )

    val Charge = PixelIcon(
        listOf(
            "......OOOO..",
            ".....OLMMO..",
            "....OLMMO...",
            "...OLMMO....",
            "..OLMMOOOOO.",
            ".OLMMMMMMMO.",
            ".OOOOOMMMO..",
            "....OMMMO...",
            "...OMMMO....",
            "..OMMMO.....",
            "..OMMO......",
            "..OOO.......",
        ),
        outline = Color(0xFF8A5A00), main = Color(0xFFFFD54F), light = Color(0xFFFFF5C4), accent = White,
    )

    val Magnet = PixelIcon(
        listOf(
            "............",
            "..OOOOOOOO..",
            ".OLLMMMMMMO.",
            "OLMMOOOOMMMO",
            "OLMO....OMMO",
            "OLMO....OMMO",
            "OMMO....OMMO",
            "OAAO....OAAO",
            "OAAO....OAAO",
            "OOOO....OOOO",
            "............",
            "............",
        ),
        outline = Color(0xFF7A1F1F), main = Color(0xFFE5533D), light = Color(0xFFFF9C8F), accent = Color(0xFFE0E0E0),
    )

    val Clock = PixelIcon(
        listOf(
            "...OOOOOO...",
            "..OLLLLLLO..",
            ".OLLLLMLLLO.",
            "OLLLLLMLLLLO",
            "OLLLLLMLLLLO",
            "OLLLLLMMMLLO",
            "OLLLLLLLLLLO",
            "OLLLLLLLLLLO",
            ".OLLLLLLLLO.",
            "..OLLLLLLO..",
            "...OOOOOO...",
            "............",
        ),
        outline = Color(0xFF2F5E9E), main = Color(0xFF2F5E9E), light = Color(0xFFEEF6FD), accent = White,
    )

    val Shovel = PixelIcon(
        listOf(
            "..........OO",
            ".........OAO",
            "........OAO.",
            ".......OAO..",
            "..OOO.OAO...",
            ".OMMMOAO....",
            "OMLMMMO.....",
            "OMLMMMMO....",
            "OMMMMMMO....",
            ".OMMMMO.....",
            "..OOOO......",
            "............",
        ),
        outline = Color(0xFF4A3020), main = Color(0xFF9E9E9E), light = Color(0xFFE0E0E0), accent = Color(0xFF8B5E3C),
    )

    val Roar = PixelIcon(
        listOf(
            "............",
            "......A..A..",
            ".......A..A.",
            "..OO...A..A.",
            ".OMMO...A..A",
            "OMLMMO..A..A",
            "OMMMMO..A..A",
            ".OMMO...A..A",
            "..OO...A..A.",
            ".......A..A.",
            "......A..A..",
            "............",
        ),
        outline = Color(0xFF3E5530), main = Color(0xFFE5533D), light = Color(0xFFFF9C8F), accent = Color(0xFFF2B33D),
    )

    /** 능력 종류 → 아이콘. BONUS_ITEM 은 [bonusItem] 이 있으면 그 아이템 그림. */
    fun forType(type: RunnerAbilityType, bonusItem: BonusItemKind? = null): PixelIcon = when (type) {
        RunnerAbilityType.COIN_BONUS -> Coin
        RunnerAbilityType.HIGH_JUMP -> HighJump
        RunnerAbilityType.DOUBLE_JUMP -> DoubleJump
        RunnerAbilityType.GLIDE -> Glide
        RunnerAbilityType.SMALL_BODY -> SmallBody
        RunnerAbilityType.START_SHIELD -> Shield
        RunnerAbilityType.REVIVE -> Bubble
        RunnerAbilityType.REACH -> Reach
        RunnerAbilityType.IGNORE_OBSTACLE -> Horn
        RunnerAbilityType.STOMP -> Stomp
        RunnerAbilityType.SAND_SHIELD -> SandShield
        RunnerAbilityType.SLIDE_COIN -> SlideCoin
        RunnerAbilityType.DISTANCE_BONUS -> Flag
        RunnerAbilityType.BONUS_ITEM -> when (bonusItem) {
            BonusItemKind.LEAF -> Leaf
            BonusItemKind.EGG -> Egg
            null -> Gift
        }
        RunnerAbilityType.WARNING -> Warning
        RunnerAbilityType.SMASH_FRONT -> Smash
        RunnerAbilityType.CHARGE -> Charge
        RunnerAbilityType.MAGNET -> Magnet
        RunnerAbilityType.SLOW_TIME -> Clock
        RunnerAbilityType.DIG -> Shovel
        RunnerAbilityType.CLEAR_SCREEN -> Roar
        RunnerAbilityType.TIMED_SHIELD -> TimedShield
    }

    fun forBonusItem(kind: BonusItemKind): PixelIcon = when (kind) {
        BonusItemKind.LEAF -> Leaf
        BonusItemKind.EGG -> Egg
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AbilityIconsPreview() {
    Row(Modifier.padding(DinoDimens.SpaceS)) {
        RunnerAbilityType.entries.take(PREVIEW_PER_ROW).forEach {
            AbilityIcon(it, Modifier.size(PREVIEW_SIZE))
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AbilityIconsActivePreview() {
    Row(Modifier.padding(DinoDimens.SpaceS)) {
        RunnerAbilityType.entries.drop(PREVIEW_PER_ROW).forEach {
            AbilityIcon(it, Modifier.size(PREVIEW_SIZE), bonusItem = BonusItemKind.LEAF)
        }
    }
}

private const val PREVIEW_PER_ROW = 11
private val PREVIEW_SIZE = 30.dp
