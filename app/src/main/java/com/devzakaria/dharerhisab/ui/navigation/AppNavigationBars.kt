package com.devzakaria.dharerhisab.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devzakaria.dharerhisab.R

private val BarDestinations = listOf(
    TopLevelDestination.HOME,
    TopLevelDestination.PEOPLE,
    null, // the Add button
    TopLevelDestination.HISTORY,
    TopLevelDestination.SETTINGS,
)

/** Phone bottom bar: four places and a large green "+" in the middle. */
@Composable
fun AppBottomBar(
    current: TopLevelDestination?,
    onSelect: (TopLevelDestination) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(76.dp)
                    .padding(horizontal = 8.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarDestinations.forEach { destination ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (destination == null) {
                            AddButton(onAdd)
                        } else {
                            BarItem(destination, selected = destination == current, onClick = { onSelect(destination) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarItem(destination: TopLevelDestination, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = color,
        ) {
            Box(Modifier.size(width = 60.dp, height = 32.dp), contentAlignment = Alignment.Center) {
                Icon(if (selected) destination.selectedIcon else destination.unselectedIcon, contentDescription = null)
            }
        }
        // Labels shrink to fit their slot at large font sizes rather than being cut off.
        val labelStyle = MaterialTheme.typography.labelMedium
        Text(
            stringResource(destination.label),
            style = labelStyle,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = labelStyle.fontSize),
        )
    }
}

@Composable
private fun AddButton(onAdd: () -> Unit) {
    val label = stringResource(R.string.action_add_record)
    Surface(
        onClick = onAdd,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
            .size(56.dp)
            .semantics { contentDescription = label }
            .testTag("add-record-fab"),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(30.dp)) }
    }
}

/** Tablet and foldable layout: a rail with the same "+" on top. */
@Composable
fun AppNavigationRail(
    current: TopLevelDestination?,
    onSelect: (TopLevelDestination) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.action_add_record)
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        header = {
            FloatingActionButton(
                onClick = onAdd,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.semantics { contentDescription = label }.testTag("add-record-fab"),
            ) { Icon(Icons.Filled.Add, contentDescription = null) }
        },
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = destination == current
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(destination) },
                icon = { Icon(if (selected) destination.selectedIcon else destination.unselectedIcon, contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
            )
        }
    }
}
