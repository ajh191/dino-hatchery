package com.dinohatchery.core.designsystem.dino

import com.dinohatchery.core.designsystem.dino.sprite.BrachiosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.TriceratopsSprite
import com.dinohatchery.core.designsystem.dino.sprite.VelociraptorSprite

/**
 * 코드로 그린 공룡 스프라이트 목록. 지금은 샘플 3종(두 발·깃털 / 네 발·뿔 / 목 긴 네 발)이고
 * 나머지는 같은 방식으로 sprite/ 에 파일을 추가하고 여기에 등록한다.
 */
object DinoSprites {
    val all: List<DinoSprite> = listOf(VelociraptorSprite, TriceratopsSprite, BrachiosaurusSprite)

    private val byId: Map<String, DinoSprite> = all.associateBy { it.speciesId }

    fun find(speciesId: String): DinoSprite? = byId[speciesId]
}
