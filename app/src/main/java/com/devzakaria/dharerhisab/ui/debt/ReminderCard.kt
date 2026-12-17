package com.devzakaria.dharerhisab.ui.debt

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.devzakaria.dharerhisab.ui.components.DateField
import com.devzakaria.dharerhisab.ui.components.SectionCard
import com.devzakaria.dharerhisab.ui.components.SectionHeader
import com.devzakaria.dharerhisab.ui.components.rememberNotificationPermissionRequest
import com.devzakaria.dharerhisab.ui.components.rememberNotificationsAllowed
import com.devzakaria.dharerhisab.ui.format.localizeDigits
import java.time.LocalDate

/**
 * Reminder settings for one record. Changes save immediately. Turning reminders on asks for the
 * notification permission at that moment, never earlier.
 */
@Composable
fun ReminderCard(
    reminder: ReminderSettings?,
    dueDate: LocalDate?,
    today: LocalDate,
    onChange: (ReminderSettings?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allowed = rememberNotificationsAllowed()
    val requestPermission = rememberNotificationPermissionRequest()
    Column(modifier) {
        SectionHeader(stringResource(R.string.reminders_title))
        SectionCard {
            SwitchRow(
                label = stringResource(R.string.reminders_remind_me),
                checked = reminder != null,
                onCheckedChange = { on ->
                    onChange(if (on) ReminderSettings() else null)
                    if (on) requestPermission()
                },
            )
            if (reminder != null) {
                if (!allowed) {
                    Row(
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            stringResource(R.string.reminders_notifications_off),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = requestPermission) { Text(stringResource(R.string.action_turn_on)) }
                    }
                }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                if (dueDate != null) {
                    ChoiceRow(
                        label = stringResource(R.string.reminders_before_due),
                        choices = ReminderSettings.DaysBeforeChoices,
                        selected = reminder.daysBefore,
                        onSelect = { onChange(reminder.copy(daysBefore = it)) },
                    )
                    SwitchRow(
                        label = stringResource(R.string.reminders_on_due_date),
                        checked = reminder.onDueDate,
                        onCheckedChange = { onChange(reminder.copy(onDueDate = it)) },
                    )
                    ChoiceRow(
                        label = stringResource(R.string.reminders_overdue_every),
                        choices = ReminderSettings.OverdueEveryChoices,
                        selected = reminder.overdueEveryDays,
                        onSelect = { onChange(reminder.copy(overdueEveryDays = it)) },
                    )
                } else {
                    Text(
                        stringResource(R.string.reminders_no_due_date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                DateField(
                    date = reminder.customDate,
                    onDateChange = { onChange(reminder.copy(customDate = it)) },
                    label = stringResource(R.string.reminders_follow_up),
                    clearable = true,
                    minDate = today,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** "Off · 1 day · 3 days · 7 days" as chips. */
@Composable
private fun ChoiceRow(label: String, choices: List<Int>, selected: Int?, onSelect: (Int?) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(stringResource(R.string.reminders_off)) })
            choices.forEach { days ->
                FilterChip(
                    selected = selected == days,
                    onClick = { onSelect(days) },
                    label = { Text(pluralStringResource(R.plurals.day_count, days, localizeDigits(days.toString()))) },
                )
            }
        }
    }
}
