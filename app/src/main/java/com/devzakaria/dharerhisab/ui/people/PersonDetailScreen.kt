package com.devzakaria.dharerhisab.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.ui.components.BalanceRows
import com.devzakaria.dharerhisab.ui.components.SectionCard
import com.devzakaria.dharerhisab.ui.components.cardItems
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.ConfirmDialog
import com.devzakaria.dharerhisab.ui.components.DebtRow
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import com.devzakaria.dharerhisab.ui.components.PersonAvatar
import com.devzakaria.dharerhisab.ui.components.SectionTitle

@Composable
fun PersonDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onAddRecord: (String) -> Unit,
    onOpenDebt: (String) -> Unit,
    viewModel: PersonDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { if (it == PersonDetailEvent.Deleted) onBack() }
    }

    val person = state.person
    DetailScaffold(
        title = person?.name.orEmpty(),
        onBack = onBack,
        actions = {
            if (person != null) {
                IconButton(onClick = { onEdit(person.id) }) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit))
                }
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(if (person.isArchived) R.string.action_unarchive else R.string.action_archive))
                        },
                        onClick = {
                            menuOpen = false
                            viewModel.setArchived(!person.isArchived)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        onClick = {
                            menuOpen = false
                            confirmDelete = true
                        },
                    )
                }
            }
        },
        floatingActionButton = {
            if (person != null) {
                val label = stringResource(R.string.action_add_record)
                ExtendedFloatingActionButton(
                    onClick = { onAddRecord(person.id) },
                    modifier = Modifier.semantics { contentDescription = label },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.action_add_record)) },
                )
            }
        },
    ) { padding ->
        if (person == null) return@DetailScaffold
        CenteredContent(Modifier.padding(padding)) {
            LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                item(key = "header") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        PersonAvatar(person.name, size = 56.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(person.name, style = MaterialTheme.typography.titleMedium)
                            person.phone?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                            person.email?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            if (person.isArchived) {
                                Text(
                                    stringResource(R.string.person_archived_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    person.notes?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
                item(key = "totals") {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (state.overviews.isEmpty()) {
                            Text(stringResource(R.string.balance_none), style = MaterialTheme.typography.bodyLarge)
                        }
                        if (state.overviews.isNotEmpty()) {
                            SectionCard {
                                state.overviews.forEach { BalanceRows(it, showCurrency = state.overviews.size > 1, hideEmptySides = true) }
                            }
                        }
                    }
                }
                if (state.hasAnyDebts) {
                    item(key = "filter") {
                        SectionTitle(stringResource(R.string.person_records_title))
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
                            val options = listOf(
                                DirectionFilter.ALL to R.string.filter_all,
                                DirectionFilter.LENT to R.string.filter_lent,
                                DirectionFilter.BORROWED to R.string.filter_borrowed,
                            )
                            options.forEachIndexed { index, (value, label) ->
                                SegmentedButton(
                                    selected = state.filter == value,
                                    onClick = { viewModel.setFilter(value) },
                                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                                ) { Text(stringResource(label)) }
                            }
                        }
                    }
                    cardItems(state.debts, key = { it.debt.id }) { summary ->
                        DebtRow(summary, state.today, onClick = { onOpenDebt(summary.debt.id) }, showPerson = false)
                    }
                } else {
                    item(key = "empty") {
                        Text(
                            stringResource(R.string.person_no_records),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete && person != null) {
        ConfirmDialog(
            title = stringResource(R.string.person_delete_title),
            text = stringResource(R.string.person_delete_body, person.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                confirmDelete = false
                viewModel.delete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
