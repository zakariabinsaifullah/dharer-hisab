package com.devzakaria.dharerhisab.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.HistoryKind
import com.devzakaria.dharerhisab.domain.ledger.HistoryStatus
import com.devzakaria.dharerhisab.ui.components.ActivityRow
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.EmptyState
import com.devzakaria.dharerhisab.ui.components.TopLevelScaffold
import com.devzakaria.dharerhisab.ui.components.appFieldColors
import com.devzakaria.dharerhisab.ui.components.cardItems
import com.devzakaria.dharerhisab.ui.format.currentLocale
import com.devzakaria.dharerhisab.ui.format.localizeDigits
import java.time.format.DateTimeFormatter

/** Every record and repayment, newest first, grouped by month, with search and filters. */
@Composable
fun HistoryScreen(
    onOpenDebt: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query = state.query
    TopLevelScaffold(
        title = stringResource(R.string.nav_history),
        modifier = modifier,
        actions = {
            IconButton(onClick = viewModel::toggleOrder) {
                Icon(
                    Icons.AutoMirrored.Filled.Sort,
                    contentDescription = stringResource(if (query.newestFirst) R.string.history_sort_oldest else R.string.history_sort_newest),
                )
            }
        },
    ) { padding ->
        CenteredContent(Modifier.padding(padding)) {
            Column {
                OutlinedTextField(
                    value = query.text,
                    onValueChange = viewModel::setText,
                    colors = appFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    placeholder = { Text(stringResource(R.string.history_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.text.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setText("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KindChip(HistoryKind.LENT, R.string.filter_lent, query.kinds, viewModel::toggleKind)
                    KindChip(HistoryKind.BORROWED, R.string.filter_borrowed, query.kinds, viewModel::toggleKind)
                    KindChip(HistoryKind.REPAYMENTS, R.string.history_filter_repayments, query.kinds, viewModel::toggleKind)
                    StatusChip(HistoryStatus.ACTIVE, R.string.status_active, query.statuses, viewModel::toggleStatus)
                    StatusChip(HistoryStatus.OVERDUE, R.string.status_overdue, query.statuses, viewModel::toggleStatus)
                    StatusChip(HistoryStatus.SETTLED, R.string.status_settled, query.statuses, viewModel::toggleStatus)
                    if (state.currencies.size > 1) {
                        state.currencies.forEach { currency ->
                            FilterChip(
                                selected = query.currency == currency,
                                onClick = { viewModel.setCurrency(if (query.currency == currency) null else currency) },
                                label = { Text(currency) },
                            )
                        }
                    }
                }
                when {
                    state.loading -> Unit
                    !state.hasAnyHistory -> EmptyState(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.history_empty_title),
                        body = stringResource(R.string.history_empty_body),
                    )
                    state.months.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        EmptyState(
                            icon = Icons.Outlined.SearchOff,
                            title = stringResource(R.string.history_no_matches_title),
                            body = stringResource(R.string.history_no_matches_body),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        TextButton(onClick = viewModel::clearFilters) { Text(stringResource(R.string.history_clear_filters)) }
                    }
                    else -> HistoryList(state, onOpenDebt)
                }
            }
        }
    }
}

@Composable
private fun HistoryList(state: HistoryUiState, onOpenDebt: (String) -> Unit) {
    val locale = currentLocale()
    val monthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
    LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)) {
        state.months.forEach { group ->
            item(key = "month-${group.month}") {
                Text(
                    localizeDigits(group.month.format(monthFormat)),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
                )
            }
            cardItems(group.items, key = { it.key }) { item ->
                ActivityRow(item, onOpen = { onOpenDebt(item.debtId) })
            }
        }
    }
}

@Composable
private fun KindChip(kind: HistoryKind, label: Int, selected: Set<HistoryKind>, onToggle: (HistoryKind) -> Unit) {
    FilterChip(selected = kind in selected, onClick = { onToggle(kind) }, label = { Text(stringResource(label)) })
}

@Composable
private fun StatusChip(status: HistoryStatus, label: Int, selected: Set<HistoryStatus>, onToggle: (HistoryStatus) -> Unit) {
    FilterChip(selected = status in selected, onClick = { onToggle(status) }, label = { Text(stringResource(label)) })
}
