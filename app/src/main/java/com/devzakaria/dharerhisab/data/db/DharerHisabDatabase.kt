package com.devzakaria.dharerhisab.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Schema history is exported to app/schemas. Every schema change needs a new version, a Migration
 * and a migration test. Destructive fallback is never allowed: it would erase users' records.
 */
@Database(
    entities = [PersonEntity::class, DebtEntity::class, RepaymentEntity::class, ReminderEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(LedgerConverters::class)
abstract class DharerHisabDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun debtDao(): DebtDao
    abstract fun repaymentDao(): RepaymentDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        const val NAME = "dharer_hisab.db"

        /** Every migration, oldest first. Each one has a test in DatabaseMigrationTest. */
        val MIGRATIONS = arrayOf(MIGRATION_1_2)
    }
}
