package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtSummary
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * When to remind about one record. All reminders are private notifications for the app user;
 * the other person is never contacted.
 */
data class ReminderSettings(
    /** Remind this many days before the due date, or null for no early reminder. */
    val daysBefore: Int? = DEFAULT_DAYS_BEFORE,
    /** Remind on the due date itself. */
    val onDueDate: Boolean = true,
    /** While overdue, remind again every this many days, or null for no repeats. */
    val overdueEveryDays: Int? = DEFAULT_OVERDUE_EVERY,
    /** A one-off follow-up date, independent of the due date. */
    val customDate: LocalDate? = null,
) {
    val isEmpty: Boolean get() = daysBefore == null && !onDueDate && overdueEveryDays == null && customDate == null

    companion object {
        const val DEFAULT_DAYS_BEFORE = 1
        const val DEFAULT_OVERDUE_EVERY = 3
        val DaysBeforeChoices = listOf(1, 3, 7)
        val OverdueEveryChoices = listOf(1, 3, 7)
    }
}

/** What a reminder notification says. Ordered from most to least urgent. */
sealed interface ReminderKind {
    data class Overdue(val daysLate: Int) : ReminderKind
    data object DueToday : ReminderKind
    data class DueSoon(val daysLeft: Int) : ReminderKind
    data object FollowUp : ReminderKind
}

/** A reminder to show now, with the record it is about. */
data class DueReminder(val summary: DebtSummary, val kind: ReminderKind)

object ReminderRules {

    /**
     * The reminder to show [today] for a record, or null. A reminder whose day was missed (phone off,
     * check delayed) still fires once afterwards, but at most one notification per record per day, and
     * none once the record is settled. [lastNotified] is the last day a notification was shown.
     */
    fun kindFor(
        settings: ReminderSettings,
        dueDate: LocalDate?,
        settled: Boolean,
        today: LocalDate,
        lastNotified: LocalDate?,
    ): ReminderKind? {
        if (settled || lastNotified == today) return null
        fun pending(day: LocalDate) = !day.isAfter(today) && (lastNotified == null || lastNotified.isBefore(day))

        if (dueDate != null) {
            val daysToDue = ChronoUnit.DAYS.between(today, dueDate).toInt()
            if (daysToDue < 0) {
                val late = -daysToDue
                val every = settings.overdueEveryDays
                // The latest overdue reminder day on or before today: the due date itself, then every N days.
                val lastTrigger = if (every != null && every > 0) dueDate.plusDays((late / every * every).toLong()) else dueDate
                val repeat = every != null && pending(lastTrigger) && lastTrigger.isAfter(dueDate)
                val missedDueDay = settings.onDueDate && pending(dueDate)
                if (repeat || missedDueDay) return ReminderKind.Overdue(late)
            } else if (daysToDue == 0) {
                if (settings.onDueDate && pending(dueDate)) return ReminderKind.DueToday
            }
            val before = settings.daysBefore
            if (daysToDue > 0 && before != null && before > 0) {
                val trigger = dueDate.minusDays(before.toLong())
                if (pending(trigger)) return ReminderKind.DueSoon(daysToDue)
            }
        }
        settings.customDate?.let { if (pending(it)) return ReminderKind.FollowUp }
        return null
    }
}
