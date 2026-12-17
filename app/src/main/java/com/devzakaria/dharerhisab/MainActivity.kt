package com.devzakaria.dharerhisab

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.devzakaria.dharerhisab.data.settings.DigitPreference
import com.devzakaria.dharerhisab.data.settings.ThemeMode
import com.devzakaria.dharerhisab.domain.money.GroupingStyle
import com.devzakaria.dharerhisab.ui.format.LocalNumberPrefs
import com.devzakaria.dharerhisab.ui.format.NumberPrefs
import com.devzakaria.dharerhisab.ui.onboarding.OnboardingScreen
import com.devzakaria.dharerhisab.ui.DharerHisabAppUi
import com.devzakaria.dharerhisab.reminders.ReminderNotifier
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarManager
import com.devzakaria.dharerhisab.ui.theme.DharerHisabTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The only activity. It extends AppCompatActivity because AppCompat's per-app language
 * support (AppCompatDelegate.setApplicationLocales) needs it on Android 12 and lower.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: MainActivityViewModel by viewModels()

    @Inject
    lateinit var snackbarManager: SnackbarManager

    @Inject
    lateinit var reminderNotifier: ReminderNotifier

    /** A record to open because a reminder notification was tapped. */
    private var deepLink by mutableStateOf<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var uiState: MainUiState by mutableStateOf(MainUiState.Loading)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { uiState = it }
            }
        }
        // Keep the splash screen until settings are loaded, so the theme never flashes.
        splashScreen.setKeepOnScreenCondition { uiState is MainUiState.Loading }

        enableEdgeToEdge()
        // Channel names follow the app language; the activity is recreated when it changes.
        reminderNotifier.createChannels(this)
        deepLink = DeepLink.from(intent)

        setContent {
            val darkTheme = shouldUseDarkTheme(uiState)

            // Match status and navigation bar icons to the app theme, not only the system theme.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                )
                onDispose {}
            }

            val settings = (uiState as? MainUiState.Ready)?.settings
            DharerHisabTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalNumberPrefs provides NumberPrefs(settings?.digits ?: DigitPreference.AUTO, settings?.grouping ?: GroupingStyle.LAKH),
                ) {
                    // The root Surface gives every screen the theme's background and default text colour,
                    // so text without an explicit colour is never black on the dark theme.
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        when {
                            settings == null -> Unit
                            !settings.onboardingDone -> OnboardingScreen()
                            else -> DharerHisabAppUi(
                                snackbarManager = snackbarManager,
                                deepLink = deepLink,
                                onDeepLinkHandled = { deepLink = null },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        DeepLink.from(intent)?.let { deepLink = it }
    }

    companion object {
        const val ACTION_OPEN_RECORD = "com.devzakaria.dharerhisab.action.OPEN_RECORD"
        const val ACTION_ADD_REPAYMENT = "com.devzakaria.dharerhisab.action.ADD_REPAYMENT"
        const val EXTRA_DEBT_ID = "debt_id"
    }
}

/** Where a notification tap should take the user. */
data class DeepLink(val debtId: String, val addRepayment: Boolean) {
    companion object {
        fun from(intent: Intent?): DeepLink? {
            val debtId = intent?.getStringExtra(MainActivity.EXTRA_DEBT_ID) ?: return null
            return when (intent.action) {
                MainActivity.ACTION_OPEN_RECORD -> DeepLink(debtId, addRepayment = false)
                MainActivity.ACTION_ADD_REPAYMENT -> DeepLink(debtId, addRepayment = true)
                else -> null
            }
        }
    }
}

@Composable
private fun shouldUseDarkTheme(uiState: MainUiState): Boolean = when (uiState) {
    MainUiState.Loading -> isSystemInDarkTheme()
    is MainUiState.Ready -> when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}
