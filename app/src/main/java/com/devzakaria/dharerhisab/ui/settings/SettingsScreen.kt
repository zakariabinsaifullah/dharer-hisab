package com.devzakaria.dharerhisab.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.BuildConfig
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.data.backup.BackupPreview
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.data.settings.DigitPreference
import com.devzakaria.dharerhisab.data.settings.ThemeMode
import com.devzakaria.dharerhisab.domain.money.Currencies
import com.devzakaria.dharerhisab.domain.money.GroupingStyle
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import com.devzakaria.dharerhisab.ui.components.SectionCard
import com.devzakaria.dharerhisab.ui.components.TopLevelScaffold
import com.devzakaria.dharerhisab.ui.components.openAppNotificationSettings
import com.devzakaria.dharerhisab.ui.format.formatTimeOfDay
import com.devzakaria.dharerhisab.ui.format.localizeDigits
import java.time.LocalTime

@Composable
fun SettingsRoute(
    onOpenPrivacy: () -> Unit = {},
    onOpenLicences: () -> Unit = {},
    onOpenBatteryHelp: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    backupViewModel: BackupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backupState by backupViewModel.uiState.collectAsStateWithLifecycle()

    // The system file picker gives access to exactly the one file the user picks: no storage permission.
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(backupViewModel::exportBackup)
    }
    val saveExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let(backupViewModel::exportCsv)
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(backupViewModel::pickRestoreFile)
    }

    SettingsScreen(
        uiState = uiState,
        onLanguageSelected = viewModel::setLanguage,
        onThemeSelected = viewModel::setThemeMode,
        onRemindersEnabled = viewModel::setRemindersEnabled,
        onReminderTime = viewModel::setReminderTime,
        onCurrency = viewModel::setDefaultCurrency,
        onDigits = viewModel::setDigits,
        onGrouping = viewModel::setGrouping,
        busy = backupState.busy,
        onBackup = { saveBackup.launch(backupViewModel.backupFileName()) },
        onRestore = { openBackup.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
        onExport = { saveExport.launch(backupViewModel.exportFileName()) },
        onOpenPrivacy = onOpenPrivacy,
        onOpenLicences = onOpenLicences,
        onOpenBatteryHelp = onOpenBatteryHelp,
    )

    backupState.restorePreview?.let { preview ->
        RestoreConfirmDialog(preview, onConfirm = backupViewModel::confirmRestore, onDismiss = backupViewModel::cancelRestore)
    }
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    onRemindersEnabled: (Boolean) -> Unit = {},
    onReminderTime: (Int) -> Unit = {},
    onCurrency: (String) -> Unit = {},
    onDigits: (DigitPreference) -> Unit = {},
    onGrouping: (GroupingStyle) -> Unit = {},
    busy: Boolean = false,
    onBackup: () -> Unit = {},
    onRestore: () -> Unit = {},
    onExport: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenLicences: () -> Unit = {},
    onOpenBatteryHelp: () -> Unit = {},
) {
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    TopLevelScaffold(title = stringResource(R.string.nav_settings), modifier = modifier) { padding ->
        Column(Modifier.padding(padding)) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            ) {
                SectionHeader(R.string.settings_section_language)
                SectionCard {
                    Column(Modifier.selectableGroup().padding(vertical = 4.dp)) {
                        AppLanguage.entries.forEach { language ->
                            RadioRow(stringResource(language.labelRes()), uiState.language == language) { onLanguageSelected(language) }
                        }
                    }
                }

                SectionHeader(R.string.settings_section_theme)
                SectionCard {
                    Column(Modifier.selectableGroup().padding(vertical = 4.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            RadioRow(stringResource(mode.labelRes()), uiState.themeMode == mode) { onThemeSelected(mode) }
                        }
                    }
                }

                SectionHeader(R.string.settings_section_money)
                SectionCard {
                    LinkRow(stringResource(R.string.settings_default_currency), currencyLabel(uiState.defaultCurrency)) { dialog = SettingsDialog.CURRENCY }
                    Divider()
                    LinkRow(stringResource(R.string.settings_digits), stringResource(uiState.digits.labelRes())) { dialog = SettingsDialog.DIGITS }
                    Divider()
                    LinkRow(stringResource(R.string.settings_grouping), groupingExample(uiState.grouping)) { dialog = SettingsDialog.GROUPING }
                }

                SectionHeader(R.string.reminders_title)
                ReminderSettingsCard(uiState, onRemindersEnabled, onReminderTime, onOpenBatteryHelp)

                SectionHeader(R.string.settings_section_data)
                SectionCard {
                    LinkRow(stringResource(R.string.settings_backup), null, stringResource(R.string.settings_backup_hint), enabled = !busy, onClick = onBackup)
                    Divider()
                    LinkRow(stringResource(R.string.settings_restore), null, stringResource(R.string.settings_restore_hint), enabled = !busy, onClick = onRestore)
                    Divider()
                    LinkRow(stringResource(R.string.settings_export), null, stringResource(R.string.settings_export_hint), enabled = !busy, onClick = onExport)
                }
                Text(
                    stringResource(R.string.settings_data_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )

                SectionHeader(R.string.settings_section_about)
                SectionCard {
                    LinkRow(stringResource(R.string.privacy_title), null, onClick = onOpenPrivacy)
                    Divider()
                    LinkRow(stringResource(R.string.licences_title), null, onClick = onOpenLicences)
                    Divider()
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.settings_version, localizeDigits(BuildConfig.VERSION_NAME)),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            stringResource(R.string.settings_about_disclaimer),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    when (dialog) {
        SettingsDialog.CURRENCY -> ChoiceDialog(
            title = stringResource(R.string.settings_default_currency),
            options = Currencies.supported,
            selected = uiState.defaultCurrency,
            label = { currencyLabel(it) },
            onSelect = onCurrency,
            onDismiss = { dialog = null },
        )
        SettingsDialog.DIGITS -> ChoiceDialog(
            title = stringResource(R.string.settings_digits),
            options = DigitPreference.entries,
            selected = uiState.digits,
            label = { stringResource(it.labelRes()) },
            onSelect = onDigits,
            onDismiss = { dialog = null },
        )
        SettingsDialog.GROUPING -> ChoiceDialog(
            title = stringResource(R.string.settings_grouping),
            options = GroupingStyle.entries,
            selected = uiState.grouping,
            label = { groupingExample(it) },
            onSelect = onGrouping,
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

private enum class SettingsDialog { CURRENCY, DIGITS, GROUPING }

private fun currencyLabel(code: String) = Currencies.symbol(code).let { if (it == code) code else "$code $it" }

/** "1,23,456 (lakh)" or "123,456 (international)", in the chosen digits. */
@Composable
private fun groupingExample(grouping: GroupingStyle): String {
    val example = localizeDigits(MoneyFormatter.group("123456", grouping))
    return stringResource(if (grouping == GroupingStyle.LAKH) R.string.grouping_lakh else R.string.grouping_international, example)
}

@StringRes
private fun DigitPreference.labelRes(): Int = when (this) {
    DigitPreference.AUTO -> R.string.digits_auto
    DigitPreference.BANGLA -> R.string.digits_bangla
    DigitPreference.LATIN -> R.string.digits_english
}

@Composable
private fun RestoreConfirmDialog(preview: BackupPreview, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val counts = listOf(
        pluralStringResource(R.plurals.count_people, preview.people, localizeDigits(preview.people.toString())),
        pluralStringResource(R.plurals.count_records, preview.records, localizeDigits(preview.records.toString())),
        pluralStringResource(R.plurals.count_repayments, preview.repayments, localizeDigits(preview.repayments.toString())),
    ).joinToString(", ")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.restore_confirm_title)) },
        text = { Text(stringResource(R.string.restore_confirm_body, counts)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.restore_confirm_action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    RadioRow(label(option), option == selected, horizontalPadding = 0) {
                        onSelect(option)
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderSettingsCard(
    uiState: SettingsUiState,
    onEnabled: (Boolean) -> Unit,
    onTime: (Int) -> Unit,
    onBatteryHelp: () -> Unit,
) {
    val context = LocalContext.current
    var pickTime by remember { mutableStateOf(false) }
    val time = LocalTime.of(uiState.reminderMinuteOfDay / 60, uiState.reminderMinuteOfDay % 60)
    SectionCard {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = uiState.remindersEnabled, onValueChange = onEnabled, role = Role.Switch)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(R.string.settings_reminders_switch), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.settings_reminders_switch_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = uiState.remindersEnabled, onCheckedChange = null)
        }
        Divider()
        LinkRow(
            stringResource(R.string.settings_reminder_time),
            formatTimeOfDay(uiState.reminderMinuteOfDay),
            enabled = uiState.remindersEnabled,
        ) { pickTime = true }
        Divider()
        LinkRow(stringResource(R.string.settings_notification_settings), null) { context.openAppNotificationSettings() }
        Divider()
        LinkRow(stringResource(R.string.battery_help_title), null, onClick = onBatteryHelp)
    }
    if (pickTime) {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            title = { Text(stringResource(R.string.settings_reminder_time)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onTime(state.hour * 60 + state.minute)
                    pickTime = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun SectionHeader(@StringRes title: Int) {
    com.devzakaria.dharerhisab.ui.components.SectionHeader(stringResource(title), modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Divider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun LinkRow(
    label: String,
    value: String?,
    hint: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        value?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary) }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, horizontalPadding: Int = 16, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = horizontalPadding.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The whole row is the touch target, so the radio button itself has no click handler.
        RadioButton(selected = selected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
    }
}

@StringRes
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.ENGLISH -> R.string.language_name_en
    AppLanguage.BANGLA -> R.string.language_name_bn
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}
