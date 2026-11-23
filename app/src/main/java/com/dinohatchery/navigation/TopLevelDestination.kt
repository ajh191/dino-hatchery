package com.dinohatchery.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dinohatchery.R
import com.dinohatchery.feature.dex.DexRoute
import com.dinohatchery.feature.expedition.ExpeditionRoute
import com.dinohatchery.feature.hatchery.HatcheryRoute
import com.dinohatchery.feature.minigame.lobby.MiniGameRoute
import com.dinohatchery.feature.shop.ShopRoute
import kotlin.reflect.KClass

/**
 * 하단 탭 5개. 선언 순서 = 탭 표시 순서.
 * 결정(D-266): 명세 4절은 탭 4개 + 상점 안 [상점][탐험] 세그먼트지만, 탐험을 따로 탭으로 뺐다(사용자 요청).
 * 놀이(미니게임·탐험)를 나란히 두고 상점은 맨 끝.
 */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    HATCHERY(HatcheryRoute, HatcheryRoute::class, R.string.tab_hatchery, R.drawable.ic_tab_hatchery),
    DEX(DexRoute, DexRoute::class, R.string.tab_dex, R.drawable.ic_tab_dex),
    MINIGAME(MiniGameRoute, MiniGameRoute::class, R.string.tab_minigame, R.drawable.ic_tab_minigame),
    EXPEDITION(ExpeditionRoute, ExpeditionRoute::class, R.string.tab_expedition, R.drawable.ic_tab_expedition),
    SHOP(ShopRoute, ShopRoute::class, R.string.tab_shop, R.drawable.ic_tab_shop),
}
