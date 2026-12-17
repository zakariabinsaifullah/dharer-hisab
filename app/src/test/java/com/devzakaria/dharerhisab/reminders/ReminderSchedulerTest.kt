package com.devzakaria.dharerhisab.reminders

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderSchedulerTest {

    private val nine = 9 * 60

    @Test
    fun `later today when the time has not passed`() {
        assertThat(ReminderScheduler.delayUntil(nine, LocalDateTime.of(2026, 12, 15, 7, 30))).isEqualTo(Duration.ofMinutes(90))
    }

    @Test
    fun `tomorrow when the time has passed or is now`() {
        assertThat(ReminderScheduler.delayUntil(nine, LocalDateTime.of(2026, 12, 15, 9, 0))).isEqualTo(Duration.ofHours(24))
        assertThat(ReminderScheduler.delayUntil(nine, LocalDateTime.of(2026, 12, 15, 21, 0))).isEqualTo(Duration.ofHours(12))
    }

    @Test
    fun `midnight and the last minute of the day`() {
        assertThat(ReminderScheduler.delayUntil(0, LocalDateTime.of(2026, 12, 15, 23, 59))).isEqualTo(Duration.ofMinutes(1))
        assertThat(ReminderScheduler.delayUntil(24 * 60 - 1, LocalDateTime.of(2026, 12, 15, 0, 0))).isEqualTo(Duration.ofMinutes(23 * 60 + 59))
    }
}

class PhoneFamilyTest {
    @Test
    fun `brands map to their battery help`() {
        assertThat(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.of("Xiaomi")).isEqualTo(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.XIAOMI)
        assertThat(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.of("realme")).isEqualTo(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.OPPO)
        assertThat(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.of("vivo")).isEqualTo(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.VIVO)
        assertThat(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.of("samsung")).isEqualTo(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.SAMSUNG)
        assertThat(com.devzakaria.dharerhisab.ui.settings.PhoneFamily.of("Google")).isNull()
    }
}
