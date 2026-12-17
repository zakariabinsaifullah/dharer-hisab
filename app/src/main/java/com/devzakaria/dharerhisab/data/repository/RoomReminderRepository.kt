package com.devzakaria.dharerhisab.data.repository

import androidx.room.withTransaction
import com.devzakaria.dharerhisab.data.db.DharerHisabDatabase
import com.devzakaria.dharerhisab.data.db.ReminderEntity
import com.devzakaria.dharerhisab.data.db.toDomain
import com.devzakaria.dharerhisab.data.db.toEpochDayLong
import com.devzakaria.dharerhisab.data.db.toLocalDate
import com.devzakaria.dharerhisab.domain.ledger.DueReminder
import com.devzakaria.dharerhisab.domain.ledger.ReminderRules
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.devzakaria.dharerhisab.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomReminderRepository @Inject constructor(
    private val db: DharerHisabDatabase,
) : ReminderRepository {

    private val reminderDao = db.reminderDao()
    private val debtDao = db.debtDao()

    override fun observeReminder(debtId: String): Flow<ReminderSettings?> =
        reminderDao.observe(debtId).map { it?.toSettings() }

    override fun observeReminderCount(): Flow<Int> = reminderDao.observeCount()

    override suspend fun setReminder(debtId: String, settings: ReminderSettings?) {
        db.withTransaction {
            if (settings == null || settings.isEmpty) {
                reminderDao.delete(debtId)
                return@withTransaction
            }
            val existing = reminderDao.get(debtId)
            reminderDao.upsert(
                ReminderEntity(
                    debtId = debtId,
                    daysBefore = settings.daysBefore,
                    onDueDate = settings.onDueDate,
                    overdueEveryDays = settings.overdueEveryDays,
                    customDate = settings.customDate?.toEpochDayLong(),
                    lastNotified = existing?.lastNotified,
                ),
            )
        }
    }

    override suspend fun dueReminders(today: LocalDate): List<DueReminder> {
        val reminders = reminderDao.getAll().associateBy { it.debtId }
        if (reminders.isEmpty()) return emptyList()
        // Deleted records never appear in the summaries, so their reminders stay silent.
        return debtDao.observeSummaries().first().mapNotNull { row ->
            val reminder = reminders[row.debt.id] ?: return@mapNotNull null
            val summary = row.toDomain()
            ReminderRules.kindFor(
                settings = reminder.toSettings(),
                dueDate = summary.debt.dueDate,
                settled = summary.isSettled,
                today = today,
                lastNotified = reminder.lastNotified?.toLocalDate(),
            )?.let { DueReminder(summary, it) }
        }
    }

    override suspend fun markNotified(debtId: String, day: LocalDate) {
        reminderDao.setLastNotified(debtId, day.toEpochDayLong())
    }

    override suspend fun snooze(debtId: String, today: LocalDate) {
        db.withTransaction {
            val existing = reminderDao.get(debtId) ?: ReminderEntity(debtId, null, false, null, null, null)
            reminderDao.upsert(
                existing.copy(
                    customDate = today.plusDays(1).toEpochDayLong(),
                    lastNotified = today.toEpochDayLong(),
                ),
            )
        }
    }

    private fun ReminderEntity.toSettings() = ReminderSettings(
        daysBefore = daysBefore,
        onDueDate = onDueDate,
        overdueEveryDays = overdueEveryDays,
        customDate = customDate?.toLocalDate(),
    )
}
