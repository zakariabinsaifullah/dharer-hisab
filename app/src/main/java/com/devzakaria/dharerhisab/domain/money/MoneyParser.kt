package com.devzakaria.dharerhisab.domain.money

import com.devzakaria.dharerhisab.domain.ledger.Reason
import java.math.BigDecimal

sealed interface AmountInput {
    data class Valid(val minor: Long) : AmountInput
    data class Invalid(val reason: Reason) : AmountInput
}

/**
 * Turns what the user typed into exact minor units. Accepts Bangla and ASCII digits,
 * grouping commas and spaces ("১,২৩,৪৫৬.৫০" and "123456.50" give the same result).
 */
object MoneyParser {
    private val NUMBER = Regex("""^(\d+\.?\d*|\.\d+)$""")

    fun parse(input: String, currency: String): AmountInput {
        val cleaned = Digits.toLatin(input)
            .filterNot { it == ',' || it.isWhitespace() || it == ' ' }
        if (cleaned.isEmpty()) return AmountInput.Invalid(Reason.REQUIRED)
        if (!NUMBER.matches(cleaned)) return AmountInput.Invalid(Reason.INVALID_FORMAT)

        val value = BigDecimal(cleaned)
        val scaled = value.movePointRight(Currencies.fractionDigits(currency)).stripTrailingZeros()
        return when {
            scaled.scale() > 0 -> AmountInput.Invalid(Reason.TOO_MANY_DECIMALS)
            value.signum() == 0 -> AmountInput.Invalid(Reason.NOT_POSITIVE)
            // Same limit the save rules use (Currencies.maxMinor), so the two can never disagree.
            scaled > BigDecimal.valueOf(Currencies.maxMinor(currency)) -> AmountInput.Invalid(Reason.TOO_LARGE)
            else -> AmountInput.Valid(scaled.longValueExact())
        }
    }
}
