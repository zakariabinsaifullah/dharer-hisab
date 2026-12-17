package com.devzakaria.dharerhisab

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.devzakaria.dharerhisab.data.db.DharerHisabDatabase
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end check of requirements §10 items 1–6 on a real device or emulator:
 * lend to a new person, repay in parts, settle, borrow from the same person,
 * and see both on one profile and on the dashboard.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MainFlowTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun startWithEmptyLedgerInEnglish() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DharerHisabDatabase.NAME)
        useEnglish(context)
        // Every tap and check below also runs Google's Accessibility Test Framework (touch target size,
        // contrast, missing labels) on the whole screen and fails the test on any error.
        compose.enableAccessibilityChecks()
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun close() = scenario.close()

    /**
     * The test reads English labels. Android applies a language change asynchronously and then
     * recreates the screen, so change it only when needed and wait until it has taken effect
     * before the screen is opened.
     */
    private fun useEnglish(context: Context) {
        // Already English (for example a fresh install on an English device): change nothing, because
        // even a no-op change makes Android recreate the screen after the test has attached to it.
        if (context.resources.configuration.locales[0].language == "en") return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // AppCompat ignores changes until an activity exists, so use the system service directly.
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager.applicationLocales.toLanguageTags() != "en") {
                localeManager.applicationLocales = LocaleList.forLanguageTags("en")
            }
            val deadline = System.currentTimeMillis() + 5_000
            // Wait for the change to reach this process before the screen is opened.
            while (context.resources.configuration.locales[0].language != "en" && System.currentTimeMillis() < deadline) {
                Thread.sleep(100)
            }
        } else {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))
            }
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        try {
            compose.waitUntilAtLeastOneExists(matcher, timeoutMillis = 10_000)
        } catch (e: ComposeTimeoutException) {
            // Print what is on screen to Logcat (tag MainFlowTest) to make failures easy to diagnose.
            compose.onAllNodes(isRoot()).printToLog("MainFlowTest")
            throw e
        }
    }

    private fun repay(amount: String) {
        compose.onNodeWithTag("add-repayment").performClick()
        waitFor(hasTestTag("repayment-amount"))
        compose.onNodeWithTag("repayment-amount").performTextInput(amount)
        compose.onNodeWithTag("save-repayment").performClick()
        waitFor(hasTestTag("remaining"))
    }

    @Test
    fun lendRepayInPartsSettleThenBorrowFromTheSamePerson() {
        // First launch: the three welcome steps.
        waitFor(hasText("Choose your language"))
        compose.onNodeWithText("Next").performClick()
        waitFor(hasText("Your main currency"))
        compose.onNodeWithText("Next").performClick()
        waitFor(hasText("Your records stay with you"))
        compose.onNodeWithText("Get started").performClick()

        // Lend ৳1,000 to a new person, typed straight into the form.
        waitFor(hasTestTag("add-record-fab"))
        compose.onNodeWithContentDescription("Add record").performClick()
        waitFor(hasTestTag("person"))
        compose.onNodeWithTag("person").performTextInput("Test Person")
        compose.onNodeWithTag("amount").performTextInput("1000")
        compose.onNodeWithTag("save").performClick()

        waitFor(hasTestTag("remaining"))
        compose.onNodeWithTag("remaining").assertTextEquals("৳1,000")

        // Two partial repayments, then the rest.
        repay("400")
        waitFor(hasText("৳600") and hasTestTag("remaining"))
        waitFor(hasText("Partially paid"))
        repay("600")
        waitFor(hasText("৳0") and hasTestTag("remaining"))
        waitFor(hasText("Settled"))

        // Dashboard: nothing outstanding.
        pressBack()
        waitFor(hasText("Everything is even: nothing to receive or pay"))

        // Borrow ৳300 from the same person: the typed name is matched, not duplicated.
        compose.onNodeWithContentDescription("Add record").performClick()
        waitFor(hasTestTag("person"))
        compose.onNodeWithText("I borrowed").performClick()
        compose.onNodeWithTag("person").performTextInput("Test Person")
        compose.onNodeWithTag("amount").performTextInput("300")
        compose.onNodeWithTag("save").performClick()
        waitFor(hasText("৳300") and hasTestTag("remaining"))

        pressBack()
        waitFor(hasText("Borrowed from Test Person"))

        // One profile with both records.
        // The bottom-bar tab, not Home's "People" link.
        compose.onNode(hasText("People") and isSelectable()).performClick()
        waitFor(hasText("To pay ৳300"))
        compose.onNodeWithText("Test Person").performClick()
        waitFor(hasText("I borrowed"))
        waitFor(hasText("I lent"))
    }
}
