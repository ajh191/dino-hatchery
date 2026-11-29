package com.dinohatchery.core.sound

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 공통 UI 소리 (명세 14-4: ui_tap · ui_back · ui_tab · ui_popup · ui_toggle · ui_soft_error).
 * 결정(D-260): 디자인 시스템 컴포넌트(큰 버튼, 팝업, 뒤로 가기 상단 바, 하단 탭, 설정 스위치)가 직접 낸다 → 화면마다 소리 코드를 넣지 않는다.
 * 앱 루트(MainActivity)가 SoundManager 로 연결하고, 미리보기·UI 테스트에서는 기본값(아무 소리 없음)이다.
 */
fun interface UiSoundPlayer {
    fun play(key: SoundKey)

    companion object {
        val Silent = UiSoundPlayer { }
    }
}

val LocalUiSound = staticCompositionLocalOf { UiSoundPlayer.Silent }

/** 팝업이 열릴 때 나는 소리. */
enum class PopupSound(val key: SoundKey?) {
    /** 보통 팝업 (ui_popup). */
    OPEN(SoundKey.UI_POPUP),

    /** 재화 부족·아이템 없음 같은 부드러운 안내 (ui_soft_error, 꾸중처럼 들리지 않게). */
    SOFT_ERROR(SoundKey.UI_SOFT_ERROR),

    /** 호감도 하트 단계 상승 축하 팝업 (jingle_affection_up, 16-3). */
    AFFECTION_UP(SoundKey.JINGLE_AFFECTION_UP),

    /** 팝업 자체 소리가 따로 있을 때(부화 결과·미니게임 결과는 징글). */
    NONE(null),
}

/** 이 컴포저블이 화면에 들어올 때 한 번 [sound] 를 낸다(팝업 열림). */
@Composable
fun PlayOnAppear(sound: PopupSound) {
    val player = LocalUiSound.current
    LaunchedEffect(Unit) { sound.key?.let(player::play) }
}

/** 클릭 처리에 UI 소리를 붙인다. */
@Composable
fun withUiSound(key: SoundKey, onClick: () -> Unit): () -> Unit {
    val player = LocalUiSound.current
    return {
        player.play(key)
        onClick()
    }
}
