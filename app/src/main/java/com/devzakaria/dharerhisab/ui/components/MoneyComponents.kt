package com.devzakaria.dharerhisab.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.CurrencyOverview
import com.devzakaria.dharerhisab.domain.ledger.status
import com.devzakaria.dharerhisab.domain.model.DebtStatus
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.ui.format.formatShortDate
import com.devzakaria.dharerhisab.ui.format.formatMoney
import com.devzakaria.dharerhisab.ui.format.labelRes
import com.devzakaria.dharerhisab.ui.format.localizeDigits
import com.devzakaria.dharerhisab.ui.theme.DharerHisabTheme
import java.time.LocalDate

/** Digits line up in columns ("tabular figures"), so amounts are easy to compare. */
@Composable
fun MoneyText(
    money: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    /** Shrink to fit one line instead of cutting off (for big amounts and large font settings). */
    fitWidth: Boolean = false,
) {
    Text(
        text = formatMoney(money),
        modifier = modifier,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        autoSize = if (fitWidth) TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = style.fontSize) else null,
    )
}

/** Lent money is money to receive (green); borrowed money is money to pay (orange). */
@Composable
fun directionColor(direction: Direction): Color =
    if (direction == Direction.LENT) DharerHisabTheme.moneyColors.receive else DharerHisabTheme.moneyColors.pay

/** Which way money moved in this line: out of your pocket, or into it. */
enum class MoneyFlow { OUT, IN }

/**
 * 40 dp rounded tile with an arrow, as in the design's transaction rows. The tint says which side of
 * the ledger (receive or pay); the arrow says which way the money moved.
 */
@Composable
fun FlowIcon(direction: Direction, flow: MoneyFlow, modifier: Modifier = Modifier) {
    val colors = DharerHisabTheme.moneyColors
    val lent = direction == Direction.LENT
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (lent) colors.receiveContainer else colors.payContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (flow == MoneyFlow.OUT) Icons.AutoMirrored.Filled.CallMade else Icons.AutoMirrored.Filled.CallReceived,
            contentDescription = stringResource(if (flow == MoneyFlow.OUT) R.string.cd_money_out else R.string.cd_money_in),
            tint = if (lent) colors.onReceiveContainer else colors.onPayContainer,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** A new record moves money out when you lend, and in when you borrow. */
fun Direction.recordFlow(): MoneyFlow = if (this == Direction.LENT) MoneyFlow.OUT else MoneyFlow.IN

/** A repayment moves money in when you are repaid, and out when you repay. */
fun Direction.repaymentFlow(): MoneyFlow = if (this == Direction.LENT) MoneyFlow.IN else MoneyFlow.OUT

@Composable
fun StatusChip(status: DebtStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val money = DharerHisabTheme.moneyColors
    val (container, content) = when (status) {
        DebtStatus.OVERDUE -> scheme.errorContainer to scheme.onErrorContainer
        DebtStatus.SETTLED -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
        DebtStatus.PARTIALLY_PAID -> money.payContainer to money.onPayContainer
        DebtStatus.ACTIVE -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }
    Surface(shape = CircleShape, color = container, contentColor = content, modifier = modifier) {
        Text(
            text = stringResource(status.labelRes()),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

/** One record in a list: who, which side, the remaining amount and its status. */
@Composable
fun DebtRow(
    summary: DebtSummary,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPerson: Boolean = true,
) {
    val debt = summary.debt
    val directionText = stringResource(debt.direction.labelRes())
    val headline = if (showPerson) summary.personName else debt.description ?: directionText
    val details = listOfNotNull(
        directionText.takeIf { headline != it },
        debt.description.takeIf { showPerson },
        debt.dueDate?.let { stringResource(R.string.debt_due_on, formatShortDate(it, today)) } ?: formatShortDate(debt.transactionDate, today),
    ).joinToString(" · ")
    val shownAmount = if (summary.isSettled) debt.amount else summary.remaining

    LedgerRow(
        onClick = onClick,
        modifier = modifier,
        leading = { FlowIcon(debt.direction, debt.direction.recordFlow()) },
        title = headline,
        subtitle = details,
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MoneyText(
                    shownAmount,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.isSettled) MaterialTheme.colorScheme.onSurfaceVariant else directionColor(debt.direction),
                )
                StatusChip(summary.status(today))
            }
        },
    )
}

/** The design's list row: leading tile or avatar, a bold title, a grey line, and something on the right. */
@Composable
fun LedgerRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    subtitleBold: Boolean = false,
    leading: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
                fontWeight = if (subtitleBold) FontWeight.SemiBold else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

/**
 * "You will receive" and "You will pay" for one currency, as list rows: icon, label and what was lent
 * or borrowed on the left, the remaining amount on the right, and a thin bar of what is repaid.
 */
@Composable
fun BalanceRows(
    overview: CurrencyOverview,
    modifier: Modifier = Modifier,
    showCurrency: Boolean = false,
    onClick: (() -> Unit)? = null,
    /** Hide a side that has no records at all (a person's page, and extra currencies on Home). */
    hideEmptySides: Boolean = false,
) {
    val showReceive = !hideEmptySides || overview.lentMinor > 0
    val showPay = !hideEmptySides || overview.borrowedMinor > 0
    Column(modifier) {
        if (showCurrency) {
            Text(
                overview.currency,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 10.dp),
            )
        }
        if (showReceive) BalanceRow(
            label = stringResource(R.string.balance_to_receive),
            remaining = Money(overview.toReceiveMinor, overview.currency),
            caption = stringResource(
                R.string.balance_receive_caption,
                formatMoney(Money(overview.lentRepaidMinor, overview.currency)),
                formatMoney(Money(overview.lentMinor, overview.currency)),
            ),
            progress = fraction(overview.lentRepaidMinor, overview.lentMinor),
            direction = Direction.LENT,
            onClick = onClick,
        )
        if (showReceive && showPay) {
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (showPay) BalanceRow(
            label = stringResource(R.string.balance_to_pay),
            remaining = Money(overview.toPayMinor, overview.currency),
            caption = stringResource(
                R.string.balance_pay_caption,
                formatMoney(Money(overview.borrowedRepaidMinor, overview.currency)),
                formatMoney(Money(overview.borrowedMinor, overview.currency)),
            ),
            progress = fraction(overview.borrowedRepaidMinor, overview.borrowedMinor),
            direction = Direction.BORROWED,
            onClick = onClick,
        )
    }
}

private fun fraction(part: Long, whole: Long): Float = if (whole <= 0L) 0f else (part.toDouble() / whole).toFloat().coerceIn(0f, 1f)

@Composable
private fun BalanceRow(
    label: String,
    remaining: Money,
    caption: String,
    progress: Float,
    direction: Direction,
    onClick: (() -> Unit)?,
) {
    val colors = DharerHisabTheme.moneyColors
    val lent = direction == Direction.LENT
    val amount = formatMoney(remaining)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .clearAndSetSemantics {
                contentDescription = "$label, $amount. $caption"
                if (onClick != null) role = Role.Button
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowIcon(direction, if (lent) MoneyFlow.IN else MoneyFlow.OUT)
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            MoneyText(
                remaining,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (lent) colors.receive else colors.pay,
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = if (lent) colors.receiveBar else colors.payBar,
            trackColor = if (lent) colors.receiveTrack else colors.payTrack,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

/** "To receive ৳500 · To pay ৳200", or "No outstanding balance". */
@Composable
fun balanceSummaryText(totals: List<com.devzakaria.dharerhisab.domain.ledger.CurrencyTotals>): String {
    if (totals.isEmpty()) return stringResource(R.string.balance_none)
    val parts = mutableListOf<String>()
    totals.forEach { t ->
        if (t.toReceiveMinor > 0) parts += stringResource(R.string.balance_receive_short, formatMoney(Money(t.toReceiveMinor, t.currency)))
        if (t.toPayMinor > 0) parts += stringResource(R.string.balance_pay_short, formatMoney(Money(t.toPayMinor, t.currency)))
    }
    return parts.joinToString(" · ")
}

/** "3 active records", with the count in the app language's digits. */
@Composable
fun activeRecordsText(count: Int): String =
    pluralStringResource(R.plurals.active_records, count, localizeDigits(count.toString()))

/** Small spacer helper for lists. */
@Composable
fun VSpace(height: Int) = Spacer(Modifier.height(height.dp))
