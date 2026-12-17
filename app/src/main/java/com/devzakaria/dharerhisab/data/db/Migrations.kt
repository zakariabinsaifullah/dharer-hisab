package com.devzakaria.dharerhisab.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Version 2 adds per-record reminder settings. Existing records keep everything they had. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `reminders` (
                `debt_id` TEXT NOT NULL,
                `days_before` INTEGER,
                `on_due_date` INTEGER NOT NULL,
                `overdue_every_days` INTEGER,
                `custom_date` INTEGER,
                `last_notified` INTEGER,
                PRIMARY KEY(`debt_id`),
                FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )""",
        )
    }
}
