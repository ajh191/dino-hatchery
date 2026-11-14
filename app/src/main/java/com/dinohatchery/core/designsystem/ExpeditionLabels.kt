package com.dinohatchery.core.designsystem

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.dinohatchery.R

/** 탐험지 하나의 이름·설명·그림·색. */
data class DestinationStyle(
    @param:StringRes val nameRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:DrawableRes val iconRes: Int,
    val color: Color,
    val containerColor: Color,
)

/**
 * 탐험지 (GameConfig.Expedition.DESTINATION_IDS → strings.xml expedition_{id}).
 * 결정(D-156): 탐험지는 보상이 같고(명세에 탐험지별 보상이 없음) 이름·그림·색만 다르다.
 * 표로 둬서 빠진 탐험지는 단위 테스트가 잡는다.
 */
object ExpeditionDestinations {
    val BY_ID: Map<String, DestinationStyle> = mapOf(
        "volcano" to DestinationStyle(
            nameRes = R.string.expedition_volcano,
            descriptionRes = R.string.expedition_volcano_desc,
            iconRes = R.drawable.ic_expedition_volcano,
            color = Color(0xFFE5533D),
            containerColor = Color(0xFFFFE3DC),
        ),
        "ancient_forest" to DestinationStyle(
            nameRes = R.string.expedition_ancient_forest,
            descriptionRes = R.string.expedition_ancient_forest_desc,
            iconRes = R.drawable.ic_expedition_forest,
            color = Color(0xFF3FA66B),
            containerColor = Color(0xFFD5F2E1),
        ),
        "coastal_cliff" to DestinationStyle(
            nameRes = R.string.expedition_coastal_cliff,
            descriptionRes = R.string.expedition_coastal_cliff_desc,
            iconRes = R.drawable.ic_expedition_cliff,
            color = Color(0xFF3D9BF0),
            containerColor = Color(0xFFD7EBFF),
        ),
    )

    private val FALLBACK = DestinationStyle(
        nameRes = R.string.expedition_unknown,
        descriptionRes = R.string.expedition_board_guide,
        iconRes = R.drawable.ic_expedition_forest,
        color = Color(0xFF6E5D52),
        containerColor = Color(0xFFFFF0D4),
    )

    /** 표에 없는 id(저장된 기록에만 남은 옛 탐험지)도 그릴 수 있게 기본 모양을 준다. */
    fun styleOf(destinationId: String): DestinationStyle = BY_ID[destinationId] ?: FALLBACK

    @StringRes
    fun nameRes(destinationId: String): Int = styleOf(destinationId).nameRes
}
