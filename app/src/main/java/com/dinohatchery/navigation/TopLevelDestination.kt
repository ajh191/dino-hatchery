package com.dinohatchery.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dinohatchery.R
import com.dinohatchery.feature.dex.DexRoute
import com.dinohatchery.feature.hatchery.HatcheryRoute
import com.dinohatchery.feature.minigame.lobby.MiniGameRoute
import com.dinohatchery.feature.shop.ShopRoute
import kotlin.reflect.KClass

/** 하단 탭 4개 (명세 4절). 선언 순서 = 탭 표시 순서. */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    HATCHERY(HatcheryRoute, HatcheryRoute::class, R.string.tab_hatchery, R.drawable.ic_tab_hatchery),
    DEX(DexRoute, DexRoute::class, R.string.tab_dex, R.drawable.ic_tab_dex),
    MINIGAME(MiniGameRoute, MiniGameRoute::class, R.string.tab_minigame, R.drawable.ic_tab_minigame),
    SHOP(ShopRoute, ShopRoute::class, R.string.tab_shop, R.drawable.ic_tab_shop),
}
