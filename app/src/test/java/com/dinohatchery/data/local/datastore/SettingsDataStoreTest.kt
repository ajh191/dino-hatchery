package com.dinohatchery.data.local.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.dinohatchery.domain.model.GameSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsDataStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.newStore() = SettingsDataStore(
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tmp.root, "test.preferences_pb") },
        ),
    )

    @Test
    fun `저장된 값이 없으면 명세 기본값(전부 ON)을 쓴다`() = runTest {
        val settings = newStore().settings.first()

        assertEquals(GameSettings(), settings)
    }

    @Test
    fun `바꾼 값이 저장된다`() = runTest {
        val store = newStore()

        store.setBgmEnabled(false)
        store.setVibrationEnabled(false)
        store.setSfxVolume(0.3f)

        val settings = store.settings.first()
        assertFalse(settings.bgmEnabled)
        assertFalse(settings.vibrationEnabled)
        assertEquals(0.3f, settings.sfxVolume, 0f)
    }

    @Test
    fun `알림 권한을 물어봤는지는 처음엔 false 이고 기록하면 true 다`() = runTest {
        val store = newStore()
        assertFalse(store.notificationPermissionAsked.first())

        store.setNotificationPermissionAsked()

        assertTrue(store.notificationPermissionAsked.first())
        assertEquals(GameSettings(), store.settings.first()) // 사용자 설정은 그대로
    }

    @Test
    fun `음량은 0~1 범위로 잘라서 저장한다`() = runTest {
        val store = newStore()

        store.setBgmVolume(1.7f)
        store.setSfxVolume(-0.2f)

        val settings = store.settings.first()
        assertEquals(1f, settings.bgmVolume, 0f)
        assertEquals(0f, settings.sfxVolume, 0f)
    }

    @Test
    fun `플레이 캐릭터는 처음엔 고른 적이 없고 고르면 저장된다`() = runTest {
        val store = newStore()
        assertEquals(null, store.playCharacterId.first())

        store.setPlayCharacterId("triceratops")

        assertEquals("triceratops", store.playCharacterId.first())
        assertEquals(GameSettings(), store.settings.first()) // 환경 설정은 그대로
    }
}
