package com.devzakaria.dharerhisab.reminders

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.devzakaria.dharerhisab.data.repository.RepositoryTestBase
import com.devzakaria.dharerhisab.data.repository.RoomReminderRepository
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.devzakaria.dharerhisab.testing.FakeSettingsRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ReminderWorkerTest : RepositoryTestBase() {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings = FakeSettingsRepository()
    private val reminders by lazy { RoomReminderRepository(db) }
    private val notificationManager get() = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun worker() = TestListenableWorkerBuilder<ReminderWorker>(context)
        .setWorkerFactory(object : WorkerFactory() {
            override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker =
                ReminderWorker(appContext, workerParameters, reminders, settings, ReminderNotifier(appContext), ReminderScheduler(appContext), time)
        })
        .build()

    @Test
    fun `posts a private reminder once and queues tomorrow's check`() = runTest {
        val debt = addDebt(addPerson("Rahim"), amountMinor = 500_000, dueDate = today)
        reminders.setReminder(debt, ReminderSettings())

        assertThat(worker().doWork()).isEqualTo(ListenableWorker.Result.success())

        val posted = shadowOf(notificationManager).allNotifications
        assertThat(posted).hasSize(1)
        val notification = posted.single()
        assertThat(shadowOf(notification).contentTitle.toString()).isEqualTo("Rahim owes you ৳5,000")
        assertThat(shadowOf(notification).contentText.toString()).isEqualTo("Due today")
        // Lock screen version has no name or amount.
        assertThat(notification.publicVersion).isNotNull()
        assertThat(shadowOf(notification.publicVersion).contentText.toString()).isEqualTo("You have a payment reminder")
        assertThat(notification.actions.map { it.title.toString() }).containsExactly("Add repayment", "Remind tomorrow").inOrder()

        // Running again the same day posts nothing new.
        notificationManager.cancelAll()
        worker().doWork()
        assertThat(shadowOf(notificationManager).allNotifications).isEmpty()

        val queued = WorkManager.getInstance(context).getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()
        assertThat(queued.map { it.state }).contains(WorkInfo.State.ENQUEUED)
    }

    @Test
    fun `nothing is posted when reminders are switched off`() = runTest {
        val debt = addDebt(addPerson(), dueDate = today)
        reminders.setReminder(debt, ReminderSettings())
        settings.setRemindersEnabled(false)
        worker().doWork()
        assertThat(shadowOf(notificationManager).allNotifications).isEmpty()
    }

    @Test
    fun `nothing is posted without notification permission, and the reminder waits`() = runTest {
        shadowOf(context as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val debt = addDebt(addPerson(), dueDate = today)
        reminders.setReminder(debt, ReminderSettings())
        worker().doWork()
        assertThat(shadowOf(notificationManager).allNotifications).isEmpty()
        // Not marked as shown, so it appears once notifications are allowed.
        assertThat(reminders.dueReminders(today)).hasSize(1)
    }
}
