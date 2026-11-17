package com.dinohatchery.core.designsystem.dino

/**
 * 도트 규칙 검사 (명세 11-1). 문제를 사람이 읽을 수 있는 문장 목록으로 돌려준다(없으면 빈 목록).
 * 단위 테스트가 모든 공룡·모든 포즈에 돌려서, 격자를 손으로 고쳐도 규칙이 깨지지 않게 지킨다.
 *
 * 결정(D-185): 자동으로 확인할 수 있는 규칙만 검사한다 — 64×64 크기, 팔레트 밖 문자, 8색 이하(볼터치 제외),
 * 반투명 없음, 고립 픽셀(8방향 이웃이 모두 투명) 없음, 바깥 테두리는 외곽선 문자뿐(1픽셀 외곽선).
 * 계단 모양·베개 명암 같은 눈으로 보는 규칙은 디버그 "공룡 도트 미리보기" 화면에서 확인한다.
 */
object DinoSpriteValidator {

    /**
     * 합친 프레임 격자 하나를 검사한다.
     * @param maxColors 볼터치를 뺀 최대 색 수. 기본은 명세의 8색 (테스트에서 세는 로직을 확인할 때만 바꾼다).
     */
    fun validateFrame(
        grid: List<String>,
        palette: DinoPalette,
        maxColors: Int = DinoSpriteSpec.MAX_COLORS,
    ): List<String> {
        val size = DinoSpriteSpec.SIZE
        val problems = mutableListOf<String>()
        if (grid.size != size) problems += "줄 수가 ${grid.size}개예요 ($size 줄이어야 해요)"
        grid.forEachIndexed { y, line ->
            if (line.length != size) problems += "${y}번째 줄이 ${line.length}글자예요 ($size 글자여야 해요)"
        }
        if (problems.isNotEmpty()) return problems

        val opaque = { x: Int, y: Int -> x in 0 until size && y in 0 until size && grid[y][x] != DinoPixel.TRANSPARENT }
        val unknown = sortedSetOf<Char>()
        for (y in 0 until size) {
            for (x in 0 until size) {
                val pixel = grid[y][x]
                if (pixel == DinoPixel.TRANSPARENT) continue
                if (palette.colorOf(pixel) == null) unknown += pixel

                val neighbors = (-1..1).sumOf { dy -> (-1..1).count { dx -> (dx != 0 || dy != 0) && opaque(x + dx, y + dy) } }
                if (neighbors == 0) problems += "($x, $y) 혼자 떨어진 픽셀이에요"

                val onEdge = !opaque(x + 1, y) || !opaque(x - 1, y) || !opaque(x, y + 1) || !opaque(x, y - 1)
                if (onEdge && pixel != DinoPixel.OUTLINE) problems += "($x, $y) 바깥 테두리인데 외곽선이 아니에요('$pixel')"
            }
        }
        if (unknown.isNotEmpty()) problems += "팔레트에 없는 문자가 있어요: ${unknown.joinToString()}"
        val colors = usedColors(grid, palette)
        if (colors.size > maxColors) problems += "색이 ${colors.size}개예요 (볼터치 빼고 ${maxColors}색 이하)"
        val translucent = (colors + listOfNotNull(palette.colorOf(DinoPixel.BLUSH))).filter { (it ushr 24) != 0xFFL }
        if (translucent.isNotEmpty()) problems += "반투명 색이 있어요: ${translucent.joinToString { "%08X".format(it) }}"
        return problems
    }

    /** 격자에 쓰인 색 수 (볼터치 제외, 같은 색은 한 번). */
    fun countColors(grid: List<String>, palette: DinoPalette): Int = usedColors(grid, palette).size

    private fun usedColors(grid: List<String>, palette: DinoPalette): Set<Long> =
        grid.flatMapTo(mutableSetOf()) { line ->
            line.filter { it != DinoPixel.BLUSH }.mapNotNull { palette.colorOf(it) }.asIterable()
        }

    /** 공룡 1종 전체: 6포즈가 모두 있는지, 레이어가 칸 밖으로 나가지 않는지, 포즈마다 [validateFrame]. */
    fun validateSprite(sprite: DinoSprite): List<String> {
        val size = DinoSpriteSpec.SIZE
        val problems = mutableListOf<String>()
        for (pose in DinoPose.entries) {
            val placements = sprite.poses[pose]
            if (placements.isNullOrEmpty()) {
                problems += "${sprite.speciesId} $pose: 포즈가 없어요"
                continue
            }
            placements.forEach { p ->
                val left = p.layer.x + p.dx
                val top = p.layer.y + p.dy
                if (left < 0 || top < 0 || left + p.layer.width > size || top + p.layer.height > size) {
                    problems += "${sprite.speciesId} $pose: ${p.slot} 레이어가 64×64 칸 밖으로 나가요"
                }
            }
            validateFrame(DinoSpriteComposer.compose(sprite, pose), sprite.palette)
                .forEach { problems += "${sprite.speciesId} $pose: $it" }
        }
        return problems
    }
}
