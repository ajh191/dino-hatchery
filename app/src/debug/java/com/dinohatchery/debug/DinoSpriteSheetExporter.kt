package com.dinohatchery.debug

import android.content.Context
import android.graphics.Bitmap
import com.dinohatchery.core.designsystem.dino.DinoSpriteSheet
import com.dinohatchery.core.designsystem.dino.DinoSprites
import java.io.File

/**
 * 디버그 전용 "스프라이트 시트 PNG 내보내기" (결정 D-217).
 *
 * - 파일: 30종 각각 `dino_{id}.png` — 가로 384 × 세로 64, 64×64 칸 6개(IDLE_A, IDLE_B, RUN_A, RUN_B, JUMP, SLIDE),
 *   PNG(무손실), 투명 배경, 모든 픽셀 완전 불투명 또는 완전 투명(안티앨리어싱 없음).
 * - 그림: 코드 격자 스프라이트(`sprite/{이름}Sprite.kt`)가 원본이다([DinoSpriteSheet.compose]).
 * - 위치: 앱 전용 외부 저장소 `Android/data/com.dinohatchery/files/sprite_sheets/` (저장 권한 불필요).
 *   `adb pull /sdcard/Android/data/com.dinohatchery/files/sprite_sheets/` 로 꺼내 Aseprite 등으로 다듬고
 *   `app/src/main/res/drawable-nodpi/` 에 같은 이름으로 넣으면 앱이 그 그림을 먼저 쓴다(docs/ASSETS.md).
 */
object DinoSpriteSheetExporter {
    const val DIRECTORY = "sprite_sheets"
    private const val PNG_QUALITY = 100 // PNG 는 무손실이라 무시되지만 명시한다.

    data class Result(val directory: File, val fileCount: Int)

    fun exportAll(context: Context): Result {
        val root = context.getExternalFilesDir(null) ?: context.filesDir
        val directory = File(root, DIRECTORY).apply { mkdirs() }
        DinoSprites.all.forEach { sprite ->
            val bitmap = Bitmap.createBitmap(
                DinoSpriteSheet.compose(sprite),
                DinoSpriteSheet.WIDTH,
                DinoSpriteSheet.HEIGHT,
                Bitmap.Config.ARGB_8888,
            )
            File(directory, "dino_${sprite.speciesId}.png").outputStream().use { out ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, out)) { "${sprite.speciesId} PNG 저장 실패" }
            }
            bitmap.recycle()
        }
        return Result(directory, DinoSprites.all.size)
    }
}
