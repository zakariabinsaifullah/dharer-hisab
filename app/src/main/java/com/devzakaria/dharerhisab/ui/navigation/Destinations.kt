package com.devzakaria.dharerhisab.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.devzakaria.dharerhisab.R
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

@Serializable data object PeopleRoute

@Serializable data object HistoryRoute

@Serializable data object SettingsRoute

@Serializable data object PrivacyRoute

@Serializable data object LicencesRoute

@Serializable data object BatteryHelpRoute

@Serializable data class PersonDetailRoute(val personId: String)

/** Add a person when [personId] is null, otherwise edit them. */
@Serializable data class EditPersonRoute(val personId: String? = null)

/** Add a record when [debtId] is null (optionally for [personId]), otherwise edit it. */
@Serializable data class AddEditDebtRoute(val debtId: String? = null, val personId: String? = null)

@Serializable data class DebtDetailRoute(val debtId: String)

/** Add a repayment, or edit [repaymentId]. [payFull] prefills the whole remaining balance. */
@Serializable data class RepaymentRoute(val debtId: String, val repaymentId: String? = null, val payFull: Boolean = false)

/** The four places in the bottom bar (phones) or navigation rail (tablets). "Add" sits between them as a button. */
enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(HomeRoute, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    PEOPLE(PeopleRoute, R.string.nav_people, Icons.Filled.Groups, Icons.Outlined.Groups),
    HISTORY(HistoryRoute, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    SETTINGS(SettingsRoute, R.string.nav_settings, Icons.Filled.Tune, Icons.Outlined.Tune),
}
