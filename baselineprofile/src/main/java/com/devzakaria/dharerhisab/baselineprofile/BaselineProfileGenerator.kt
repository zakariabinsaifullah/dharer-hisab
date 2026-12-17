package com.devzakaria.dharerhisab.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code paths of a cold start and the main screens, so Play can pre-compile them.
 * Regenerate after big UI changes: ./gradlew :app:generateReleaseBaselineProfile
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: "com.devzakaria.dharerhisab",
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
        device.waitForIdle()

        // First run shows the welcome screens; step through them (labels in either language).
        repeat(3) {
            val next = device.findObject(By.text("Next")) ?: device.findObject(By.text("পরবর্তী"))
                ?: device.findObject(By.text("Get started")) ?: device.findObject(By.text("শুরু করুন"))
            next?.click()
            device.waitForIdle()
        }

        // Visit each tab, then open the add form and come back.
        for (tab in listOf("People", "History", "Settings", "Home")) {
            device.findObject(By.text(tab))?.let { it.click(); device.waitForIdle() }
        }
        device.findObject(By.desc("Add record"))?.let {
            it.click()
            device.wait(Until.hasObject(By.text("Save")), 3_000)
            device.pressBack()
            device.waitForIdle()
        }
    }
}
