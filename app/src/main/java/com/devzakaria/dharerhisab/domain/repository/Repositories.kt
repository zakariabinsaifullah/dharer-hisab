package com.devzakaria.dharerhisab.domain.repository

import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.DueReminder
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.devzakaria.dharerhisab.domain.ledger.RepaymentActivity
import com.devzakaria.dharerhisab.domain.model.DebtDetail
import com.devzakaria.dharerhisab.domain.model.DebtDraft
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Person
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.devzakaria.dharerhisab.domain.model.RepaymentDraft
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface PersonRepository {
    /** Sorted by name. */
    fun observePeople(includeArchived: Boolean = false): Flow<List<Person>>
    fun observePerson(id: String): Flow<Person?>
    suspend fun addPerson(draft: PersonDraft): Outcome<String>
    suspend fun updatePerson(id: String, draft: PersonDraft): Outcome<Unit>

    /** Archived people are hidden from lists, but their records and balances are kept. */
    suspend fun setArchived(id: String, archived: Boolean): Outcome<Unit>

    /** Allowed only when the person has no records; otherwise returns PersonHasRecords. */
    suspend fun deletePerson(id: String): Outcome<Unit>
}

/**
 * Debts and repayments. Every write validates and saves inside one database transaction,
 * so a failed write changes nothing. Deletes are soft (undoable) until [purgeDeleted].
 */
interface LedgerRepository {
    /** All debts that are not deleted, newest transaction first. Includes archived people's debts. */
    fun observeDebtSummaries(): Flow<List<DebtSummary>>
    fun observeDebtSummariesForPerson(personId: String): Flow<List<DebtSummary>>
    fun observeDebtDetail(debtId: String): Flow<DebtDetail?>

    /** The latest repayments across all records that are not deleted, newest first. */
    fun observeRecentRepayments(limit: Int): Flow<List<RepaymentActivity>>

    /** Every repayment that is not deleted, newest first. */
    fun observeAllRepayments(): Flow<List<RepaymentActivity>>

    suspend fun addDebt(draft: DebtDraft): Outcome<String>
    suspend fun updateDebt(id: String, draft: DebtDraft): Outcome<Unit>

    /** Only settled debts can be archived. */
    suspend fun setDebtArchived(id: String, archived: Boolean): Outcome<Unit>
    suspend fun deleteDebt(id: String): Outcome<Unit>
    suspend fun restoreDebt(id: String): Outcome<Unit>

    suspend fun addRepayment(draft: RepaymentDraft): Outcome<String>
    suspend fun updateRepayment(id: String, draft: RepaymentDraft): Outcome<Unit>
    suspend fun deleteRepayment(id: String): Outcome<Unit>

    /** Fails with EXCEEDS_REMAINING if other repayments added since the delete would make it an overpayment. */
    suspend fun restoreRepayment(id: String): Outcome<Unit>

    /** Permanently removes records deleted before [olderThan]. */
    suspend fun purgeDeleted(olderThan: Instant)
}

/** Per-record reminder settings and the daily reminder check. */
interface ReminderRepository {
    /** Null when the record has no reminder. */
    fun observeReminder(debtId: String): Flow<ReminderSettings?>

    /** How many records have a reminder (for the "notifications are off" banner). */
    fun observeReminderCount(): Flow<Int>

    /** Saves settings; [settings] null or empty removes the reminder. */
    suspend fun setReminder(debtId: String, settings: ReminderSettings?)

    /** Reminders to show today. Does not mark them shown: call [markNotified] after posting. */
    suspend fun dueReminders(today: LocalDate): List<DueReminder>

    suspend fun markNotified(debtId: String, day: LocalDate)

    /** Remind again tomorrow and stay quiet for the rest of today. */
    suspend fun snooze(debtId: String, today: LocalDate)
}
