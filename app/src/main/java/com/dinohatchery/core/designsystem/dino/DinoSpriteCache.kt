package com.dinohatchery.core.designsystem.dino

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap

/**
 * (speciesId, pose) → 64×64 [ImageBitmap] 캐시 (명세 11-2, 결정 D-187).
 * 처음 필요할 때 한 번만 만든다. 순서:
 * 1. res/drawable-nodpi/dino_{id}.png 스프라이트 시트(가로 384 × 세로 64, 6칸)가 있으면 그 칸을 잘라 쓴다.
 * 2. 없으면 [DinoSprites] 의 문자 격자를 합쳐서 그린다.
 * 3. 둘 다 없으면 null (아직 도트를 그리지 않은 공룡).
 */
object DinoSpriteCache {
    private const val TAG = "DinoSpriteCache"
    private const val RESOURCE_PREFIX = "dino_"

    /** 반투명 픽셀은 이 알파 이상이면 불투명, 미만이면 투명으로 바꾼다. */
    private const val ALPHA_THRESHOLD = 0x80

    private data class Key(val speciesId: String, val pose: DinoPose)

    private val frames = ConcurrentHashMap<Key, ImageBitmap>()

    fun frame(context: Context, speciesId: String, pose: DinoPose): ImageBitmap? {
        frames[Key(speciesId, pose)]?.let { return it }
        val sheet = loadSheetFrames(context, speciesId)
        if (sheet != null) {
            sheet.forEach { (p, image) -> frames.putIfAbsent(Key(speciesId, p), image) }
            return frames[Key(speciesId, pose)]
        }
        val sprite = DinoSprites.find(speciesId) ?: return null
        val image = gridBitmap(sprite, pose)
        return frames.putIfAbsent(Key(speciesId, pose), image) ?: image
    }

    private fun gridBitmap(sprite: DinoSprite, pose: DinoPose): ImageBitmap {
        val size = DinoSpriteSpec.SIZE
        val pixels = DinoSpriteComposer.toArgb(DinoSpriteComposer.compose(sprite, pose), sprite.palette)
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /**
     * PNG 스프라이트 시트를 6칸으로 자른다. 파일이 없거나(그림이 아닌 placeholder xml 포함) 크기가 다르면 null.
     * 결정(D-187): 도구로 내보낸 PNG 에 반투명 픽셀이 섞여 있어도 도트 규칙(반투명 금지)을 지키도록 알파를 0 또는 255 로 맞춘다.
     */
    @SuppressLint("DiscouragedApi")
    private fun loadSheetFrames(context: Context, speciesId: String): Map<DinoPose, ImageBitmap>? {
        val resId = context.resources.getIdentifier(RESOURCE_PREFIX + speciesId, "drawable", context.packageName)
        if (resId == 0) return null
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        // 벡터 placeholder(xml)는 비트맵으로 읽히지 않아 null 이 된다 → 격자 스프라이트를 쓴다.
        val sheet = BitmapFactory.decodeResource(context.resources, resId, options) ?: return null
        if (sheet.width != DinoSpriteSpec.SHEET_WIDTH || sheet.height != DinoSpriteSpec.SHEET_HEIGHT) {
            Log.w(TAG, "dino_$speciesId 스프라이트 시트 크기가 ${sheet.width}×${sheet.height} 예요 (${DinoSpriteSpec.SHEET_WIDTH}×${DinoSpriteSpec.SHEET_HEIGHT} 이어야 해요)")
            return null
        }
        val size = DinoSpriteSpec.SIZE
        return DinoPose.entries.associateWith { pose ->
            val pixels = IntArray(size * size)
            sheet.getPixels(pixels, 0, size, pose.sheetIndex * size, 0, size, size)
            for (i in pixels.indices) {
                pixels[i] = if ((pixels[i] ushr 24) >= ALPHA_THRESHOLD) pixels[i] or (0xFF shl 24) else 0
            }
            Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    }
}
