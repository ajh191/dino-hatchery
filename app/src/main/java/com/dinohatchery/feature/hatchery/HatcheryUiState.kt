package com.dinohatchery.feature.hatchery

import com.dinohatchery.domain.logic.BoostItemRules
import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.HatchResult
import com.dinohatchery.domain.model.ItemType

/** 부화대 위 알 (1.1.1~1.1.2). */
data class IncubatorEggUi(
    val eggId: Long,
    val grade: EggGrade,
    val colorVariant: Int,
    val progress: HatchProgress,
    /** 자동 망치가 작동 중이면 남은 초(올림). null 이면 꺼져 있다. */
    val autoHammerSecondsLeft: Int? = null,
) {
    val remainingTaps: Int get() = progress.remainingTaps
    val totalTaps: Int get() = progress.totalTaps
    val crackStage: CrackStage get() = progress.crackStage
    val isAutoHammerActive: Boolean get() = autoHammerSecondsLeft != null
}

/** 부화장 팝업 (FN-MAIN-004). 한 번에 하나만 뜬다. */
sealed interface HatcheryDialog {
    /** 가속 아이템을 쓸지 묻는다. 결정: 알을 연타하다 옆 버튼을 잘못 눌러 아이템을 낭비하지 않게 한 번 묻는다. */
    data class ConfirmUseItem(val type: ItemType) : HatcheryDialog

    /** 수량 0 인 아이템을 눌렀다 → 상점(자동 망치·물약) 또는 미니게임(부화 망치)으로 안내. */
    data class NoItem(val type: ItemType) : HatcheryDialog

    /** 저장에 실패해서 쓰지 못했다(아이템도 그대로). */
    data object UseFailed : HatcheryDialog
}

/** 1.0 알 부화장 화면 상태. */
data class HatcheryUiState(
    val isLoading: Boolean = true,
    /** null 이면 부화대가 비어 있다. */
    val incubatorEgg: IncubatorEggUi? = null,
    val inventoryEggs: List<Egg> = emptyList(),
    val isEggSheetOpen: Boolean = false,
    /** 100% 도달 후 부화 처리 중. 이 동안 탭은 무시한다. */
    val isHatching: Boolean = false,
    /** 부화 결과 팝업 (1.3.1). null 이면 닫혀 있다. */
    val hatchResult: HatchResult.Hatched? = null,
    /** 결과 팝업에서 [프로필로 쓰기] 를 눌러 저장까지 끝났다(FN-SYS-006). */
    val isHatchedDinoProfile: Boolean = false,
    /** 부화대 알의 부화 처리가 실패했다 → 알을 다시 두드리면 다시 시도한다(D-112). */
    val hatchFailed: Boolean = false,
    /** 1.1.3 가속 도구 보유 수량. 모든 [ItemType] 이 키로 있다(불러오기 전에는 비어 있음). */
    val items: Map<ItemType, Int> = emptyMap(),
    val dialog: HatcheryDialog? = null,
    /** 아이템을 쓰는 중(저장 중). 이 동안 탭·아이템 버튼은 무시한다. */
    val isUsingItem: Boolean = false,
    /** 알 위의 손가락 안내(D-322). 알을 한 번도 두드린 적이 없을 때만. 자동 망치가 두드리는 동안·부화 중에는 숨긴다. */
    val showTapHint: Boolean = false,
) {
    /** 1.2.1: 부화대가 비어 있을 때만 알을 올릴 수 있다. */
    val canPlaceEgg: Boolean get() = !isLoading && incubatorEgg == null && !isHatching

    /** 1.1.3: 아이템 버튼을 누를 수 있는지. 다 깬 알·부화 중·결과 팝업 동안은 누를 수 없다. */
    val canUseItems: Boolean
        get() = incubatorEgg != null && !incubatorEgg.progress.isComplete && !isHatching &&
            hatchResult == null && !isUsingItem

    fun itemCount(type: ItemType): Int = items[type] ?: 0

    /** 확인 팝업의 "지금 쓰면 줄어드는 탭 수". 자동 망치처럼 시간에 따라 깎는 아이템은 null. */
    val confirmItemTaps: Int?
        get() {
            val confirm = dialog as? HatcheryDialog.ConfirmUseItem ?: return null
            val egg = incubatorEgg ?: return null
            return BoostItemRules.instantTaps(confirm.type, egg.remainingTaps)?.coerceAtMost(egg.remainingTaps)
        }
}

/** 화면 → ViewModel (단방향 데이터 흐름). */
sealed interface HatcheryUiEvent {
    /** 알을 눌렀다. [x], [y] 는 알 영역 안의 좌표(px) — 파티클 위치용. 멀티터치는 손가락마다 한 번씩. */
    data class EggTapped(val x: Float, val y: Float) : HatcheryUiEvent

    data object OpenEggSheet : HatcheryUiEvent
    data object DismissEggSheet : HatcheryUiEvent
    data class PlaceEgg(val eggId: Long) : HatcheryUiEvent
    data object DismissHatchResult : HatcheryUiEvent

    /** 결과 팝업의 [프로필로 쓰기]: 처음 얻은 공룡을 프로필로 (FN-SYS-006). */
    data object UseHatchedAsProfile : HatcheryUiEvent

    /** 1.1.3 가속 도구 버튼을 눌렀다. 있으면 확인 팝업, 0개면 상점 안내 팝업. */
    data class ItemClicked(val type: ItemType) : HatcheryUiEvent

    /** 확인 팝업의 [쓸래요]. */
    data object ConfirmUseItem : HatcheryUiEvent
    data object DismissDialog : HatcheryUiEvent

    /** 화면이 ON_START 됐다 → 자동 망치 오프라인 경과분을 정산하고 초당 5탭 연출을 시작한다. */
    data object ScreenStarted : HatcheryUiEvent

    /** 화면이 ON_STOP 됐다(앱이 백그라운드로 가거나 다른 화면으로 이동). 메모리 탭을 바로 저장한다. */
    data object ScreenStopped : HatcheryUiEvent
}

/** ViewModel → 화면 일회성 연출. 상태로 두면 같은 연출이 다시 재생될 수 있어 따로 보낸다. */
sealed interface HatcheryEffect {
    /** 탭이 받아들여졌다 → 눌림·흔들림·파티클. [strong] 이면 균열 단계가 바뀐 순간(강한 흔들림). */
    data class TapAccepted(val x: Float, val y: Float, val strong: Boolean) : HatcheryEffect

    /** 자동 망치가 쳤다(화면이 켜져 있을 때 초당 5번, 다시 들어왔을 때 한 번에). */
    data class AutoHammerHit(val strong: Boolean) : HatcheryEffect

    /** 부화 물약·부화 망치를 썼다 → 알 가운데서 크게 터지는 연출. */
    data object BoostApplied : HatcheryEffect
}
