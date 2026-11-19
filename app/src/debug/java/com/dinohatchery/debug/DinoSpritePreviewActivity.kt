package com.dinohatchery.debug

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dinohatchery.core.designsystem.DinoTheme

/**
 * 디버그 빌드 전용 "공룡 도트 미리보기" (명세 11절 작업 확인용).
 * 결정(D-188): 게임 화면 흐름(Hilt·내비게이션·시작 화면)과 섞지 않으려고 debug 소스 세트의 별도 Activity 로 둔다.
 * 디버그 빌드에서만 런처 아이콘 "도트 미리보기" 가 생기고 릴리스 빌드에는 코드·문구·아이콘이 모두 없다.
 */
class DinoSpritePreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val exportOnStart = savedInstanceState == null && intent.getBooleanExtra(EXTRA_EXPORT_SHEETS, false)
        setContent {
            DinoTheme {
                DinoSpritePreviewScreen(exportOnStart = exportOnStart)
            }
        }
    }

    companion object {
        /** adb: am start -n com.dinohatchery/.debug.DinoSpritePreviewActivity --ez export_sheets true */
        const val EXTRA_EXPORT_SHEETS = "export_sheets"
    }
}
