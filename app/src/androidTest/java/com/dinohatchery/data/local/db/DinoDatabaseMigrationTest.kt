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
 * 3 → 5 / 4 → 5 (D-242): 유료 다이아를 없앴다. 4 의 무료·유료 다이아는 합계로 diamond 한 칸에 남고 purchase 표는 지워진다.
 * 5 → 6 (D-290): 16절 호감도 표(affection, daily_pet)가 생기고, 이미 보유한 공룡은 하트 1 로 시작한다.
 * 6 → 7 (D-309): 프로필 공룡 표(profile)만 생기고(행 없음 = 벨로키랍토르), 진행 데이터는 그대로 남는다.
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
    fun 버전_3에서_5로_올리면_모양이_같아_진행_데이터가_그대로다() {
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL("INSERT INTO wallet (id, gold, diamond) VALUES (0, 2383, 77)")
            execSQL("INSERT INTO milestone (milestoneId, achievedAt, claimed) VALUES ('run_500', 100, 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 5, true, *DatabaseMigrations.ALL)

        db.query("SELECT gold, diamond FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(2383L, it.getLong(0))
            assertEquals(77L, it.getLong(1))
        }
        db.query("SELECT claimed FROM milestone WHERE milestoneId = 'run_500'").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun 버전_4에서_5로_올리면_다이아_합계가_한_칸에_남고_구매_표가_지워진다() {
        helper.createDatabase(TEST_DB, 4).apply {
            execSQL("INSERT INTO wallet (id, gold, freeDiamond, paidDiamond) VALUES (0, 1200, 40, 60)")
            execSQL(
                "INSERT INTO purchase (purchaseToken, productId, diamonds, purchasedAt, state) " +
                    "VALUES ('token-1', 'dia_small', 60, 100, 'CONSUMED')",
            )
            execSQL("INSERT INTO owned_dinosaur (speciesId, count, firstObtainedAt) VALUES ('velociraptor', 3, 100)")
            close()
        }

        // 스키마가 5.json 과 같은지 + purchase 표가 남아 있지 않은지(validateDroppedTables)까지 확인한다.
        val db = helper.runMigrationsAndValidate(TEST_DB, 5, true, *DatabaseMigrations.ALL)

        db.query("SELECT gold, diamond FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(1200L, it.getLong(0))
            assertEquals(100L, it.getLong(1))
        }
        db.query("SELECT count FROM owned_dinosaur WHERE speciesId = 'velociraptor'").use {
            it.moveToFirst()
            assertEquals(3, it.getInt(0))
        }
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'purchase'").use {
            assertEquals(0, it.count)
        }
        db.close()
    }

    @Test
    fun 버전_5에서_6으로_올리면_이미_보유한_공룡은_하트_1로_시작하고_진행_데이터는_남는다() {
        helper.createDatabase(TEST_DB, 5).apply {
            execSQL("INSERT INTO wallet (id, gold, diamond) VALUES (0, 2383, 77)")
            execSQL("INSERT INTO owned_dinosaur (speciesId, count, firstObtainedAt) VALUES ('velociraptor', 2, 100)")
            execSQL("INSERT INTO owned_dinosaur (speciesId, count, firstObtainedAt) VALUES ('triceratops', 1, 200)")
            execSQL("INSERT INTO item_inventory (itemType, count) VALUES ('POTION', 3)")
            close()
        }

        // 스키마가 6.json 과 같은지까지 확인한다(affection · daily_pet 표).
        val db = helper.runMigrationsAndValidate(TEST_DB, 6, true, *DatabaseMigrations.ALL)

        db.query("SELECT speciesId, points, level, rewardedLevel FROM affection ORDER BY speciesId").use {
            val rows = mutableListOf<String>()
            while (it.moveToNext()) rows += "${it.getString(0)}:${it.getInt(1)}:${it.getInt(2)}:${it.getInt(3)}"
            assertEquals(listOf("triceratops:0:1:1", "velociraptor:0:1:1"), rows)
        }
        db.query("SELECT COUNT(*) FROM daily_pet").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT gold, diamond FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(2383L, it.getLong(0))
            assertEquals(77L, it.getLong(1)) // 하트 1 에는 단계 보상이 없다 → 다이아 그대로
        }
        db.query("SELECT count FROM item_inventory WHERE itemType = 'POTION'").use {
            it.moveToFirst()
            assertEquals(3, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun 버전_3에서_6까지_한_번에_올려도_보유_공룡은_하트_1이다() {
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL("INSERT INTO owned_dinosaur (speciesId, count, firstObtainedAt) VALUES ('velociraptor', 1, 100)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 6, true, *DatabaseMigrations.ALL)

        db.query("SELECT level FROM affection WHERE speciesId = 'velociraptor'").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun 버전_6에서_7로_올리면_프로필_표가_비어_있고_진행_데이터는_남는다() {
        helper.createDatabase(TEST_DB, 6).apply {
            execSQL("INSERT INTO wallet (id, gold, diamond) VALUES (0, 2052, 50)")
            execSQL("INSERT INTO owned_dinosaur (speciesId, count, firstObtainedAt) VALUES ('triceratops', 1, 200)")
            execSQL("INSERT INTO affection (speciesId, points, level, rewardedLevel) VALUES ('triceratops', 27, 3, 3)")
            close()
        }

        // 스키마가 7.json 과 같은지까지 확인한다(profile 표).
        val db = helper.runMigrationsAndValidate(TEST_DB, 7, true, *DatabaseMigrations.ALL)

        db.query("SELECT COUNT(*) FROM profile").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT gold FROM wallet WHERE id = 0").use {
            it.moveToFirst()
            assertEquals(2052L, it.getLong(0))
        }
        db.query("SELECT points, level FROM affection WHERE speciesId = 'triceratops'").use {
            it.moveToFirst()
            assertEquals(27, it.getInt(0))
            assertEquals(3, it.getInt(1))
        }
        db.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
