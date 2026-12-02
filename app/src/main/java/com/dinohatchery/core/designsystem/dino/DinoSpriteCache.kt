package com.dinohatchery.core.designsystem.dino

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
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

    private data class Key(val speciesId: String, val pose: DinoPose)

    private val frames = ConcurrentHashMap<Key, ImageBitmap>()
    private val bounds = ConcurrentHashMap<Key, PixelBounds>()

    /** 프로필 얼굴용 프레임(64×64). 뺄 칸이 없는 공룡은 [frames] 의 IDLE_A 와 같은 그림이다. */
    private val faces = ConcurrentHashMap<String, ImageBitmap>()

    fun frame(context: Context, speciesId: String, pose: DinoPose): ImageBitmap? {
        frames[Key(speciesId, pose)]?.let { return it }
        val sheet = loadSheetFrames(context, speciesId)
        if (sheet != null) {
            sheet.forEach { (p, image) -> frames.putIfAbsent(Key(speciesId, p), image) }
            return frames[Key(speciesId, pose)]
        }
        val sprite = DinoSprites.find(speciesId) ?: return null
        val image = gridBitmap(DinoSpriteComposer.compose(sprite, pose), sprite.palette)
        return frames.putIfAbsent(Key(speciesId, pose), image) ?: image
    }

    /**
     * 프로필 얼굴로 자를 64×64 그림 (FN-SYS-006). PNG 시트가 있으면 그 IDLE_A, 없으면 [ProfileCrop.hiddenSlots] 를 뺀 격자.
     * 그림이 없는 공룡은 null.
     */
    fun face(context: Context, speciesId: String): ImageBitmap? {
        faces[speciesId]?.let { return it }
        val sprite = DinoSprites.find(speciesId) ?: return null
        val image = if (sprite.profileCrop.hiddenSlots.isEmpty()) {
            frame(context, speciesId, DinoPose.IDLE_A)
        } else {
            loadSheetFrames(context, speciesId)?.get(DinoPose.IDLE_A)
                ?: gridBitmap(DinoSpriteComposer.composeFace(sprite), sprite.palette)
        } ?: return null
        return faces.putIfAbsent(speciesId, image) ?: image
    }

    /**
     * 프로필 얼굴을 모두 미리 만들어 둔다 (D-316). 프로필 화면은 얼굴 30개를 한꺼번에 그리므로, 처음 열 때 메인 스레드에서 만들면
     * 화면이 멈춰 시트가 올라오는 애니메이션이 끊긴다. 느린 작업이라 백그라운드 스레드에서 부른다(캐시는 여러 스레드에서 써도 된다).
     */
    fun preloadFaces(context: Context) {
        DinoSprites.all.forEach { face(context, it.speciesId) }
    }

    /**
     * [frame] 의 불투명 픽셀 영역(러닝 게임 히트박스, 명세 11-2). 그리는 그림과 같은 비트맵에서 계산해 캐시한다.
     * 그림이 없거나 완전히 투명하면 null.
     */
    fun opaqueBounds(context: Context, speciesId: String, pose: DinoPose): PixelBounds? {
        val key = Key(speciesId, pose)
        bounds[key]?.let { return it }
        val bitmap = frame(context, speciesId, pose)?.asAndroidBitmap() ?: return null
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val found = DinoSpriteComposer.opaqueBounds(pixels, bitmap.width) ?: return null
        return bounds.putIfAbsent(key, found) ?: found
    }

    private fun gridBitmap(grid: List<String>, palette: DinoPalette): ImageBitmap {
        val size = DinoSpriteSpec.SIZE
        val pixels = DinoSpriteComposer.toArgb(grid, palette)
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /**
     * PNG 스프라이트 시트를 6칸으로 자른다([DinoSpriteSheet.frame]). 파일이 없거나(비트맵이 아닌 리소스 포함) 크기가 다르면 null.
     */
    @SuppressLint("DiscouragedApi")
    private fun loadSheetFrames(context: Context, speciesId: String): Map<DinoPose, ImageBitmap>? {
        val resId = context.resources.getIdentifier(RESOURCE_PREFIX + speciesId, "drawable", context.packageName)
        if (resId == 0) return null
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        // 비트맵으로 읽히지 않는 리소스(같은 이름의 벡터 xml 등)는 null → 격자 스프라이트를 쓴다.
        val sheet = BitmapFactory.decodeResource(context.resources, resId, options) ?: return null
        if (sheet.width != DinoSpriteSpec.SHEET_WIDTH || sheet.height != DinoSpriteSpec.SHEET_HEIGHT) {
            Log.w(TAG, "dino_$speciesId 스프라이트 시트 크기가 ${sheet.width}×${sheet.height} 예요 (${DinoSpriteSpec.SHEET_WIDTH}×${DinoSpriteSpec.SHEET_HEIGHT} 이어야 해요)")
            return null
        }
        val size = DinoSpriteSpec.SIZE
        val sheetPixels = IntArray(sheet.width * sheet.height)
        sheet.getPixels(sheetPixels, 0, sheet.width, 0, 0, sheet.width, sheet.height)
        return DinoPose.entries.associateWith { pose ->
            val pixels = DinoSpriteSheet.frame(sheetPixels, pose)
            Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    }
}
