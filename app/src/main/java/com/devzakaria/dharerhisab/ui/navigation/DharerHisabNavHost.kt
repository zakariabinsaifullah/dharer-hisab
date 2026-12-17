package com.devzakaria.dharerhisab.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.devzakaria.dharerhisab.ui.about.LicencesScreen
import com.devzakaria.dharerhisab.ui.about.PrivacyScreen
import com.devzakaria.dharerhisab.ui.debt.AddEditDebtScreen
import com.devzakaria.dharerhisab.ui.debt.DebtDetailScreen
import com.devzakaria.dharerhisab.ui.history.HistoryScreen
import com.devzakaria.dharerhisab.ui.home.HomeScreen
import com.devzakaria.dharerhisab.ui.people.EditPersonScreen
import com.devzakaria.dharerhisab.ui.people.PeopleScreen
import com.devzakaria.dharerhisab.ui.people.PersonDetailScreen
import com.devzakaria.dharerhisab.ui.repayment.RepaymentScreen
import com.devzakaria.dharerhisab.ui.settings.BatteryHelpScreen
import com.devzakaria.dharerhisab.ui.settings.SettingsRoute as SettingsScreenRoute

@Composable
fun DharerHisabNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    val back: () -> Unit = { navController.popBackStack() }
    val addRecord = { navController.navigate(AddEditDebtRoute()) }
    val openDebt = { id: String -> navController.navigate(DebtDetailRoute(id)) }
    val openPerson = { id: String -> navController.navigate(PersonDetailRoute(id)) }

    NavHost(navController = navController, startDestination = HomeRoute, modifier = modifier) {
        composable<HomeRoute> {
            HomeScreen(
                onAddRecord = addRecord,
                onOpenDebt = openDebt,
                onOpenPeople = { navController.navigateToTopLevel(TopLevelDestination.PEOPLE) },
                onOpenHistory = { navController.navigateToTopLevel(TopLevelDestination.HISTORY) },
            )
        }
        composable<PeopleRoute> {
            PeopleScreen(
                onAddPerson = { navController.navigate(EditPersonRoute()) },
                onOpenPerson = openPerson,
            )
        }
        composable<HistoryRoute> { HistoryScreen(onOpenDebt = openDebt) }
        composable<SettingsRoute> {
            SettingsScreenRoute(
                onOpenPrivacy = { navController.navigate(PrivacyRoute) },
                onOpenLicences = { navController.navigate(LicencesRoute) },
                onOpenBatteryHelp = { navController.navigate(BatteryHelpRoute) },
            )
        }
        composable<BatteryHelpRoute> { BatteryHelpScreen(onBack = back) }
        composable<PrivacyRoute> { PrivacyScreen(onBack = back) }
        composable<LicencesRoute> { LicencesScreen(onBack = back) }

        composable<PersonDetailRoute> {
            PersonDetailScreen(
                onBack = back,
                onEdit = { navController.navigate(EditPersonRoute(it)) },
                onAddRecord = { navController.navigate(AddEditDebtRoute(personId = it)) },
                onOpenDebt = openDebt,
            )
        }
        composable<EditPersonRoute> {
            EditPersonScreen(
                onBack = back,
                onSaved = { personId, wasNew ->
                    if (wasNew) {
                        // Replace the form with the new person's page.
                        navController.navigate(PersonDetailRoute(personId)) {
                            popUpTo<EditPersonRoute> { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
            )
        }
        composable<AddEditDebtRoute> {
            AddEditDebtScreen(
                onBack = back,
                onSaved = { debtId, wasNew ->
                    if (wasNew) {
                        navController.navigate(DebtDetailRoute(debtId)) {
                            popUpTo<AddEditDebtRoute> { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
            )
        }
        composable<DebtDetailRoute> {
            DebtDetailScreen(
                onBack = back,
                onEdit = { navController.navigate(AddEditDebtRoute(debtId = it)) },
                onOpenPerson = openPerson,
                onAddRepayment = { debtId, payFull -> navController.navigate(RepaymentRoute(debtId, payFull = payFull)) },
                onEditRepayment = { debtId, repaymentId -> navController.navigate(RepaymentRoute(debtId, repaymentId)) },
            )
        }
        composable<RepaymentRoute> { RepaymentScreen(onBack = back) }
    }
}

/** Switches tabs while keeping one copy of each tab and restoring its scroll and state. */
fun NavController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
