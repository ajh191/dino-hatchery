package com.dinohatchery.debug

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder

/**
 * 릴리스 빌드용 빈 사운드 테스트 (명세 14-7: 디버그 빌드에서만 보인다). 디버그 빌드는 src/debug 의 같은 이름 파일을 쓴다.
 * 입구 버튼도 화면도 없다.
 */
@Suppress("UnusedReceiverParameter")
fun NavController.navigateToSoundTest() = Unit

@Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER")
fun NavGraphBuilder.soundTestScreen(onBackClick: () -> Unit) = Unit

@Suppress("UNUSED_PARAMETER")
@Composable
fun SoundTestEntry(onClick: () -> Unit, modifier: Modifier = Modifier) = Unit
