package com.devzakaria.dharerhisab.ui.debt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import com.devzakaria.dharerhisab.ui.components.rememberNotificationPermissionRequest
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.ui.components.appFieldColors
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.money.Currencies
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.DateField
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import com.devzakaria.dharerhisab.ui.components.DropdownField
import com.devzakaria.dharerhisab.ui.components.FormTextField
import com.devzakaria.dharerhisab.ui.components.PickContactButton
import com.devzakaria.dharerhisab.ui.components.rememberContactPicker
import com.devzakaria.dharerhisab.ui.components.PersonAvatar
import com.devzakaria.dharerhisab.ui.format.labelRes

@Composable
fun AddEditDebtScreen(
    onBack: () -> Unit,
    onSaved: (debtId: String, wasNew: Boolean) -> Unit,
    viewModel: AddEditDebtViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // After saving a new record with a reminder, ask for notifications, then continue either way.
    var pendingSave by remember { mutableStateOf<DebtFormEvent.Saved?>(null) }
    val requestPermission = rememberNotificationPermissionRequest { _ ->
        pendingSave?.let { onSaved(it.debtId, it.wasNew) }
        pendingSave = null
    }
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            if (event is DebtFormEvent.Saved) {
                if (event.askNotificationPermission) {
                    pendingSave = event
                    requestPermission()
                } else {
                    onSaved(event.debtId, event.wasNew)
                }
            }
        }
    }

    DetailScaffold(
        title = stringResource(if (state.isEdit) R.string.debt_edit_title else R.string.debt_add_title),
        onBack = onBack,
        whitePage = true,
    ) { padding ->
        if (state.loading) return@DetailScaffold
        CenteredContent(Modifier.padding(padding).imePadding()) {
            DebtForm(state, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebtForm(state: DebtFormUiState, viewModel: AddEditDebtViewModel) {
    val errors = state.errors.fields
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DirectionSelector(state.direction, enabled = !state.lockedByRepayments, onSelect = viewModel::setDirection)
        if (state.lockedByRepayments) {
            Text(
                stringResource(R.string.debt_form_locked_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        PersonPicker(state, viewModel)
        if (!state.lockedByRepayments) {
            val pickContact = rememberContactPicker { viewModel.pickContact(it.name, it.phone) }
            PickContactButton(onClick = pickContact)
        }

        // Only for a new person: their phone can be saved with this first record.
        AnimatedVisibility(visible = state.willAddNewPerson) {
            FormTextField(
                state.personPhone, viewModel::setPersonPhone, stringResource(R.string.person_field_phone),
                error = state.errors.fields[Field.PHONE],
                supportingText = stringResource(R.string.debt_form_new_person_phone_hint),
                keyboardType = KeyboardType.Phone,
                modifier = Modifier.testTag("person-phone"),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                colors = appFieldColors(),
                shape = MaterialTheme.shapes.medium,
                value = state.amountText,
                onValueChange = viewModel::setAmount,
                label = { Text(stringResource(R.string.field_amount)) },
                isError = errors[Field.AMOUNT] != null,
                supportingText = errors[Field.AMOUNT]?.let { { Text(stringResource(it)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).testTag("amount"),
            )
            DropdownField(
                selected = state.currency,
                options = Currencies.supported,
                optionLabel = { code -> Currencies.symbol(code).let { if (it == code) code else "$code $it" } },
                onSelect = viewModel::setCurrency,
                label = stringResource(R.string.field_currency),
                enabled = !state.lockedByRepayments,
                error = errors[Field.CURRENCY],
                modifier = Modifier.weight(0.7f),
            )
        }

        DateField(
            date = state.transactionDate,
            onDateChange = { it?.let(viewModel::setTransactionDate) },
            label = stringResource(R.string.field_transaction_date),
            error = errors[Field.TRANSACTION_DATE],
            maxDate = state.today,
        )

        TextButton(onClick = viewModel::toggleMore) {
            Icon(if (state.showMore) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
            Text(stringResource(R.string.debt_form_more_details), modifier = Modifier.padding(start = 8.dp))
        }

        if (state.showMore) {
            DateField(
                date = state.dueDate,
                onDateChange = viewModel::setDueDate,
                label = stringResource(R.string.field_due_date),
                error = errors[Field.DUE_DATE],
                clearable = true,
                minDate = state.transactionDate,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { viewModel.setDueInDays(7) }, label = { Text(stringResource(R.string.due_in_one_week)) })
                AssistChip(onClick = { viewModel.setDueInDays(30) }, label = { Text(stringResource(R.string.due_in_one_month)) })
            }
            if (!state.isEdit && state.dueDate != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(value = state.remind, onValueChange = viewModel::setRemind, role = Role.Switch),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.reminders_remind_me), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.reminders_default_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = state.remind, onCheckedChange = null)
                }
            }
            DropdownField(
                selected = state.category,
                options = listOf<Category?>(null) + Category.entries,
                optionLabel = { category -> stringResource(category?.labelRes() ?: R.string.category_none) },
                onSelect = viewModel::setCategory,
                label = stringResource(R.string.field_category),
            )
            FormTextField(
                state.description, viewModel::setDescription, stringResource(R.string.field_description),
                error = errors[Field.DESCRIPTION], supportingText = stringResource(R.string.field_description_hint),
            )
            FormTextField(
                state.notes, viewModel::setNotes, stringResource(R.string.field_notes),
                error = errors[Field.NOTES], singleLine = false, minLines = 3,
            )
        }

        state.errors.general?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }

        Button(shape = MaterialTheme.shapes.small,
            onClick = viewModel::save,
            enabled = !state.saving,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("save"),
        ) { Text(stringResource(R.string.action_save)) }
    }
}

@Composable
private fun DirectionSelector(selected: Direction, enabled: Boolean, onSelect: (Direction) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        Direction.entries.forEachIndexed { index, direction ->
            SegmentedButton(
                selected = selected == direction,
                onClick = { onSelect(direction) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, Direction.entries.size),
                icon = {
                    Icon(
                        if (direction == Direction.LENT) Icons.Filled.SouthWest else Icons.Filled.NorthEast,
                        contentDescription = null,
                    )
                },
            ) { Text(stringResource(direction.labelRes())) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonPicker(state: DebtFormUiState, viewModel: AddEditDebtViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val query = state.personQuery.trim()
    val matches = state.people.filter { query.isEmpty() || it.name.contains(query, ignoreCase = true) }.take(8)
    val error = state.errors.fields[Field.PERSON]

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            colors = appFieldColors(),
            shape = MaterialTheme.shapes.medium,
            value = state.personQuery,
            onValueChange = {
                viewModel.setPersonQuery(it)
                expanded = true
            },
            label = { Text(stringResource(R.string.field_person)) },
            isError = error != null,
            supportingText = when {
                error != null -> { { Text(stringResource(error)) } }
                state.willAddNewPerson -> { { Text(stringResource(R.string.debt_form_new_person_hint)) } }
                else -> null
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable).fillMaxWidth().testTag("person"),
        )
        // Only existing people are suggested. A new name needs no extra tap: the hint under the
        // field says it will be added, and the popup never covers the next field.
        ExposedDropdownMenu(expanded = expanded && matches.isNotEmpty(), onDismissRequest = { expanded = false }) {
            matches.forEach { person ->
                DropdownMenuItem(
                    text = { Text(person.name) },
                    leadingIcon = { PersonAvatar(person.name, size = 32.dp) },
                    onClick = {
                        viewModel.selectPerson(person)
                        expanded = false
                    },
                )
            }
        }
    }
}
