package com.devzakaria.dharerhisab.ui.debt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.status
import com.devzakaria.dharerhisab.domain.model.DebtDetail
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.model.Repayment
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.ConfirmDialog
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import com.devzakaria.dharerhisab.ui.components.FlowIcon
import com.devzakaria.dharerhisab.ui.components.LedgerRow
import com.devzakaria.dharerhisab.ui.components.SectionCard
import com.devzakaria.dharerhisab.ui.components.SectionHeader
import com.devzakaria.dharerhisab.ui.components.cardItems
import com.devzakaria.dharerhisab.ui.components.recordFlow
import com.devzakaria.dharerhisab.ui.components.repaymentFlow
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.ui.theme.DharerHisabTheme
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.StrokeCap
import com.devzakaria.dharerhisab.ui.components.MoneyText
import com.devzakaria.dharerhisab.ui.components.StatusChip
import com.devzakaria.dharerhisab.ui.components.directionColor
import com.devzakaria.dharerhisab.ui.format.formatDate
import com.devzakaria.dharerhisab.ui.format.formatMoney
import com.devzakaria.dharerhisab.ui.format.labelRes
import java.time.LocalDate

@Composable
fun DebtDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onAddRepayment: (debtId: String, payFull: Boolean) -> Unit,
    onEditRepayment: (debtId: String, repaymentId: String) -> Unit,
    viewModel: DebtDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDeleteDebt by remember { mutableStateOf(false) }
    var repaymentToDelete by remember { mutableStateOf<Repayment?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { if (it == DebtDetailEvent.Deleted) onBack() }
    }

    val detail = state.detail
    DetailScaffold(
        title = detail?.summary?.personName.orEmpty(),
        onBack = onBack,
        actions = {
            if (detail != null) {
                IconButton(onClick = { onEdit(viewModel.debtId) }) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit))
                }
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.debt_open_person)) },
                        onClick = {
                            menuOpen = false
                            onOpenPerson(detail.summary.debt.personId)
                        },
                    )
                    if (detail.summary.isSettled) {
                        val archived = detail.summary.debt.isArchived
                        DropdownMenuItem(
                            text = { Text(stringResource(if (archived) R.string.action_unarchive else R.string.action_archive)) },
                            onClick = {
                                menuOpen = false
                                viewModel.setArchived(!archived)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        onClick = {
                            menuOpen = false
                            confirmDeleteDebt = true
                        },
                    )
                }
            }
        },
    ) { padding ->
        when {
            state.loading -> Unit
            detail == null -> Text(
                stringResource(R.string.error_debt_not_found),
                modifier = Modifier.padding(padding).padding(16.dp),
            )
            else -> CenteredContent(Modifier.padding(padding)) {
                DebtDetailContent(
                    detail = detail,
                    reminder = state.reminder,
                    onReminderChange = viewModel::setReminder,
                    today = state.today,
                    onAddRepayment = { payFull -> onAddRepayment(viewModel.debtId, payFull) },
                    onEditRepayment = { onEditRepayment(viewModel.debtId, it.id) },
                    onDeleteRepayment = { repaymentToDelete = it },
                )
            }
        }
    }

    if (confirmDeleteDebt) {
        ConfirmDialog(
            title = stringResource(R.string.debt_delete_title),
            text = stringResource(R.string.debt_delete_body),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                confirmDeleteDebt = false
                viewModel.deleteDebt()
            },
            onDismiss = { confirmDeleteDebt = false },
        )
    }
    repaymentToDelete?.let { repayment ->
        val currency = detail?.summary?.debt?.amount?.currency ?: return@let
        ConfirmDialog(
            title = stringResource(R.string.repayment_delete_title),
            text = stringResource(
                R.string.repayment_delete_body,
                formatMoney(Money(repayment.amountMinor, currency)),
                formatDate(repayment.date),
            ),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                repaymentToDelete = null
                viewModel.deleteRepayment(repayment.id)
            },
            onDismiss = { repaymentToDelete = null },
        )
    }
}

@Composable
private fun DebtDetailContent(
    detail: DebtDetail,
    reminder: com.devzakaria.dharerhisab.domain.ledger.ReminderSettings?,
    onReminderChange: (com.devzakaria.dharerhisab.domain.ledger.ReminderSettings?) -> Unit,
    today: LocalDate,
    onAddRepayment: (payFull: Boolean) -> Unit,
    onEditRepayment: (Repayment) -> Unit,
    onDeleteRepayment: (Repayment) -> Unit,
) {
    val summary = detail.summary
    val debt = summary.debt
    val currency = debt.amount.currency
    val money = DharerHisabTheme.moneyColors
    val lent = debt.direction == Direction.LENT
    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "summary") {
            SectionCard(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), elevated = true) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowIcon(debt.direction, debt.direction.recordFlow())
                        Text(stringResource(debt.direction.labelRes()), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusChip(summary.status(today))
                    }
                    Text(
                        stringResource(R.string.field_remaining),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    MoneyText(
                        summary.remaining,
                        style = MaterialTheme.typography.displayMedium,
                        color = directionColor(debt.direction),
                        modifier = Modifier.testTag("remaining"),
                        fitWidth = true,
                    )
                    val progress = if (debt.amount.minor == 0L) 0f else (summary.repaidMinor.toDouble() / debt.amount.minor).toFloat()
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (lent) money.receiveBar else money.payBar,
                        trackColor = if (lent) money.receiveTrack else money.payTrack,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                    DetailLine(R.string.field_original_amount, formatMoney(debt.amount))
                    DetailLine(R.string.field_repaid, formatMoney(Money(summary.repaidMinor, currency)))
                }
            }
        }
        if (!summary.isSettled) {
            item(key = "actions") {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(shape = MaterialTheme.shapes.small,
                        onClick = { onAddRepayment(false) },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("add-repayment"),
                    ) { Text(stringResource(R.string.action_add_repayment)) }
                    OutlinedButton(shape = MaterialTheme.shapes.small, onClick = { onAddRepayment(true) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.action_pay_full))
                    }
                }
            }
        }
        if (!summary.isSettled) {
            item(key = "reminders") {
                ReminderCard(
                    reminder = reminder,
                    dueDate = debt.dueDate,
                    today = today,
                    onChange = onReminderChange,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        item(key = "info") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SectionHeader(stringResource(R.string.debt_section_details))
                SectionCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DetailLine(R.string.field_transaction_date, formatDate(debt.transactionDate))
                        debt.dueDate?.let { DetailLine(R.string.field_due_date, formatDate(it)) }
                        debt.category?.let { DetailLine(R.string.field_category, stringResource(it.labelRes())) }
                        debt.description?.let { DetailLine(R.string.field_description, it) }
                        debt.notes?.let { DetailLine(R.string.field_notes, it) }
                    }
                }
            }
        }
        item(key = "history-title") {
            SectionHeader(stringResource(R.string.debt_section_repayments), modifier = Modifier.padding(horizontal = 20.dp))
        }
        if (detail.repayments.isEmpty()) {
            item(key = "history-empty") {
                Text(
                    stringResource(R.string.debt_no_repayments),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        cardItems(detail.repayments, key = { it.id }) { repayment ->
            LedgerRow(
                onClick = { onEditRepayment(repayment) },
                leading = { FlowIcon(debt.direction, debt.direction.repaymentFlow()) },
                title = formatMoney(Money(repayment.amountMinor, currency)),
                subtitle = listOfNotNull(
                    formatDate(repayment.date),
                    repayment.method?.let { stringResource(it.labelRes()) },
                    repayment.note,
                ).joinToString(" · "),
                trailing = {
                    IconButton(onClick = { onDeleteRepayment(repayment) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.repayment_delete_title))
                    }
                },
            )
        }
    }
}

@Composable
private fun DetailLine(label: Int, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 16.dp))
    }
}
