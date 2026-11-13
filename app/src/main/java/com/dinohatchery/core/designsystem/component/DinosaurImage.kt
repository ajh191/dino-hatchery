package com.dinohatchery.core.designsystem.component

import android.annotation.SuppressLint
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.dinohatchery.R

/**
 * 공룡 그림. [imageRes] 는 DinosaurSpecies.imageRes (예: "dino_velociraptor").
 * @param silhouette true 면 검은 실루엣(미획득 공룡, FN-DOCK-001).
 * @param grayscale true 면 흑백(고를 수 없는 공룡: 탐험 중, FN-GAME-003). [silhouette] 가 우선이다.
 */
@Composable
fun DinosaurImage(
    imageRes: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    silhouette: Boolean = false,
    grayscale: Boolean = false,
) {
    Image(
        painter = painterResource(rememberDrawableIdByName(imageRes, fallback = R.drawable.ic_tab_dex)),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        colorFilter = when {
            silhouette -> ColorFilter.tint(Color.Black)
            grayscale -> GrayscaleFilter
            else -> null
        },
    )
}

private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * 리소스 이름 → drawable id. 없으면 [fallback].
 * 결정: 도메인 모델이 이름만 들고 있어서(D-025) 이름으로 찾는다. placeholder 를 같은 이름의 PNG/WebP 로
 * 바꿔도 코드 수정이 없다. 릴리스 축소에서 지워지지 않도록 res/raw/keep.xml 에 dino_* 를 보존한다.
 */
@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@Composable
@DrawableRes
fun rememberDrawableIdByName(name: String, @DrawableRes fallback: Int): Int {
    val context = LocalContext.current
    return remember(name, fallback) {
        context.resources.getIdentifier(name, "drawable", context.packageName).takeIf { it != 0 } ?: fallback
    }
}
