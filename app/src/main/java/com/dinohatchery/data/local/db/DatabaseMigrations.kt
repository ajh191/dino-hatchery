package com.dinohatchery.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 손으로 쓴 DB 마이그레이션 (자동 마이그레이션으로 안 되는 것만).
 *
 * 결정(D-242): 유료 다이아(FN-SHOP-004)를 없앴다(명세 9절: 앱 안 결제 금지). DB 4 는 그 기능이 있던 버전이고,
 * DB 5 는 다시 DB 3 과 같은 모양이다(wallet.diamond 한 칸, purchase 표 없음).
 */
object DatabaseMigrations {

    /** 3 → 5: 3 과 5 는 모양이 같아 할 일이 없다. 4 를 거치지 않고 바로 올린다. */
    val MIGRATION_3_5 = object : Migration(3, 5) {
        override fun migrate(db: SupportSQLiteDatabase) = Unit
    }

    /**
     * 4 → 5: 무료·유료 다이아를 다시 한 칸(diamond)으로 합치고 구매 기록 표를 지운다.
     * 합계(free + paid)를 그대로 남긴다 → 아이가 보던 다이아 수가 바뀌지 않는다.
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `wallet_new` (`id` INTEGER NOT NULL, `gold` INTEGER NOT NULL, " +
                    "`diamond` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL("INSERT INTO `wallet_new` (`id`, `gold`, `diamond`) SELECT `id`, `gold`, `freeDiamond` + `paidDiamond` FROM `wallet`")
            db.execSQL("DROP TABLE `wallet`")
            db.execSQL("ALTER TABLE `wallet_new` RENAME TO `wallet`")
            db.execSQL("DROP TABLE IF EXISTS `purchase`")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_3_5, MIGRATION_4_5)
}
