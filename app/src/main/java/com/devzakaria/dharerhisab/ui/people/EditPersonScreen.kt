package com.devzakaria.dharerhisab.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import com.devzakaria.dharerhisab.ui.components.FormTextField
import com.devzakaria.dharerhisab.ui.components.PickContactButton
import com.devzakaria.dharerhisab.ui.components.rememberContactPicker

@Composable
fun EditPersonScreen(
    onBack: () -> Unit,
    onSaved: (personId: String, wasNew: Boolean) -> Unit,
    viewModel: EditPersonViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { if (it is EditPersonEvent.Saved) onSaved(it.personId, it.wasNew) }
    }

    DetailScaffold(
        title = stringResource(if (state.isEdit) R.string.person_edit_title else R.string.person_add_title),
        onBack = onBack,
        whitePage = true,
    ) { padding ->
        if (state.loading) return@DetailScaffold
        CenteredContent(Modifier.padding(padding).imePadding()) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val errors = state.errors.fields
                if (!state.isEdit) {
                    val pickContact = rememberContactPicker { viewModel.fillFromContact(it.name, it.phone) }
                    PickContactButton(onClick = pickContact)
                }
                FormTextField(state.name, viewModel::setName, stringResource(R.string.person_field_name), error = errors[Field.NAME])
                FormTextField(
                    state.phone, viewModel::setPhone, stringResource(R.string.person_field_phone),
                    error = errors[Field.PHONE], supportingText = stringResource(R.string.field_optional),
                    keyboardType = KeyboardType.Phone,
                )
                FormTextField(
                    state.email, viewModel::setEmail, stringResource(R.string.person_field_email),
                    error = errors[Field.EMAIL], supportingText = stringResource(R.string.field_optional),
                    keyboardType = KeyboardType.Email,
                )
                FormTextField(
                    state.notes, viewModel::setNotes, stringResource(R.string.field_notes),
                    error = errors[Field.NOTES], supportingText = stringResource(R.string.field_optional),
                    singleLine = false, minLines = 3,
                )
                state.errors.general?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
                Button(shape = MaterialTheme.shapes.small, onClick = viewModel::save, enabled = !state.saving, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
