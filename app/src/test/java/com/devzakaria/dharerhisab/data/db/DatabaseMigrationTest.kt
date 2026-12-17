package com.devzakaria.dharerhisab.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Every schema upgrade must keep users' records. One test per migration. */
@RunWith(RobolectricTestRunner::class)
class DatabaseMigrationTest {

    private val name = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), DharerHisabDatabase::class.java)

    @Test
    fun `1 to 2 keeps every record and adds reminders`() = runTest {
        helper.createDatabase(name, 1).apply {
            execSQL("INSERT INTO people VALUES ('p1','Rahim',NULL,NULL,NULL,NULL,0,1,1)")
            execSQL("INSERT INTO debts VALUES ('d1','p1','lent',100000,'BDT',20000,20010,NULL,NULL,NULL,0,NULL,1,1)")
            execSQL("INSERT INTO repayments VALUES ('r1','d1',40000,20005,'cash',NULL,NULL,2,2)")
            close()
        }

        // Validates the migrated schema against the exported 2.json.
        helper.runMigrationsAndValidate(name, 2, true, MIGRATION_1_2).close()

        val db = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), DharerHisabDatabase::class.java, name)
            .addMigrations(*DharerHisabDatabase.MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val summary = db.debtDao().observeSummaries().first().single()
        assertThat(summary.personName).isEqualTo("Rahim")
        assertThat(summary.debt.amountMinor).isEqualTo(100_000)
        assertThat(summary.repaidMinor).isEqualTo(40_000)
        assertThat(db.reminderDao().getAll()).isEmpty()
        db.close()
    }
}
