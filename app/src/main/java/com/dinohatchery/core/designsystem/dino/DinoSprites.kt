package com.dinohatchery.core.designsystem.dino

import com.dinohatchery.core.designsystem.dino.sprite.AllosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.AnkylosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.ArchaeopteryxSprite
import com.dinohatchery.core.designsystem.dino.sprite.ArgentinosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.BrachiosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.CoelophysisSprite
import com.dinohatchery.core.designsystem.dino.sprite.CompsognathusSprite
import com.dinohatchery.core.designsystem.dino.sprite.DeinonychusSprite
import com.dinohatchery.core.designsystem.dino.sprite.DilophosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.DiplodocusSprite
import com.dinohatchery.core.designsystem.dino.sprite.EoraptorSprite
import com.dinohatchery.core.designsystem.dino.sprite.GallimimusSprite
import com.dinohatchery.core.designsystem.dino.sprite.GiganotosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.HerrerasaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.IguanodonSprite
import com.dinohatchery.core.designsystem.dino.sprite.KentrosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.KoreaceratopsSprite
import com.dinohatchery.core.designsystem.dino.sprite.KoreanosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.MamenchisaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.OviraptorSprite
import com.dinohatchery.core.designsystem.dino.sprite.PachycephalosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.ParasaurolophusSprite
import com.dinohatchery.core.designsystem.dino.sprite.PlateosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.ProtoceratopsSprite
import com.dinohatchery.core.designsystem.dino.sprite.SpinosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.StegosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.TherizinosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.TriceratopsSprite
import com.dinohatchery.core.designsystem.dino.sprite.TyrannosaurusSprite
import com.dinohatchery.core.designsystem.dino.sprite.VelociraptorSprite

/**
 * 코드로 그린 공룡 스프라이트 목록 — 도감 30종 전부, 도감 번호 순서.
 * 새 공룡은 sprite/ 에 파일을 추가하고 여기에 등록한다.
 */
object DinoSprites {
    val all: List<DinoSprite> = listOf(
        EoraptorSprite,
        CoelophysisSprite,
        PlateosaurusSprite,
        HerrerasaurusSprite,
        StegosaurusSprite,
        ArchaeopteryxSprite,
        CompsognathusSprite,
        KentrosaurusSprite,
        DilophosaurusSprite,
        AllosaurusSprite,
        DiplodocusSprite,
        MamenchisaurusSprite,
        BrachiosaurusSprite,
        VelociraptorSprite,
        IguanodonSprite,
        ProtoceratopsSprite,
        OviraptorSprite,
        GallimimusSprite,
        PachycephalosaurusSprite,
        KoreanosaurusSprite,
        TriceratopsSprite,
        AnkylosaurusSprite,
        ParasaurolophusSprite,
        TherizinosaurusSprite,
        DeinonychusSprite,
        KoreaceratopsSprite,
        TyrannosaurusSprite,
        SpinosaurusSprite,
        GiganotosaurusSprite,
        ArgentinosaurusSprite,
    )

    private val byId: Map<String, DinoSprite> = all.associateBy { it.speciesId }

    fun find(speciesId: String): DinoSprite? = byId[speciesId]
}
