package com.devzakaria.dharerhisab.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable

/**
 * Text fields have a light grey fill. The resting outline keeps at least 3:1 contrast,
 * as input borders must be visible to people with low vision.
 */
@Composable
fun appFieldColors(): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        // Light grey fill, as in clean form layouts; the border stays visible for low vision.
        focusedContainerColor = scheme.surfaceVariant,
        unfocusedContainerColor = scheme.surfaceVariant,
        disabledContainerColor = scheme.surfaceContainerHighest,
        errorContainerColor = scheme.surfaceVariant,
        unfocusedBorderColor = scheme.outline,
    )
}
