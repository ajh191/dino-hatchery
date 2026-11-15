package com.dinohatchery.data.local.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * DB 마이그레이션 (app/schemas 의 스키마 JSON 으로 검증).
 * 1 → 2 (D-182): 광고 시청 횟수 표만 지우고, 아이의 진행 데이터는 그대로 남는다.
 */
@RunWith(AndroidJUnit4::class)
class DinoDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), DinoDatabase::class.java)

    @Test
    fun 버전_1에서_2로_올리면_광고_표만_지워지고_진행_데이터는_남는다() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL("INSERT INTO wallet (id, gold, diamond) VALUES (0, 1710, 50)")
            execSQL("INSERT INTO owned_dinosaur (speciesId, count, firstObtainedAt) VALUES ('velociraptor', 2, 100)")
            execSQL("INSERT INTO egg (eggId, grade, colorVariant, source, acquiredAt) VALUES (7, 'RARE', 1, 'SHOP', 200)")
            execSQL("INSERT INTO ad_watch (dateKey, count) VALUES ('2026-11-15', 3)")
            close()
        }

        // 스키마가 2.json 과 같은지 + 지운 표가 남아 있지 않은지(validateDroppedTables)까지 확인한다.
        val db = helper.runMigrationsAndValidate(TEST_DB, 2, true)

        db.query("SELECT gold, diamond FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(1710L, it.getLong(0))
            assertEquals(50L, it.getLong(1))
        }
        db.query("SELECT count FROM owned_dinosaur WHERE speciesId = 'velociraptor'").use {
            it.moveToFirst()
            assertEquals(2, it.getInt(0))
        }
        db.query("SELECT eggId, grade FROM egg").use {
            it.moveToFirst()
            assertEquals(7L, it.getLong(0))
            assertEquals("RARE", it.getString(1))
        }
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'ad_watch'").use {
            assertEquals(0, it.count)
        }
        db.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
