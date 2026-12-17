package com.devzakaria.dharerhisab.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.ActivityItem
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.ui.format.formatMoney
import com.devzakaria.dharerhisab.ui.format.formatShortDate

/** One line of recent activity: a new record or a repayment. */
@Composable
fun ActivityRow(item: ActivityItem, onOpen: () -> Unit) {
    when (item) {
        is ActivityItem.RecordAdded -> {
            val summary = item.summary
            val debt = summary.debt
            val date = formatShortDate(debt.transactionDate)
            val remaining = formatMoney(summary.remaining)
            val lent = debt.direction == Direction.LENT
            LedgerRow(
                onClick = onOpen,
                leading = { FlowIcon(debt.direction, debt.direction.recordFlow()) },
                title = stringResource(if (lent) R.string.activity_lent else R.string.activity_borrowed, summary.personName),
                subtitle = when {
                    summary.isSettled -> stringResource(R.string.activity_sub_settled, date)
                    lent -> stringResource(R.string.activity_sub_owes, date, remaining)
                    else -> stringResource(R.string.activity_sub_you_owe, date, remaining)
                },
                trailing = { MoneyText(debt.amount, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) },
            )
        }
        is ActivityItem.RepaymentMade -> {
            val activity = item.activity
            val lent = activity.direction == Direction.LENT
            val date = formatShortDate(activity.repayment.date)
            val remaining = item.remainingMinor
            LedgerRow(
                onClick = onOpen,
                leading = { FlowIcon(activity.direction, activity.direction.repaymentFlow()) },
                title = stringResource(if (lent) R.string.activity_received else R.string.activity_paid, activity.personName),
                subtitle = when {
                    remaining == null || remaining == 0L -> stringResource(R.string.activity_sub_settled, date)
                    lent -> stringResource(R.string.activity_sub_still_owes, date, formatMoney(Money(remaining, activity.currency)))
                    else -> stringResource(R.string.activity_sub_you_still_owe, date, formatMoney(Money(remaining, activity.currency)))
                },
                trailing = {
                    MoneyText(
                        Money(activity.repayment.amountMinor, activity.currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        }
    }
}
