package com.devzakaria.dharerhisab.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs [ReminderWorker] once a day at the chosen time. WorkManager keeps the work across reboots and
 * runs a missed check as soon as it can, so no exact-alarm permission is needed.
 */
/** Lets screens move the daily check without depending on WorkManager (and lets tests fake it). */
interface ReminderSchedule {
    /** Replaces the pending check; used when the reminder time changes. */
    fun reschedule(minuteOfDay: Int)
}

@Singleton
class ReminderScheduler @Inject constructor(@ApplicationContext private val context: Context) : ReminderSchedule {

    /** Keeps an already scheduled check; used at app start. */
    fun ensureScheduled(minuteOfDay: Int) = enqueue(minuteOfDay, ExistingWorkPolicy.KEEP)

    override fun reschedule(minuteOfDay: Int) = enqueue(minuteOfDay, ExistingWorkPolicy.REPLACE)

    /** From inside the running worker: queue the next day's check after this one finishes. */
    fun scheduleNextFromWorker(minuteOfDay: Int) = enqueue(minuteOfDay, ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enqueue(minuteOfDay: Int, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayUntil(minuteOfDay, LocalDateTime.now(ZoneId.systemDefault())).toMillis(), TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    companion object {
        const val WORK_NAME = "daily-reminders"

        /** Time from [now] until the next [minuteOfDay]; tomorrow if today's time has passed. */
        fun delayUntil(minuteOfDay: Int, now: LocalDateTime): Duration {
            val time = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
            var next = now.toLocalDate().atTime(time)
            if (!next.isAfter(now)) next = next.plusDays(1)
            return Duration.between(now, next)
        }
    }
}
