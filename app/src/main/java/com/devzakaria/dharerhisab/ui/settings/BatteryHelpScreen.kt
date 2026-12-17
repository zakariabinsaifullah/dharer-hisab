package com.devzakaria.dharerhisab.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import com.devzakaria.dharerhisab.ui.components.SectionCard

/** Phone families whose battery savers are known to delay or block background work. */
enum class PhoneFamily(val title: String, @param:StringRes val steps: Int, val manufacturers: Set<String>) {
    XIAOMI("Xiaomi, Redmi, POCO", R.string.battery_steps_xiaomi, setOf("xiaomi", "redmi", "poco")),
    OPPO("OPPO, realme, OnePlus", R.string.battery_steps_oppo, setOf("oppo", "realme", "oneplus")),
    VIVO("vivo, iQOO", R.string.battery_steps_vivo, setOf("vivo", "iqoo")),
    SAMSUNG("Samsung", R.string.battery_steps_samsung, setOf("samsung")),
    ;

    companion object {
        fun of(manufacturer: String): PhoneFamily? = entries.firstOrNull { manufacturer.lowercase() in it.manufacturers }
    }
}

/**
 * Help for reminders that never arrive. Shows the steps for this phone first. It only opens system
 * settings screens; the app never asks to be exempt from battery optimisation (Play restricts that).
 */
@Composable
fun BatteryHelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val mine = PhoneFamily.of(Build.MANUFACTURER)
    val ordered = listOfNotNull(mine) + PhoneFamily.entries.filter { it != mine }
    DetailScaffold(title = stringResource(R.string.battery_help_title), onBack = onBack, whitePage = true) { padding ->
        CenteredContent(Modifier.padding(padding)) {
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Text(stringResource(R.string.battery_help_intro), style = MaterialTheme.typography.bodyLarge) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { context.openBatterySettings() },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.battery_help_open_settings)) }
                        OutlinedButton(
                            onClick = { context.openAppInfo() },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.battery_help_open_app_info)) }
                    }
                }
                items(ordered) { family -> FamilyCard(family, isMine = family == mine) }
                item { FamilyCard(null, isMine = mine == null) }
            }
        }
    }
}

@Composable
private fun FamilyCard(family: PhoneFamily?, isMine: Boolean) {
    SectionCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isMine) {
                Text(
                    stringResource(R.string.battery_help_your_phone),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                family?.title ?: stringResource(R.string.battery_help_other_phones),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(family?.steps ?: R.string.battery_steps_other), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun Context.openBatterySettings() {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }.onFailure { openAppInfo() }
}

private fun Context.openAppInfo() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
