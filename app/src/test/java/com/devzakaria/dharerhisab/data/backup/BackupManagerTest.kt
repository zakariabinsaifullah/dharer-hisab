package com.devzakaria.dharerhisab.data.backup

import androidx.test.core.app.ApplicationProvider
import com.devzakaria.dharerhisab.data.repository.RepositoryTestBase
import com.devzakaria.dharerhisab.data.repository.RoomReminderRepository
import com.devzakaria.dharerhisab.domain.ledger.BalanceCalculator
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.devzakaria.dharerhisab.domain.model.Direction
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class BackupManagerTest : RepositoryTestBase() {

    private val manager by lazy { BackupManager(ApplicationProvider.getApplicationContext(), db, time) }
    private val reminders by lazy { RoomReminderRepository(db) }

    @Test
    fun `backup, wipe and restore gives back identical records`() = runTest {
        val rahim = addPerson("রহিম")
        val lent = addDebt(rahim, amountMinor = 100_000, dueDate = today.plusDays(5))
        repay(lent, 30_000)
        addDebt(addPerson("Sohan"), amountMinor = 5_000, direction = Direction.BORROWED, currency = "USD")
        reminders.setReminder(lent, ReminderSettings(daysBefore = 3))
        val deleted = addDebt(rahim, amountMinor = 777)
        ledger.deleteDebt(deleted)

        val before = ledger.observeDebtSummaries().first()
        val backup = manager.createBackup()

        // Change everything, then restore.
        addDebt(addPerson("Extra"), amountMinor = 1)
        val decoded = BackupCodec.decode(backup.toByteArray()) as BackupReadResult.Ok
        assertThat(decoded.preview.records).isEqualTo(2) // the deleted record is not backed up
        manager.restore(decoded.file)

        val after = ledger.observeDebtSummaries().first()
        assertThat(after).containsExactlyElementsIn(before)
        assertThat(BalanceCalculator.totals(after)).isEqualTo(BalanceCalculator.totals(before))
        assertThat(people.observePeople().first().map { it.name }).containsExactly("রহিম", "Sohan")
        assertThat(reminders.observeReminder(lent).first()).isEqualTo(ReminderSettings(daysBefore = 3))
    }

    @Test
    fun `a safety copy of the current data is kept before restoring`() = runTest {
        addDebt(addPerson("Before"))
        val empty = BackupCodec.decode(BackupCodec.encode(BackupData(emptyList(), emptyList(), emptyList()), "1", "now").toByteArray()) as BackupReadResult.Ok

        manager.restore(empty.file)

        assertThat(ledger.observeDebtSummaries().first()).isEmpty()
        val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().filesDir, BackupManager.SAFETY_DIR)
        val copy = dir.listFiles()!!.single()
        val saved = BackupCodec.decode(copy.readBytes()) as BackupReadResult.Ok
        assertThat(saved.file.data.people.single().name).isEqualTo("Before")
    }

    @Test
    fun `csv export contains the records`() = runTest {
        addDebt(addPerson("রহিম"), amountMinor = 100_000)
        val zip = manager.createCsvExport()
        assertThat(zip.size).isGreaterThan(100)
    }
}
