package com.devzakaria.dharerhisab.data.repository

import com.devzakaria.dharerhisab.domain.ledger.ReminderKind
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReminderRepositoryTest : RepositoryTestBase() {

    private val reminders by lazy { RoomReminderRepository(db) }

    @Test
    fun `save, read and remove reminder settings`() = runTest {
        val debt = addDebt(addPerson(), dueDate = today.plusDays(1))
        assertThat(reminders.observeReminder(debt).first()).isNull()

        reminders.setReminder(debt, ReminderSettings(daysBefore = 3))
        assertThat(reminders.observeReminder(debt).first()).isEqualTo(ReminderSettings(daysBefore = 3))
        assertThat(reminders.observeReminderCount().first()).isEqualTo(1)

        reminders.setReminder(debt, ReminderSettings(null, false, null, null))
        assertThat(reminders.observeReminder(debt).first()).isNull()
    }

    @Test
    fun `due reminders once per day, and not for settled or deleted records`() = runTest {
        val person = addPerson()
        val dueTomorrow = addDebt(person, dueDate = today.plusDays(1))
        val settled = addDebt(person, amountMinor = 1_000, dueDate = today)
        repay(settled, 1_000)
        val deleted = addDebt(person, dueDate = today)
        listOf(dueTomorrow, settled, deleted).forEach { reminders.setReminder(it, ReminderSettings()) }
        ledger.deleteDebt(deleted)

        val due = reminders.dueReminders(today)
        assertThat(due.map { it.summary.debt.id to it.kind }).containsExactly(dueTomorrow to ReminderKind.DueSoon(1))

        reminders.markNotified(dueTomorrow, today)
        assertThat(reminders.dueReminders(today)).isEmpty()
        assertThat(reminders.dueReminders(today.plusDays(1)).single().kind).isEqualTo(ReminderKind.DueToday)
    }

    @Test
    fun `snooze stays quiet today and reminds tomorrow`() = runTest {
        val debt = addDebt(addPerson(), dueDate = today)
        reminders.setReminder(debt, ReminderSettings())
        reminders.snooze(debt, today)
        assertThat(reminders.dueReminders(today)).isEmpty()
        assertThat(reminders.dueReminders(today.plusDays(1)).single().summary.debt.id).isEqualTo(debt)
    }

    @Test
    fun `deleting a record for good removes its reminder`() = runTest {
        val debt = addDebt(addPerson(), dueDate = today)
        reminders.setReminder(debt, ReminderSettings())
        ledger.deleteDebt(debt)
        ledger.purgeDeleted(java.time.Instant.ofEpochMilli(time.nowMillis + 1))
        assertThat(reminders.observeReminderCount().first()).isEqualTo(0)
    }
}
