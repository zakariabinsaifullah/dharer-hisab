package com.devzakaria.dharerhisab.domain.money

import com.devzakaria.dharerhisab.domain.model.Money
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MoneyFormatterTest {

    private val intl = NumberStyle(DigitStyle.LATIN, GroupingStyle.INTERNATIONAL)

    @Test
    fun `english with lakh grouping`() {
        assertThat(MoneyFormatter.format(Money(12_345_650, "BDT"), NumberStyle.ENGLISH)).isEqualTo("৳1,23,456.50")
        assertThat(MoneyFormatter.format(Money(1_234_567_800, "BDT"), NumberStyle.ENGLISH))
            .isEqualTo("৳1,23,45,678")
    }

    @Test
    fun `bangla digits with lakh grouping`() {
        assertThat(MoneyFormatter.format(Money(12_345_650, "BDT"), NumberStyle.BANGLA)).isEqualTo("৳১,২৩,৪৫৬.৫০")
        assertThat(MoneyFormatter.format(Money(50_000, "BDT"), NumberStyle.BANGLA)).isEqualTo("৳৫০০")
    }

    @Test
    fun `international grouping`() {
        assertThat(MoneyFormatter.format(Money(1_234_567_800, "BDT"), intl)).isEqualTo("৳12,345,678")
    }

    @Test
    fun `whole amounts hide the fraction unless asked`() {
        assertThat(MoneyFormatter.format(Money(50_000, "BDT"), NumberStyle.ENGLISH)).isEqualTo("৳500")
        assertThat(MoneyFormatter.format(Money(50_000, "BDT"), NumberStyle.ENGLISH, alwaysShowFraction = true))
            .isEqualTo("৳500.00")
        assertThat(MoneyFormatter.format(Money(50_005, "BDT"), NumberStyle.ENGLISH)).isEqualTo("৳500.05")
    }

    @Test
    fun `currencies with zero and three decimals`() {
        assertThat(MoneyFormatter.format(Money(1_500, "JPY"), intl, alwaysShowFraction = true)).isEqualTo("¥1,500")
        assertThat(MoneyFormatter.format(Money(2_125, "KWD"), intl)).isEqualTo("KWD 2.125")
        assertThat(MoneyFormatter.format(Money(2_005, "KWD"), intl)).isEqualTo("KWD 2.005")
    }

    @Test
    fun `symbol can be hidden and unknown symbols fall back to the code`() {
        assertThat(MoneyFormatter.format(Money(100_000, "SAR"), NumberStyle.ENGLISH)).isEqualTo("SAR 1,000")
        assertThat(MoneyFormatter.format(Money(100_000, "BDT"), NumberStyle.ENGLISH, showSymbol = false))
            .isEqualTo("1,000")
    }

    @Test
    fun `zero, small and negative amounts`() {
        assertThat(MoneyFormatter.format(Money(0, "BDT"), NumberStyle.ENGLISH)).isEqualTo("৳0")
        assertThat(MoneyFormatter.format(Money(5, "BDT"), NumberStyle.ENGLISH)).isEqualTo("৳0.05")
        assertThat(MoneyFormatter.format(Money(-150, "BDT"), NumberStyle.ENGLISH)).isEqualTo("-৳1.50")
    }

    @Test
    fun `the largest allowed amount formats exactly`() {
        assertThat(MoneyFormatter.format(Money(Currencies.maxMinor("BDT"), "BDT"), intl))
            .isEqualTo("৳999,999,999,999.99")
    }

    @Test
    fun `parse then format round-trips`() {
        val parsed = MoneyParser.parse("১,২৩,৪৫৬.৫০", "BDT") as AmountInput.Valid
        assertThat(MoneyFormatter.format(Money(parsed.minor, "BDT"), NumberStyle.BANGLA)).isEqualTo("৳১,২৩,৪৫৬.৫০")
    }

    @Test
    fun `grouping helper`() {
        assertThat(MoneyFormatter.group("1", GroupingStyle.LAKH)).isEqualTo("1")
        assertThat(MoneyFormatter.group("1000", GroupingStyle.LAKH)).isEqualTo("1,000")
        assertThat(MoneyFormatter.group("100000", GroupingStyle.LAKH)).isEqualTo("1,00,000")
        assertThat(MoneyFormatter.group("10000000", GroupingStyle.LAKH)).isEqualTo("1,00,00,000")
        assertThat(MoneyFormatter.group("1000000", GroupingStyle.INTERNATIONAL)).isEqualTo("1,000,000")
    }
}
