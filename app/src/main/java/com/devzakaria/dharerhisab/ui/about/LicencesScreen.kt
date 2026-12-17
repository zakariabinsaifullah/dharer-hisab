package com.devzakaria.dharerhisab.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import com.devzakaria.dharerhisab.ui.components.SectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Component(val name: String, val owner: String, val licence: String)

// Names of software and licences are not translated.
private val Components = listOf(
    Component("Hind Siliguri font", "Indian Type Foundry", OFL),
    Component("Android Jetpack (Compose, Room, WorkManager, DataStore, Navigation, Lifecycle, AppCompat, Core)", "The Android Open Source Project", APACHE),
    Component("Material Components and Material Icons for Compose", "Google", APACHE),
    Component("Dagger and Hilt", "Google", APACHE),
    Component("Kotlin, kotlinx.coroutines, kotlinx.serialization", "JetBrains", APACHE),
)

private const val APACHE = "Apache License 2.0"
private const val OFL = "SIL Open Font License 1.1"

/** Open-source software and fonts used by the app, with their full licence texts. */
@Composable
fun LicencesScreen(onBack: () -> Unit) {
    var openLicence by rememberSaveable { mutableStateOf<String?>(null) }
    DetailScaffold(title = stringResource(R.string.licences_title), onBack = onBack, whitePage = true) { padding ->
        CenteredContent(Modifier.padding(padding)) {
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Text(stringResource(R.string.licences_intro), style = MaterialTheme.typography.bodyLarge) }
                items(Components) { component ->
                    SectionCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(component.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${component.owner} · ${component.licence}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item {
                    Column {
                        TextButton(onClick = { openLicence = if (openLicence == APACHE) null else APACHE }) { Text(APACHE) }
                        TextButton(onClick = { openLicence = if (openLicence == OFL) null else OFL }) { Text(OFL) }
                    }
                }
                openLicence?.let { licence ->
                    item(key = licence) { LicenceText(if (licence == APACHE) "licenses/apache-2.0.txt" else "licenses/hind_siliguri_OFL.txt") }
                }
            }
        }
    }
}

@Composable
private fun LicenceText(assetPath: String) {
    val context = LocalContext.current
    var text by rememberSaveable(assetPath) { mutableStateOf("") }
    LaunchedEffect(assetPath) {
        text = withContext(Dispatchers.IO) { context.assets.open(assetPath).bufferedReader().use { it.readText() } }
    }
    Text(text, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp))
}
