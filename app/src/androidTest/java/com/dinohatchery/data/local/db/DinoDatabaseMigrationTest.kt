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
 * 2 → 3 (D-235): 13절 표 4개(quiz_day, daily_mission, daily_bonus, milestone)만 생기고, 진행 데이터는 그대로 남는다.
 * 3 → 4 (D-239): 다이아가 무료(freeDiamond)·유료(paidDiamond)로 나뉜다. 예전 다이아는 무료 다이아가 되고 합계는 그대로다.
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

    @Test
    fun 버전_2에서_3으로_올리면_13절_표가_생기고_진행_데이터는_남는다() {
        helper.createDatabase(TEST_DB, 2).apply {
            execSQL("INSERT INTO wallet (id, gold, diamond) VALUES (0, 2500, 80)")
            execSQL("INSERT INTO mini_game_record (gameType, bestScore) VALUES ('RUNNER', 812)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true)

        db.query("SELECT gold, diamond FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(2500L, it.getLong(0))
            assertEquals(80L, it.getLong(1))
        }
        db.query("SELECT bestScore FROM mini_game_record WHERE gameType = 'RUNNER'").use {
            it.moveToFirst()
            assertEquals(812L, it.getLong(0))
        }
        listOf("quiz_day", "daily_mission", "daily_bonus", "milestone").forEach { table ->
            db.query("SELECT COUNT(*) FROM $table").use {
                it.moveToFirst()
                assertEquals(table, 0, it.getInt(0))
            }
        }
        // 같은 문제·같은 단계는 한 번만(기본 키).
        db.execSQL("INSERT INTO quiz_day (dateKey, questionIndex, answered, correct) VALUES ('2026-11-22', 0, 1, 1)")
        db.execSQL("INSERT OR IGNORE INTO quiz_day (dateKey, questionIndex, answered, correct) VALUES ('2026-11-22', 0, 1, 0)")
        db.query("SELECT COUNT(*), MAX(correct) FROM quiz_day").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
            assertEquals(1, it.getInt(1))
        }
        db.close()
    }

    @Test
    fun 버전_3에서_4로_올리면_다이아_합계가_그대로고_모두_무료_다이아다() {
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL("INSERT INTO wallet (id, gold, diamond) VALUES (0, 2383, 77)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 4, true)

        db.query("SELECT gold, freeDiamond, paidDiamond FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(2383L, it.getLong(0))
            assertEquals(77L, it.getLong(1))
            assertEquals(0L, it.getLong(2))
        }
        db.query("SELECT COUNT(*) FROM purchase").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        // 차감은 무료 다이아부터(WalletDao.spendDiamond 와 같은 문장).
        db.execSQL("UPDATE wallet SET paidDiamond = 100 WHERE id = 0")
        db.execSQL(
            "UPDATE wallet SET paidDiamond = paidDiamond - MAX(0, 90 - freeDiamond), freeDiamond = MAX(0, freeDiamond - 90) " +
                "WHERE id = 0 AND freeDiamond + paidDiamond >= 90",
        )
        db.query("SELECT freeDiamond, paidDiamond FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(0L, it.getLong(0))
            assertEquals(87L, it.getLong(1))
        }
        db.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
