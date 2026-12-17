package com.devzakaria.dharerhisab.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.ui.components.CenteredContent
import com.devzakaria.dharerhisab.ui.components.DetailScaffold
import androidx.compose.foundation.layout.padding

/**
 * The privacy policy, in the app language. The same text is published on the web for the Play listing
 * (docs/privacy-policy.html). Paragraphs starting with "## " are headings.
 */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val paragraphs = stringArrayResource(R.array.privacy_policy)
    val contactHeading = stringResource(R.string.privacy_contact_heading)
    val contact = stringResource(R.string.privacy_contact, stringResource(R.string.support_email))
    DetailScaffold(title = stringResource(R.string.privacy_title), onBack = onBack, whitePage = true) { padding ->
        CenteredContent(Modifier.padding(padding)) {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { Text(stringResource(R.string.privacy_updated), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(paragraphs.toList() + listOf("## ${'$'}contactHeading", contact)) { paragraph ->
                    if (paragraph.startsWith("## ")) {
                        Text(
                            paragraph.removePrefix("## "),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 10.dp).semantics { heading() },
                        )
                    } else {
                        Text(paragraph, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
