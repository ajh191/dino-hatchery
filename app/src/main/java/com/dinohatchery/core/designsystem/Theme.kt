package com.dinohatchery.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DinoLightColors = lightColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = CoralContainer,
    onPrimaryContainer = OnCoralContainer,
    secondary = Leaf,
    onSecondary = Color.White,
    secondaryContainer = LeafContainer,
    onSecondaryContainer = OnLeafContainer,
    tertiary = Sky,
    onTertiary = Color.White,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = OnSkyContainer,
    background = Cream,
    onBackground = Cocoa,
    surface = Color.White,
    onSurface = Cocoa,
    surfaceVariant = CreamVariant,
    onSurfaceVariant = CocoaVariant,
    surfaceContainer = CreamVariant,
    outline = Sand,
    outlineVariant = Sand,
    error = Berry,
    onError = Color.White,
)

/**
 * 앱 전체 테마. 결정: 다크모드는 미지원(명세 8절)이라 시스템 설정과 관계없이 라이트 색만 쓴다.
 */
@Composable
fun DinoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DinoLightColors,
        typography = DinoTypography,
        shapes = DinoShapes,
        content = content,
    )
}
