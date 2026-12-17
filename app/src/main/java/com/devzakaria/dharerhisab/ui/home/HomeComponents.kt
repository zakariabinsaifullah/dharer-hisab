package com.devzakaria.dharerhisab.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.domain.ledger.ActivityItem
import com.devzakaria.dharerhisab.domain.ledger.MonthTotals
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.money.Currencies
import com.devzakaria.dharerhisab.ui.components.FlowIcon
import com.devzakaria.dharerhisab.ui.components.LedgerRow
import com.devzakaria.dharerhisab.ui.components.MoneyText
import com.devzakaria.dharerhisab.ui.components.firstGrapheme
import com.devzakaria.dharerhisab.ui.components.recordFlow
import com.devzakaria.dharerhisab.ui.components.repaymentFlow
import com.devzakaria.dharerhisab.ui.format.currentLocale
import com.devzakaria.dharerhisab.ui.format.formatShortDate
import com.devzakaria.dharerhisab.ui.format.formatMoney
import com.devzakaria.dharerhisab.ui.format.localizeDigits
import com.devzakaria.dharerhisab.ui.theme.DharerHisabTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

/**
 * The soft mint hero: logo, name and language switch on top, then a ring of how much has been repaid
 * overall, around the net balance once everything is settled.
 */
@Composable
fun HomeHeader(
    net: Money,
    repaidFraction: Float,
    hasRecords: Boolean,
    multipleCurrencies: Boolean,
    onLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DharerHisabTheme.headerColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(colors.top, colors.bottom)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_logo_mark), contentDescription = null, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = colors.content,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            LanguageSwitch(isBangla = currentLocale().language == "bn", onSelect = onLanguage)
        }
        val subtitle = when {
            !hasRecords -> R.string.home_empty_title
            net.minor > 0 -> R.string.home_net_positive
            net.minor < 0 -> R.string.home_net_negative
            else -> R.string.home_net_even
        }
        val percent = localizeDigits((repaidFraction * 100).roundToInt().toString())
        val ringColor = MaterialTheme.colorScheme.primary
        val trackColor = DharerHisabTheme.moneyColors.receiveTrack
        // The ring grows with the font size so its text always stays inside it.
        val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
        Box(Modifier.padding(top = 12.dp).size(232.dp * fontScale), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                drawArc(trackColor, startAngle = 150f, sweepAngle = 240f, useCenter = false, style = stroke)
                if (repaidFraction > 0f) {
                    drawArc(ringColor, startAngle = 150f, sweepAngle = 240f * repaidFraction, useCenter = false, style = stroke)
                }
            }
            Column(
                Modifier.padding(horizontal = 36.dp).semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.subtle,
                    textAlign = TextAlign.Center,
                )
                MoneyText(
                    Money(kotlin.math.abs(net.minor), net.currency),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.content,
                    fitWidth = true,
                )
                if (hasRecords) {
                    Text(
                        stringResource(R.string.home_repaid_percent, percent),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.subtle,
                    )
                }
            }
        }
        if (multipleCurrencies) {
            Text(
                stringResource(R.string.home_more_currencies),
                style = MaterialTheme.typography.bodySmall,
                color = colors.subtle,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** EN | বাংলা switch: white track with a green selected side. Each side is 40 dp tall. */
@Composable
private fun LanguageSwitch(isBangla: Boolean, onSelect: (AppLanguage) -> Unit) {
    val label = stringResource(R.string.settings_section_language)
    Row(
        Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .padding(3.dp)
            .selectableGroup()
            .semantics { contentDescription = label },
    ) {
        LanguageOption(stringResource(R.string.language_short_en), !isBangla) { onSelect(AppLanguage.ENGLISH) }
        LanguageOption(stringResource(R.string.language_name_bn), isBangla) { onSelect(AppLanguage.BANGLA) }
    }
}

@Composable
private fun LanguageOption(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Nusrat owes ৳3,000 / 20 May, 2 days late" with a Remind button when the money is owed to you. */
@Composable
fun DueRow(summary: DebtSummary, today: LocalDate, onOpen: () -> Unit, onRemind: () -> Unit) {
    val debt = summary.debt
    val due = debt.dueDate ?: return
    val money = DharerHisabTheme.moneyColors
    val lent = debt.direction == Direction.LENT
    val amount = formatMoney(summary.remaining)
    val days = ChronoUnit.DAYS.between(today, due)
    val date = formatShortDate(due, today)
    val subtitle = when {
        days < 0 -> pluralStringResource(R.plurals.due_days_late, (-days).toInt(), date, localizeDigits((-days).toString()))
        days == 0L -> stringResource(R.string.due_today, date)
        else -> pluralStringResource(R.plurals.due_days_left, days.toInt(), date, localizeDigits(days.toString()))
    }
    LedgerRow(
        onClick = onOpen,
        title = if (lent) stringResource(R.string.due_owes, summary.personName, amount) else stringResource(R.string.due_you_owe, summary.personName, amount),
        subtitle = subtitle,
        subtitleColor = if (days < 0) money.late else MaterialTheme.colorScheme.onSurfaceVariant,
        subtitleBold = days < 0,
        leading = {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (lent) money.receiveContainer else money.payContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    firstGrapheme(summary.personName),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (lent) money.onReceiveContainer else money.onPayContainer,
                )
            }
        },
        trailing = {
            if (lent) {
                // Quiet outlined button with green text, like the reference's secondary actions.
                OutlinedButton(
                    onClick = onRemind,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) { Text(stringResource(R.string.action_remind), color = MaterialTheme.colorScheme.primary) }
            }
        },
    )
}

/** Grouped bars of lent (green) and borrowed (orange) per month, with values in thousands when large. */
@Composable
fun MonthlyChart(months: List<MonthTotals>, currency: String, modifier: Modifier = Modifier) {
    val money = DharerHisabTheme.moneyColors
    val locale = currentLocale()
    val bangla = com.devzakaria.dharerhisab.ui.format.LocalNumberPrefs.current.banglaDigits(locale)
    val factor = Currencies.minorPerMajor(currency)
    val maxMajor = months.maxOf { maxOf(it.lentMinor, it.borrowedMinor) } / factor
    val inThousands = maxMajor >= 1_000
    fun label(minor: Long): String {
        val major = BigDecimal.valueOf(minor).divide(BigDecimal.valueOf(factor))
        val shown = if (inThousands) major.divide(BigDecimal(1000), 1, RoundingMode.HALF_UP).stripTrailingZeros() else major.setScale(0, RoundingMode.HALF_UP)
        val text = shown.toPlainString()
        return if (locale.language == "bn") {
            if (bangla) com.devzakaria.dharerhisab.domain.money.Digits.toBangla(text) else text
        } else {
            val shown = if (bangla) com.devzakaria.dharerhisab.domain.money.Digits.toBangla(text) else text
            if (inThousands) "${shown}k" else shown
        }
    }
    val maxMinor = months.maxOf { maxOf(it.lentMinor, it.borrowedMinor) }.coerceAtLeast(1)
    val monthFormatter = DateTimeFormatter.ofPattern("LLL", locale)

    val description = buildString {
        append(stringResource(R.string.chart_cd_title))
        append(". ")
        months.forEach {
            append(
                stringResource(
                    R.string.chart_cd_month,
                    it.month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                    formatMoney(Money(it.lentMinor, currency)),
                    formatMoney(Money(it.borrowedMinor, currency)),
                ),
            )
            append(". ")
        }
    }

    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Legend(stringResource(R.string.legend_lent), money.receiveBar)
            Legend(stringResource(R.string.legend_borrowed), money.payBar)
        }
        Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
            Row(Modifier.fillMaxWidth().height(140.dp), verticalAlignment = Alignment.Bottom) {
                months.forEach { month ->
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Bar(label(month.lentMinor), month.lentMinor.toFloat() / maxMinor, money.receiveBar)
                        Bar(label(month.borrowedMinor), month.borrowedMinor.toFloat() / maxMinor, money.payBar)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                months.forEachIndexed { index, month ->
                    val current = index == months.lastIndex
                    Text(
                        month.month.format(monthFormatter),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (current) FontWeight.Bold else null,
                        color = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Whether [MonthlyChart] shows values in thousands for these months. */
fun monthlyInThousands(months: List<MonthTotals>, currency: String): Boolean =
    months.maxOf { maxOf(it.lentMinor, it.borrowedMinor) } / Currencies.minorPerMajor(currency) >= 1_000

@Composable
private fun Bar(value: String, fraction: Float, color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.width(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Empty months get no number, as in the design.
        if (fraction > 0f) {
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Box(
            Modifier
                .width(26.dp)
                .height((104 * fraction).dp.coerceAtLeast(if (fraction > 0f) 3.dp else 0.dp))
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                .background(color),
        )
    }
}

@Composable
private fun Legend(text: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
