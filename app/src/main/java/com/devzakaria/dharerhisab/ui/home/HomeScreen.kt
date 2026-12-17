package com.devzakaria.dharerhisab.ui.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import com.devzakaria.dharerhisab.ui.components.rememberNotificationPermissionRequest
import com.devzakaria.dharerhisab.ui.components.rememberNotificationsAllowed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import com.devzakaria.dharerhisab.ui.components.ActivityRow
import com.devzakaria.dharerhisab.ui.components.BalanceRows
import com.devzakaria.dharerhisab.ui.components.MaxContentWidth
import com.devzakaria.dharerhisab.ui.components.MoreLink
import com.devzakaria.dharerhisab.ui.components.SectionHeader
import com.devzakaria.dharerhisab.ui.format.DateText
import com.devzakaria.dharerhisab.ui.format.currentLocale
import com.devzakaria.dharerhisab.ui.format.numberStyle
import com.devzakaria.dharerhisab.ui.snackbar.LocalSnackbarHostState
import com.devzakaria.dharerhisab.ui.theme.DharerHisabTheme

@Composable
fun HomeScreen(
    onAddRecord: () -> Unit,
    onOpenDebt: (String) -> Unit,
    onOpenPeople: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val reminderText = reminderTextBuilder()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) },
        // The hero draws behind the status bar and pads itself.
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (state.loading) return@Scaffold
        HomeContent(
            state = state,
            modifier = Modifier.padding(padding),
            onLanguage = viewModel::setLanguage,
            onAddRecord = onAddRecord,
            onOpenDebt = onOpenDebt,
            onOpenPeople = onOpenPeople,
            onOpenHistory = onOpenHistory,
            onRemind = { summary -> context.shareReminder(reminderText(summary)) },
        )
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    modifier: Modifier,
    onLanguage: (AppLanguage) -> Unit,
    onAddRecord: () -> Unit,
    onOpenDebt: (String) -> Unit,
    onOpenPeople: () -> Unit,
    onOpenHistory: () -> Unit,
    onRemind: (DebtSummary) -> Unit,
) {
    val first = state.overviews.firstOrNull()
    val net = Money(first?.netMinor ?: 0L, first?.currency ?: state.defaultCurrency)
    val repaid = first?.let {
        val total = it.lentMinor + it.borrowedMinor
        if (total <= 0L) 0f else ((it.lentRepaidMinor + it.borrowedRepaidMinor).toDouble() / total).toFloat().coerceIn(0f, 1f)
    } ?: 0f
    val divider: @Composable () -> Unit = {
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item(key = "header") {
                HomeHeader(
                    net = net,
                    repaidFraction = repaid,
                    hasRecords = state.hasRecords,
                    multipleCurrencies = state.overviews.size > 1,
                    onLanguage = onLanguage,
                )
            }
            item(key = "balance") {
                SheetBlock(first = true) {
                    if (state.overviews.isEmpty()) {
                        EmptyBlock(onAddRecord)
                    } else {
                        SectionHeader(
                            stringResource(R.string.home_section_balance),
                            action = stringResource(R.string.home_balance_link),
                            onAction = onOpenPeople,
                            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
                        )
                        // The main currency always shows both sides; extra currencies hide a side with no records.
                        state.overviews.forEachIndexed { index, overview ->
                            BalanceRows(
                                overview,
                                showCurrency = state.overviews.size > 1,
                                onClick = onOpenPeople,
                                hideEmptySides = index > 0,
                            )
                        }
                    }
                }
            }
            if (state.wantsReminders) {
                item(key = "notifications-off") { NotificationsOffBanner() }
            }
            if (state.dueItems.isNotEmpty()) {
                item(key = "due") {
                    SheetBlock {
                        SectionHeader(
                            stringResource(R.string.home_section_due),
                            action = stringResource(R.string.action_see_all),
                            onAction = onOpenHistory,
                            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
                        )
                        state.dueItems.forEachIndexed { index, summary ->
                            if (index > 0) divider()
                            DueRow(summary, state.today, onOpen = { onOpenDebt(summary.debt.id) }, onRemind = { onRemind(summary) })
                        }
                    }
                }
            }
            if (state.recent.isNotEmpty()) {
                item(key = "recent") {
                    SheetBlock {
                        SectionHeader(stringResource(R.string.home_section_recent), modifier = Modifier.padding(horizontal = 16.dp))
                        state.recent.forEachIndexed { index, item ->
                            if (index > 0) divider()
                            ActivityRow(item, onOpen = { onOpenDebt(item.debtId) })
                        }
                        MoreLink(stringResource(R.string.action_see_more), onClick = onOpenHistory)
                    }
                }
            }
            val currency = state.monthlyCurrency
            if (state.monthly.isNotEmpty() && currency != null) {
                item(key = "monthly") {
                    SheetBlock {
                        val caption = listOfNotNull(
                            stringResource(R.string.chart_in_thousands).takeIf { monthlyInThousands(state.monthly, currency) },
                            currency.takeIf { state.overviews.size > 1 },
                        ).joinToString(", ").ifEmpty { null }
                        SectionHeader(
                            stringResource(R.string.home_section_monthly),
                            trailingText = caption,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        MonthlyChart(state.monthly, currency)
                    }
                }
            }
        }
        // Keeps scrolled content from running under the clock and status icons.
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(DharerHisabTheme.headerColors.top),
        )
    }
}

/**
 * A white section on the grey ground. Sections are separated by grey bands; the first one rounds its
 * top corners and tucks up over the hero.
 */
@Composable
private fun SheetBlock(first: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = if (first) RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp) else RectangleShape,
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .let { if (first) it.overlapUp(20.dp) else it.padding(top = 8.dp) },
        ) {
            Column(Modifier.padding(bottom = 8.dp), content = content)
        }
    }
}

/** Shown only when some record has a reminder but the phone blocks notifications. */
@Composable
private fun NotificationsOffBanner() {
    val allowed = rememberNotificationsAllowed()
    val request = rememberNotificationPermissionRequest()
    if (allowed) return
    SheetBlock {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(
                stringResource(R.string.home_notifications_off),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = request) { Text(stringResource(R.string.action_turn_on)) }
        }
    }
}

@Composable
private fun EmptyBlock(onAddRecord: () -> Unit) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.home_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onAddRecord,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.action_add_record), textAlign = TextAlign.Center) }
    }
}

/** Pulls the content up by [amount] and shrinks its layout height to match, so nothing below moves. */
private fun Modifier.overlapUp(amount: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = amount.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}

/** Builds the reminder text in the app language. The user picks the app and sends it themselves. */
@Composable
private fun reminderTextBuilder(): (DebtSummary) -> String {
    val withDate = stringResource(R.string.remind_message_due)
    val withoutDate = stringResource(R.string.remind_message)
    // Capture the current language's formatting now; the text is built later, on click.
    val locale = currentLocale()
    val style = numberStyle()
    return { summary ->
        val amount = MoneyFormatter.format(summary.remaining, style)
        val due = summary.debt.dueDate
        if (due != null) {
            String.format(locale, withDate, summary.personName, amount, DateText.format(due, locale, style.digits == com.devzakaria.dharerhisab.domain.money.DigitStyle.BANGLA))
        } else {
            String.format(locale, withoutDate, summary.personName, amount)
        }
    }
}

/** Opens the system share sheet. Nothing is sent unless the user chooses an app and sends it. */
private fun Context.shareReminder(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(send, getString(R.string.remind_chooser)))
}
