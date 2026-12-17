package com.devzakaria.dharerhisab.domain.money

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CurrenciesTest {

    @Test
    fun `fraction digits and factors`() {
        assertThat(Currencies.fractionDigits("BDT")).isEqualTo(2)
        assertThat(Currencies.minorPerMajor("BDT")).isEqualTo(100)
        assertThat(Currencies.minorPerMajor("JPY")).isEqualTo(1)
        assertThat(Currencies.minorPerMajor("KWD")).isEqualTo(1000)
    }

    @Test
    fun `every supported currency is a real ISO code with a safe maximum`() {
        assertThat(Currencies.supported.first()).isEqualTo(Currencies.DEFAULT)
        Currencies.supported.forEach { code ->
            val max = Currencies.maxMinor(code)
            assertThat(max).isGreaterThan(0L)
            // 1,000 maximum-size records still cannot overflow a Long.
            assertThat(max).isLessThan(Long.MAX_VALUE / 1_000)
        }
    }

    @Test
    fun `digits convert both ways`() {
        assertThat(Digits.toBangla("0123456789")).isEqualTo("০১২৩৪৫৬৭৮৯")
        assertThat(Digits.toLatin("০১২৩৪৫৬৭৮৯")).isEqualTo("0123456789")
        assertThat(Digits.toLatin("+৮৮০ ১৭")).isEqualTo("+880 17")
    }
}

class TimeOfDayTest {
    private val bn = java.util.Locale.forLanguageTag("bn")

    @Test
    fun `bangla times use the spoken time of day`() {
        fun t(h: Int, m: Int) = com.devzakaria.dharerhisab.ui.format.DateText.formatTime(h * 60 + m, bn)
        assertThat(t(9, 0)).isEqualTo("সকাল ৯:০০")
        assertThat(t(5, 30)).isEqualTo("ভোর ৫:৩০")
        assertThat(t(13, 5)).isEqualTo("দুপুর ১:০৫")
        assertThat(t(16, 0)).isEqualTo("বিকাল ৪:০০")
        assertThat(t(19, 15)).isEqualTo("সন্ধ্যা ৭:১৫")
        assertThat(t(0, 0)).isEqualTo("রাত ১২:০০")
        assertThat(t(22, 45)).isEqualTo("রাত ১০:৪৫")
    }
}
