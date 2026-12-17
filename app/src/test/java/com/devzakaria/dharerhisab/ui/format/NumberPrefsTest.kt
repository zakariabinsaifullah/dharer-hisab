package com.devzakaria.dharerhisab.ui.format

import com.devzakaria.dharerhisab.data.settings.DigitPreference
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.money.GroupingStyle
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class NumberPrefsTest {
    private val bn = Locale.forLanguageTag("bn")
    private val en = Locale.ENGLISH
    private val amount = Money(12_345_600, "BDT")

    private fun format(prefs: NumberPrefs, locale: Locale) = MoneyFormatter.format(amount, prefs.style(locale))

    @Test
    fun `digits follow the language unless chosen`() {
        assertThat(format(NumberPrefs(), bn)).isEqualTo("৳১,২৩,৪৫৬")
        assertThat(format(NumberPrefs(), en)).isEqualTo("৳1,23,456")
        assertThat(format(NumberPrefs(DigitPreference.LATIN), bn)).isEqualTo("৳1,23,456")
        assertThat(format(NumberPrefs(DigitPreference.BANGLA), en)).isEqualTo("৳১,২৩,৪৫৬")
    }

    @Test
    fun `international grouping`() {
        assertThat(format(NumberPrefs(grouping = GroupingStyle.INTERNATIONAL), en)).isEqualTo("৳123,456")
    }

    @Test
    fun `dates follow the digit choice too`() {
        val date = LocalDate.of(2026, 12, 15)
        assertThat(DateText.formatShort(date, date, bn, banglaDigits = false)).doesNotContain("১৫")
        assertThat(DateText.formatShort(date, date, en, banglaDigits = true)).contains("১৫")
    }
}
