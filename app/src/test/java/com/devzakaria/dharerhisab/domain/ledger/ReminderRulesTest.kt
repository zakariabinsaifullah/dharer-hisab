package com.devzakaria.dharerhisab.domain.ledger

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class ReminderRulesTest {

    private val due: LocalDate = TODAY.plusDays(5)
    private val defaults = ReminderSettings() // 1 day before, on due date, every 3 days when late

    private fun kind(
        today: LocalDate,
        settings: ReminderSettings = defaults,
        dueDate: LocalDate? = due,
        last: LocalDate? = null,
        settled: Boolean = false,
    ) = ReminderRules.kindFor(settings, dueDate, settled, today, last)

    @Test
    fun `nothing before the early reminder day`() {
        assertThat(kind(due.minusDays(2))).isNull()
    }

    @Test
    fun `early reminder the configured days before`() {
        assertThat(kind(due.minusDays(1))).isEqualTo(ReminderKind.DueSoon(1))
        assertThat(kind(due.minusDays(3), defaults.copy(daysBefore = 3))).isEqualTo(ReminderKind.DueSoon(3))
    }

    @Test
    fun `a missed early reminder still fires once before the due date`() {
        val settings = defaults.copy(daysBefore = 3)
        assertThat(kind(due.minusDays(1), settings, last = null)).isEqualTo(ReminderKind.DueSoon(1))
        assertThat(kind(due.minusDays(1), settings, last = due.minusDays(3))).isNull()
    }

    @Test
    fun `due today`() {
        assertThat(kind(due, last = due.minusDays(1))).isEqualTo(ReminderKind.DueToday)
        assertThat(kind(due, defaults.copy(onDueDate = false), last = due.minusDays(1))).isNull()
    }

    @Test
    fun `overdue repeats every N days`() {
        // Notified on the due date; next reminders on day 3 and day 6 after it.
        assertThat(kind(due.plusDays(1), last = due)).isNull()
        assertThat(kind(due.plusDays(2), last = due)).isNull()
        assertThat(kind(due.plusDays(3), last = due)).isEqualTo(ReminderKind.Overdue(3))
        assertThat(kind(due.plusDays(4), last = due.plusDays(3))).isNull()
        assertThat(kind(due.plusDays(6), last = due.plusDays(3))).isEqualTo(ReminderKind.Overdue(6))
    }

    @Test
    fun `a missed due-date reminder fires the next day as overdue`() {
        assertThat(kind(due.plusDays(1), last = due.minusDays(1))).isEqualTo(ReminderKind.Overdue(1))
    }

    @Test
    fun `no repeats when overdue repeats are off`() {
        val settings = defaults.copy(overdueEveryDays = null)
        assertThat(kind(due.plusDays(3), settings, last = due)).isNull()
    }

    @Test
    fun `never twice in one day, never when settled`() {
        assertThat(kind(due, last = due)).isNull()
        assertThat(kind(due, settled = true)).isNull()
    }

    @Test
    fun `follow-up date works with or without a due date`() {
        val follow = TODAY.plusDays(2)
        val settings = ReminderSettings(daysBefore = null, onDueDate = false, overdueEveryDays = null, customDate = follow)
        assertThat(kind(TODAY.plusDays(1), settings, dueDate = null)).isNull()
        assertThat(kind(follow, settings, dueDate = null)).isEqualTo(ReminderKind.FollowUp)
        assertThat(kind(follow.plusDays(4), settings, dueDate = null, last = TODAY)).isEqualTo(ReminderKind.FollowUp)
        assertThat(kind(follow.plusDays(4), settings, dueDate = null, last = follow)).isNull()
    }

    @Test
    fun `empty settings`() {
        assertThat(ReminderSettings(null, false, null, null).isEmpty).isTrue()
        assertThat(defaults.isEmpty).isFalse()
    }
}
