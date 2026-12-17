package com.devzakaria.dharerhisab.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.devzakaria.dharerhisab.data.settings.SettingsRepository
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.repository.ReminderRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * The daily reminder check. Posts at most one private notification per record per day, then queues
 * the next day's check. It never contacts anyone.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val reminders: ReminderRepository,
    private val settings: SettingsRepository,
    private val notifier: ReminderNotifier,
    private val scheduler: ReminderScheduler,
    private val time: TimeProvider,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = settings.settings.first()
        try {
            if (prefs.remindersEnabled && notifier.canPost()) {
                val today = time.today()
                reminders.dueReminders(today).forEach { due ->
                    notifier.show(due, prefs)
                    reminders.markNotified(due.summary.debt.id, today)
                }
            }
        } finally {
            scheduler.scheduleNextFromWorker(prefs.reminderMinuteOfDay)
        }
        return Result.success()
    }
}
