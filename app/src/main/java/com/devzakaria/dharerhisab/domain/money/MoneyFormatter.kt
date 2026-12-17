package com.devzakaria.dharerhisab.domain.money

import com.devzakaria.dharerhisab.domain.model.Money

enum class DigitStyle { LATIN, BANGLA }

/** LAKH: 1,23,45,678 (South Asian). INTERNATIONAL: 12,345,678. */
enum class GroupingStyle { LAKH, INTERNATIONAL }

data class NumberStyle(val digits: DigitStyle, val grouping: GroupingStyle) {
    companion object {
        val BANGLA = NumberStyle(DigitStyle.BANGLA, GroupingStyle.LAKH)
        val ENGLISH = NumberStyle(DigitStyle.LATIN, GroupingStyle.LAKH)
    }
}

/**
 * Formats money the same way on every device. Formatting is done here rather than with
 * java.text.NumberFormat because Android versions and the JVM disagree on Bangla digits and lakh grouping.
 */
object MoneyFormatter {

    /**
     * @param alwaysShowFraction show ".00" even for whole amounts (useful in input fields and exports).
     */
    fun format(
        money: Money,
        style: NumberStyle,
        showSymbol: Boolean = true,
        alwaysShowFraction: Boolean = false,
    ): String {
        require(money.minor != Long.MIN_VALUE) { "Amount out of range" }
        val digits = Currencies.fractionDigits(money.currency)
        val factor = Currencies.minorPerMajor(money.currency)
        val absolute = kotlin.math.abs(money.minor)
        val whole = absolute / factor
        val fraction = absolute % factor

        val number = buildString {
            append(group(whole.toString(), style.grouping))
            if (digits > 0 && (fraction != 0L || alwaysShowFraction)) {
                append('.')
                append(fraction.toString().padStart(digits, '0'))
            }
        }.let { if (style.digits == DigitStyle.BANGLA) Digits.toBangla(it) else it }

        val body = when {
            !showSymbol -> number
            else -> {
                val symbol = Currencies.symbol(money.currency)
                if (symbol.length == 1) "$symbol$number" else "$symbol $number"
            }
        }
        return if (money.minor < 0) "-$body" else body
    }

    /** Plain ASCII amount without symbol or grouping, for prefilling an input field ("1500.5"). */
    fun plain(money: Money): String =
        format(money, NumberStyle(DigitStyle.LATIN, GroupingStyle.INTERNATIONAL), showSymbol = false).replace(",", "")

    internal fun group(digits: String, grouping: GroupingStyle): String {
        if (digits.length <= 3) return digits
        val head = digits.dropLast(3)
        val tail = digits.takeLast(3)
        val size = if (grouping == GroupingStyle.LAKH) 2 else 3
        val groups = head.reversed().chunked(size).map { it.reversed() }.reversed()
        return groups.joinToString(",") + "," + tail
    }
}
