package com.devzakaria.dharerhisab.ui.repayment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.DateField
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import com.devzakaria.dharerhisab.ui.components.FormTextField
import com.devzakaria.dharerhisab.ui.format.formatMoney
import com.devzakaria.dharerhisab.ui.format.labelRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepaymentScreen(
    onBack: () -> Unit,
    viewModel: RepaymentViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { if (it == RepaymentEvent.Saved) onBack() }
    }

    DetailScaffold(
        title = stringResource(if (state.isEdit) R.string.repayment_edit_title else R.string.repayment_add_title),
        onBack = onBack,
        whitePage = true,
    ) { padding ->
        val summary = state.summary
        if (state.loading) return@DetailScaffold
        CenteredContent(Modifier.padding(padding).imePadding()) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (summary != null) {
                    Text(summary.personName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.repayment_available, formatMoney(Money(state.availableMinor, state.currency))),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val amountError = state.errors.fields[Field.AMOUNT]
                OutlinedTextField(
                    colors = appFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    value = state.amountText,
                    onValueChange = viewModel::setAmount,
                    label = { Text(stringResource(R.string.field_amount)) },
                    suffix = { Text(state.currency) },
                    isError = amountError != null,
                    supportingText = {
                        val after = state.remainingAfter
                        when {
                            amountError != null -> Text(stringResource(amountError))
                            after != null -> Text(stringResource(R.string.repayment_remaining_after, formatMoney(after)))
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth().testTag("repayment-amount"),
                )
                AssistChip(onClick = viewModel::fillRemaining, label = { Text(stringResource(R.string.repayment_fill_full)) })

                DateField(
                    date = state.date,
                    onDateChange = { it?.let(viewModel::setDate) },
                    label = stringResource(R.string.field_repayment_date),
                    error = state.errors.fields[Field.REPAYMENT_DATE],
                    maxDate = state.today,
                    minDate = summary?.debt?.transactionDate,
                )

                Text(stringResource(R.string.field_method), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RepaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = state.method == method,
                            onClick = { viewModel.setMethod(method) },
                            label = { Text(stringResource(method.labelRes())) },
                        )
                    }
                }
                FormTextField(
                    state.note, viewModel::setNote, stringResource(R.string.field_note),
                    error = state.errors.fields[Field.NOTES], supportingText = stringResource(R.string.field_optional),
                )
                state.errors.general?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                Button(shape = MaterialTheme.shapes.small,
                    onClick = viewModel::save,
                    enabled = !state.saving && summary != null,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("save-repayment"),
                ) { Text(stringResource(R.string.action_save)) }
            }
        }
    }
}
