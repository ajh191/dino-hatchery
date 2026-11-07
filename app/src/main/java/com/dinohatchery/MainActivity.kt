package com.dinohatchery

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dinohatchery.core.designsystem.DinoTheme
import com.dinohatchery.navigation.DinoApp
import dagger.hilt.android.AndroidEntryPoint

/** 단일 Activity. 모든 화면은 Compose + Navigation 으로 구성한다. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 라이트 테마 고정이므로 기기가 다크모드여도 시스템 바 아이콘을 어둡게 유지한다.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            DinoTheme {
                DinoApp()
            }
        }
    }
}
