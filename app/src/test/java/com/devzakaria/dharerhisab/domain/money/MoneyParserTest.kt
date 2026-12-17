package com.devzakaria.dharerhisab.domain.money

import com.devzakaria.dharerhisab.domain.ledger.Reason
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MoneyParserTest {

    private fun parse(input: String, currency: String = "BDT") = MoneyParser.parse(input, currency)
    private fun valid(minor: Long) = AmountInput.Valid(minor)
    private fun invalid(reason: Reason) = AmountInput.Invalid(reason)

    @Test
    fun `whole and decimal ASCII amounts become exact poisha`() {
        assertThat(parse("500")).isEqualTo(valid(50_000))
        assertThat(parse("500.5")).isEqualTo(valid(50_050))
        assertThat(parse("500.05")).isEqualTo(valid(50_005))
        assertThat(parse("0.01")).isEqualTo(valid(1))
        assertThat(parse(".5")).isEqualTo(valid(50))
        assertThat(parse("5.")).isEqualTo(valid(500))
    }

    @Test
    fun `bangla digits give the same result as ASCII digits`() {
        assertThat(parse("১২৩৪৫৬.৫০")).isEqualTo(parse("123456.50"))
        assertThat(parse("১,২৩,৪৫৬.৫০")).isEqualTo(valid(12_345_650))
        assertThat(parse("৫০০")).isEqualTo(valid(50_000))
    }

    @Test
    fun `grouping commas and spaces are ignored`() {
        assertThat(parse("1,23,456")).isEqualTo(valid(12_345_600))
        assertThat(parse("123,456")).isEqualTo(valid(12_345_600))
        assertThat(parse(" 1 000 ")).isEqualTo(valid(100_000))
        assertThat(parse("1 000")).isEqualTo(valid(100_000))
    }

    @Test
    fun `decimal places follow the currency`() {
        assertThat(parse("10.123", "BDT")).isEqualTo(invalid(Reason.TOO_MANY_DECIMALS))
        assertThat(parse("10.120", "BDT")).isEqualTo(valid(1_012))
        assertThat(parse("1500", "JPY")).isEqualTo(valid(1_500))
        assertThat(parse("1500.5", "JPY")).isEqualTo(invalid(Reason.TOO_MANY_DECIMALS))
        assertThat(parse("1500.00", "JPY")).isEqualTo(valid(1_500))
        assertThat(parse("2.125", "KWD")).isEqualTo(valid(2_125))
        assertThat(parse("2.1255", "KWD")).isEqualTo(invalid(Reason.TOO_MANY_DECIMALS))
    }

    @Test
    fun `empty input is required`() {
        assertThat(parse("")).isEqualTo(invalid(Reason.REQUIRED))
        assertThat(parse("   ")).isEqualTo(invalid(Reason.REQUIRED))
    }

    @Test
    fun `zero is not a valid amount`() {
        assertThat(parse("0")).isEqualTo(invalid(Reason.NOT_POSITIVE))
        assertThat(parse("0.00")).isEqualTo(invalid(Reason.NOT_POSITIVE))
        assertThat(parse("০")).isEqualTo(invalid(Reason.NOT_POSITIVE))
    }

    @Test
    fun `negative numbers, letters and malformed input are rejected`() {
        listOf("-5", "+5", "abc", "5a", "1.2.3", ".", "1e5", "৳500", "Infinity", "NaN").forEach {
            assertThat(parse(it)).isEqualTo(invalid(Reason.INVALID_FORMAT))
        }
    }

    @Test
    fun `amounts above the limit are rejected`() {
        assertThat(parse("999999999999")).isEqualTo(valid(99_999_999_999_900))
        assertThat(parse("999999999999.99")).isEqualTo(valid(99_999_999_999_999))
        assertThat(parse("1000000000000")).isEqualTo(invalid(Reason.TOO_LARGE))
        assertThat(parse("99999999999999999999999999")).isEqualTo(invalid(Reason.TOO_LARGE))
    }
}
