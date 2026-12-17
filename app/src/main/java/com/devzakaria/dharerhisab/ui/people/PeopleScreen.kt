package com.devzakaria.dharerhisab.ui.people

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.EmptyState
import com.devzakaria.dharerhisab.ui.components.LedgerRow
import com.devzakaria.dharerhisab.ui.components.MaxContentWidth
import com.devzakaria.dharerhisab.ui.components.TopLevelScaffold
import com.devzakaria.dharerhisab.ui.components.appFieldColors
import com.devzakaria.dharerhisab.ui.components.balanceSummaryText
import com.devzakaria.dharerhisab.ui.components.cardItems
import com.devzakaria.dharerhisab.ui.components.firstGrapheme

@Composable
fun PeopleScreen(
    onAddPerson: () -> Unit,
    onOpenPerson: (String) -> Unit,
    viewModel: PeopleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TopLevelScaffold(
        title = stringResource(R.string.nav_people),
        actions = {
            IconButton(onClick = onAddPerson) {
                Icon(Icons.Filled.PersonAdd, contentDescription = stringResource(R.string.action_add_person))
            }
        },
    ) { padding ->
        CenteredContent(Modifier.padding(padding)) {
            Column {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    colors = appFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    placeholder = { Text(stringResource(R.string.people_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                )
                FilterChip(
                    selected = state.showArchived,
                    onClick = { viewModel.setShowArchived(!state.showArchived) },
                    label = { Text(stringResource(R.string.people_filter_archived)) },
                    leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                when {
                    state.loading -> Unit
                    state.noMatches -> EmptyState(
                        icon = Icons.Outlined.SearchOff,
                        title = stringResource(R.string.people_no_matches_title),
                        body = stringResource(R.string.people_no_matches_body),
                    )
                    state.rows.isEmpty() && state.showArchived -> EmptyState(
                        icon = Icons.Outlined.Archive,
                        title = stringResource(R.string.people_no_archived_title),
                        body = stringResource(R.string.people_no_archived_body),
                    )
                    state.rows.isEmpty() -> EmptyState(
                        icon = Icons.Outlined.Groups,
                        title = stringResource(R.string.people_empty_title),
                        body = stringResource(R.string.people_empty_body),
                    )
                    else -> LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
                        cardItems(state.rows, key = { it.person.id }) { row ->
                            LedgerRow(
                                onClick = { onOpenPerson(row.person.id) },
                                leading = { Initial(row.person.name) },
                                title = row.person.name,
                                subtitle = balanceSummaryText(row.totals),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Initial(name: String, modifier: Modifier = Modifier) {
    Box(
        modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(firstGrapheme(name), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
