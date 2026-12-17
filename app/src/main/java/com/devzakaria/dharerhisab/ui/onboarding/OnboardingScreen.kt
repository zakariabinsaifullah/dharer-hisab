package com.devzakaria.dharerhisab.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.domain.money.Currencies
import com.devzakaria.dharerhisab.ui.components.DropdownField
import com.devzakaria.dharerhisab.ui.format.currentLocale
import com.devzakaria.dharerhisab.ui.format.localizeDigits

/**
 * First launch only: language, default currency, and a plain notice that records stay on this phone.
 * Every choice can be changed later in Settings.
 */
@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel = hiltViewModel()) {
    // Survives the screen being recreated when the language changes.
    var step by rememberSaveable { mutableIntStateOf(0) }
    val currency by viewModel.currency.collectAsStateWithLifecycle()

    // Surface (not a plain background) so texts get onSurface as their default colour in light and dark.
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(
            Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StepDots(step)
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (step) {
                        0 -> LanguageStep(onSelect = viewModel::setLanguage)
                        1 -> CurrencyStep(currency, viewModel::setCurrency)
                        else -> PrivacyStep()
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (step > 0) {
                        TextButton(onClick = { step-- }, modifier = Modifier.heightIn(min = 52.dp)) { Text(stringResource(R.string.action_back)) }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { if (step < 2) step++ else viewModel.finish() },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 52.dp).widthIn(min = 140.dp),
                    ) { Text(stringResource(if (step < 2) R.string.action_next else R.string.onboarding_get_started)) }
                }
            }
        }
    }
}

@Composable
private fun StepDots(step: Int) {
    val label = stringResource(R.string.onboarding_step, localizeDigits((step + 1).toString()), localizeDigits("3"))
    Row(Modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            Box(
                Modifier
                    .size(width = if (index == step) 24.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(if (index == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@Composable
private fun LanguageStep(onSelect: (AppLanguage) -> Unit) {
    val bangla = currentLocale().language == "bn"
    Image(painterResource(R.drawable.ic_logo_mark), contentDescription = null, modifier = Modifier.size(88.dp))
    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
    Text(
        stringResource(R.string.onboarding_tagline),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.heightIn(min = 8.dp))
    Text(stringResource(R.string.onboarding_choose_language), style = MaterialTheme.typography.titleMedium)
    LanguageButton(stringResource(R.string.language_name_bn), selected = bangla) { onSelect(AppLanguage.BANGLA) }
    LanguageButton(stringResource(R.string.language_name_en), selected = !bangla) { onSelect(AppLanguage.ENGLISH) }
}

@Composable
private fun LanguageButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    if (selected) {
        Button(onClick = onClick, shape = MaterialTheme.shapes.small, modifier = modifier) {
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    } else {
        OutlinedButton(onClick = onClick, shape = MaterialTheme.shapes.small, modifier = modifier) {
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun CurrencyStep(currency: String, onSelect: (String) -> Unit) {
    Text(stringResource(R.string.onboarding_currency_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text(
        stringResource(R.string.onboarding_currency_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    DropdownField(
        selected = currency,
        options = Currencies.supported,
        optionLabel = { code -> Currencies.symbol(code).let { if (it == code) code else "$code $it" } },
        onSelect = onSelect,
        label = stringResource(R.string.field_currency),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PrivacyStep() {
    Text(stringResource(R.string.onboarding_privacy_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    PrivacyPoint(Icons.Outlined.Lock, stringResource(R.string.onboarding_point_local))
    PrivacyPoint(Icons.Outlined.CloudOff, stringResource(R.string.onboarding_point_no_account))
    PrivacyPoint(Icons.Outlined.SaveAlt, stringResource(R.string.onboarding_point_backup))
}

@Composable
private fun PrivacyPoint(icon: ImageVector, text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(top = 10.dp))
    }
}
