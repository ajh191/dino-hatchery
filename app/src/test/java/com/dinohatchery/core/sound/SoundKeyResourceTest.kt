package com.dinohatchery.core.sound

import com.dinohatchery.data.asset.DinosaurCatalogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * 명세 14-6: 모든 소리는 SoundKey 한 곳에 등록하고, 파일 이름은 키와 똑같이.
 * SoundKey ↔ res/raw 파일 이름이 하나라도 어긋나면 실패하고, 빠진·남는 파일 목록을 출력한다.
 * (파일이 빠져도 앱은 멈추지 않지만 — SoundManager 가 조용히 넘어간다 — 출시 전에는 모두 있어야 한다.)
 */
class SoundKeyResourceTest {

    /** 단위 테스트의 작업 폴더는 app 모듈이다. */
    private val rawDir = File("src/main/res/raw")
    private val assetsDir = File("src/main/assets")

    private fun rawFileNames(): Set<String> {
        assertTrue("res/raw 폴더가 없어요: ${rawDir.absolutePath}", rawDir.isDirectory)
        return rawDir.listFiles().orEmpty()
            .filter { it.extension == "ogg" }
            .map { it.nameWithoutExtension }
            .toSet()
    }

    @Test
    fun `SoundKey 의 모든 파일이 res raw 에 있고 남는 소리 파일도 없다`() {
        val expected = SoundKey.allResourceNames
        val actual = rawFileNames()
        val missing = (expected - actual).sorted()
        val extra = (actual - expected).sorted()
        if (missing.isNotEmpty() || extra.isNotEmpty()) {
            val report = buildString {
                if (missing.isNotEmpty()) appendLine("res/raw 에 없는 파일 ${missing.size}개: ${missing.joinToString { "$it.ogg" }}")
                if (extra.isNotEmpty()) appendLine("SoundKey 에 없는 파일 ${extra.size}개: ${extra.joinToString { "$it.ogg" }}")
            }
            println(report)
            fail(report)
        }
    }

    @Test
    fun `파일 이름은 소문자와 밑줄만 쓰고 키끼리 겹치지 않는다`() {
        val names = SoundKey.entries.flatMap { it.resourceNames }
        assertEquals("같은 파일 이름을 두 키가 쓰고 있어요", names.size, names.toSet().size)
        names.forEach { assertTrue("$it: 소문자_밑줄 규칙", Regex("[a-z][a-z0-9_]*").matches(it)) }
    }

    @Test
    fun `명세 14절 소리 수 - 효과음 62 징글 10 목소리 6 울음 30 BGM 4`() {
        fun files(kind: SoundKind) = SoundKey.entries.filter { it.kind == kind }.sumOf { it.resourceNames.size }
        assertEquals(62, files(SoundKind.SFX))
        assertEquals(10, files(SoundKind.JINGLE))
        assertEquals(6, files(SoundKind.VOICE))
        assertEquals(30, files(SoundKind.ROAR))
        assertEquals(4, files(SoundKind.BGM))
        assertEquals(listOf("egg_tap_1", "egg_tap_2", "egg_tap_3"), SoundKey.EGG_TAP.resourceNames)
    }

    @Test
    fun `도감 30종 모두 울음소리 키와 목소리 그룹 피치가 있다`() {
        val species = DinosaurCatalogParser.parse(File(assetsDir, "dinosaurs.json").readText())
        val voices = VoiceProfileParser.parse(File(assetsDir, VoiceProfileParser.ASSET_FILE_NAME).readText())
        assertEquals(30, species.size)
        species.forEach { s ->
            val roar = SoundKey.roarFor(s.id)
            assertNotNull("${s.id}: roar 키가 없어요", roar)
            assertEquals(s.soundRes, roar!!.baseName)
            val voice = voices[s.id]
            assertNotNull("${s.id}: voices.json 에 목소리 그룹이 없어요", voice)
            assertEquals(SoundKind.VOICE, voice!!.group.kind)
            assertTrue("${s.id}: 피치 ${voice.rate}", voice.rate in 0.5f..2.0f)
        }
        // 작은 공룡일수록 높게: 같은 그룹(chirp)에서 시조새(0.5m) > 갈리미무스(6m).
        assertTrue(voices.getValue("archaeopteryx").rate > voices.getValue("gallimimus").rate)
    }

    @Test
    fun `목록에 없는 공룡은 울음 키가 없다 - 목소리 그룹으로 대신 낸다`() {
        assertEquals(null, SoundKey.roarFor("unknownosaurus"))
        assertEquals(SoundKey.VOICE_HONK, SoundKey.voiceFor("honk"))
        assertEquals(null, SoundKey.voiceFor("meow"))
    }

    @Test
    fun `장면마다 공통 묶음과 그 장면 묶음만 미리 불러온다`() {
        SoundScene.entries.forEach { scene ->
            scene.bgm?.let { assertEquals(SoundKind.BGM, it.kind) }
            scene.preloadKeys.forEach { key ->
                assertTrue("${scene.name}: ${key.name}", key.bundle == SoundBundle.COMMON || key.bundle in scene.bundles)
            }
        }
        assertTrue(SoundKey.RUN_JUMP in SoundScene.RUNNER.preloadKeys)
        assertTrue(SoundKey.RUN_JUMP !in SoundScene.MAIN.preloadKeys)
        assertTrue(SoundKey.EGG_TAP in SoundScene.MAIN.preloadKeys)
        assertTrue(SoundKey.EGG_TAP !in SoundScene.METEOR.preloadKeys)
        assertTrue(SoundKey.UI_TAP in SoundScene.METEOR.preloadKeys)
    }

    @Test
    fun `시작 화면만 배경 음악이 없고 다른 장면은 모두 곡이 있다`() {
        assertEquals(null, SoundScene.START.bgm)
        assertEquals(listOf(SoundScene.START), SoundScene.entries.filter { it.bgm == null })
        // 시작 화면에서 부화장으로 들어갈 때 효과음을 다시 읽지 않는다.
        assertEquals(SoundScene.MAIN.preloadKeys, SoundScene.START.preloadKeys)
    }
}
