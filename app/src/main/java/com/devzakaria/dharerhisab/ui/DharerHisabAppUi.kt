package com.devzakaria.dharerhisab.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.devzakaria.dharerhisab.DeepLink
import com.devzakaria.dharerhisab.ui.navigation.AddEditDebtRoute
import com.devzakaria.dharerhisab.ui.navigation.DebtDetailRoute
import com.devzakaria.dharerhisab.ui.navigation.RepaymentRoute
import com.devzakaria.dharerhisab.ui.navigation.AppBottomBar
import com.devzakaria.dharerhisab.ui.navigation.AppNavigationRail
import com.devzakaria.dharerhisab.ui.navigation.DharerHisabNavHost
import com.devzakaria.dharerhisab.ui.navigation.TopLevelDestination
import com.devzakaria.dharerhisab.ui.navigation.navigateToTopLevel
import com.devzakaria.dharerhisab.ui.snackbar.LocalSnackbarHostState
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarManager

/**
 * App shell. Phones get the design's bottom bar with a centre "+"; tablets and foldables get a rail.
 * Navigation is hidden on full-screen flows such as Add record.
 */
@Composable
fun DharerHisabAppUi(
    snackbarManager: SnackbarManager,
    deepLink: DeepLink? = null,
    onDeepLinkHandled: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    // A tapped reminder opens its record, or goes straight to adding a repayment.
    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        navController.navigate(DebtDetailRoute(link.debtId)) { launchSingleTop = true }
        if (link.addRepayment) navController.navigate(RepaymentRoute(link.debtId))
        onDeepLinkHandled()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(snackbarManager) {
        snackbarManager.messages.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(message.message),
                actionLabel = message.actionLabel?.let(resources::getString),
                duration = if (message.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) message.onAction?.invoke()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentTopLevel = TopLevelDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
    }
    val layout = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfoV2())
    val useBottomBar = layout == NavigationSuiteType.NavigationBar
    val showNavigation = currentTopLevel != null
    val select = { destination: TopLevelDestination -> navController.navigateToTopLevel(destination) }
    val add = { navController.navigate(AddEditDebtRoute()) }

    Surface(color = MaterialTheme.colorScheme.background) {
        CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
            // The NavHost keeps the same place in the tree whatever is shown around it, so its state survives.
            Row(Modifier.fillMaxSize()) {
                if (showNavigation && !useBottomBar) {
                    AppNavigationRail(currentTopLevel, select, add)
                }
                Column(Modifier.weight(1f)) {
                    val showBar = showNavigation && useBottomBar
                    Box(
                        Modifier
                            .weight(1f)
                            // The bar already pads for the system navigation bar; screens must not pad again.
                            .let { if (showBar) it.consumeWindowInsets(WindowInsets.navigationBars) else it },
                    ) {
                        DharerHisabNavHost(navController = navController)
                    }
                    if (showBar) {
                        AppBottomBar(currentTopLevel, select, add)
                    }
                }
            }
        }
    }
}
