package com.dinohatchery.feature.hatchery

import com.dinohatchery.domain.model.CrackStage
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.HatchProgress
import com.dinohatchery.domain.model.HatchResult

/** 부화대 위 알 (1.1.1~1.1.2). */
data class IncubatorEggUi(
    val eggId: Long,
    val grade: EggGrade,
    val colorVariant: Int,
    val progress: HatchProgress,
) {
    val remainingTaps: Int get() = progress.remainingTaps
    val totalTaps: Int get() = progress.totalTaps
    val crackStage: CrackStage get() = progress.crackStage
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
    /** 부화대 알의 부화 처리가 실패했다 → 알을 다시 두드리면 다시 시도한다(D-112). */
    val hatchFailed: Boolean = false,
) {
    /** 1.2.1: 부화대가 비어 있을 때만 알을 올릴 수 있다. */
    val canPlaceEgg: Boolean get() = !isLoading && incubatorEgg == null && !isHatching
}

/** 화면 → ViewModel (단방향 데이터 흐름). */
sealed interface HatcheryUiEvent {
    /** 알을 눌렀다. [x], [y] 는 알 영역 안의 좌표(px) — 파티클 위치용. 멀티터치는 손가락마다 한 번씩. */
    data class EggTapped(val x: Float, val y: Float) : HatcheryUiEvent

    data object OpenEggSheet : HatcheryUiEvent
    data object DismissEggSheet : HatcheryUiEvent
    data class PlaceEgg(val eggId: Long) : HatcheryUiEvent
    data object DismissHatchResult : HatcheryUiEvent

    /** 화면이 ON_STOP 됐다(앱이 백그라운드로 가거나 다른 화면으로 이동). 메모리 탭을 바로 저장한다. */
    data object ScreenStopped : HatcheryUiEvent
}

/** ViewModel → 화면 일회성 연출. 상태로 두면 같은 연출이 다시 재생될 수 있어 따로 보낸다. */
sealed interface HatcheryEffect {
    /** 탭이 받아들여졌다 → 눌림·흔들림·파티클. [strong] 이면 균열 단계가 바뀐 순간(강한 흔들림). */
    data class TapAccepted(val x: Float, val y: Float, val strong: Boolean) : HatcheryEffect
}
