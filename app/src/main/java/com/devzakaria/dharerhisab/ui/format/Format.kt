package com.devzakaria.dharerhisab.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.devzakaria.dharerhisab.data.settings.DigitPreference
import com.devzakaria.dharerhisab.domain.money.DigitStyle
import com.devzakaria.dharerhisab.domain.money.GroupingStyle
import androidx.compose.ui.platform.LocalConfiguration
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.money.Digits
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import com.devzakaria.dharerhisab.domain.money.NumberStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

private val Locale.isBangla: Boolean get() = language == "bn"

/** The user's number settings, provided once at the top of the app. */
data class NumberPrefs(val digits: DigitPreference = DigitPreference.AUTO, val grouping: GroupingStyle = GroupingStyle.LAKH) {
    /** Bangla digits for this [locale]? AUTO follows the app language. */
    fun banglaDigits(locale: Locale): Boolean = when (digits) {
        DigitPreference.AUTO -> locale.isBangla
        DigitPreference.BANGLA -> true
        DigitPreference.LATIN -> false
    }

    fun style(locale: Locale) = NumberStyle(if (banglaDigits(locale)) DigitStyle.BANGLA else DigitStyle.LATIN, grouping)
}

val LocalNumberPrefs = staticCompositionLocalOf { NumberPrefs() }

@Composable
@ReadOnlyComposable
private fun banglaDigits(): Boolean = LocalNumberPrefs.current.banglaDigits(currentLocale())

@Composable
@ReadOnlyComposable
fun numberStyle(): NumberStyle = LocalNumberPrefs.current.style(currentLocale())

@Composable
@ReadOnlyComposable
fun formatMoney(money: Money, showSymbol: Boolean = true): String =
    MoneyFormatter.format(money, numberStyle(), showSymbol)

@Composable
@ReadOnlyComposable
fun formatDate(date: LocalDate): String = DateText.format(date, currentLocale(), banglaDigits())

/** Short date for lists: "13 Dec" in the current year, "13 Dec 2025" otherwise, like the design. */
@Composable
@ReadOnlyComposable
fun formatShortDate(date: LocalDate, today: LocalDate = LocalDate.now()): String =
    DateText.formatShort(date, today, currentLocale(), banglaDigits())

/** Converts digits in any text (counts, versions) to the app language's digits. */
@Composable
@ReadOnlyComposable
fun localizeDigits(text: String): String = if (banglaDigits()) Digits.toBangla(text) else text

/** "9:00 AM" in English; "সকাল ৯:০০" in Bangla, the way times are said in Bangladesh. */
@Composable
@ReadOnlyComposable
fun formatTimeOfDay(minuteOfDay: Int): String = DateText.formatTime(minuteOfDay, currentLocale(), banglaDigits())

object DateText {
    fun formatTime(minuteOfDay: Int, locale: Locale, banglaDigits: Boolean = locale.isBangla): String {
        val hour = minuteOfDay / 60
        val minute = minuteOfDay % 60
        if (!locale.isBangla) {
            val text = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(java.time.LocalTime.of(hour, minute))
            return if (banglaDigits) Digits.toBangla(text) else text
        }
        val period = when (hour) {
            in 4..5 -> "ভোর"
            in 6..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        val text = "$period $hour12:${minute.toString().padStart(2, '0')}"
        return if (banglaDigits) Digits.toBangla(text) else text
    }

    fun formatShort(date: LocalDate, today: LocalDate, locale: Locale, banglaDigits: Boolean = locale.isBangla): String {
        val pattern = if (date.year == today.year) "d MMM" else "d MMM yyyy"
        val text = DateTimeFormatter.ofPattern(pattern, locale).format(date)
        return if (banglaDigits) Digits.toBangla(text) else Digits.toLatin(text)
    }

    fun format(date: LocalDate, locale: Locale, banglaDigits: Boolean = locale.isBangla): String {
        val text = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
        return if (banglaDigits) Digits.toBangla(text) else Digits.toLatin(text)
    }
}
