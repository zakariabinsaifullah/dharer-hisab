package com.devzakaria.dharerhisab.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devzakaria.dharerhisab.MainActivity
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.DueReminder
import com.devzakaria.dharerhisab.domain.ledger.ReminderKind
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.money.Digits
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import com.devzakaria.dharerhisab.data.settings.UserSettings
import com.devzakaria.dharerhisab.ui.format.NumberPrefs
import com.devzakaria.dharerhisab.ui.format.DateText
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Builds and posts reminder notifications in the app's language. */
@Singleton
class ReminderNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    /** Whether notifications can be shown (permission on Android 13+, and not blocked in system settings). */
    fun canPost(): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Creates or renames the channels in the current language. Safe to call often. */
    fun createChannels(localized: Context = context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DUE, localized.getString(R.string.channel_due_name), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = localized.getString(R.string.channel_due_description) },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_OVERDUE, localized.getString(R.string.channel_overdue_name), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = localized.getString(R.string.channel_overdue_description) },
        )
    }

    fun show(due: DueReminder, prefs: UserSettings) {
        if (!canPost()) return
        val localized = localizedContext(prefs.languageTag)
        createChannels(localized)
        val locale = localized.resources.configuration.locales[0]
        val numberPrefs = NumberPrefs(prefs.digits, prefs.grouping)
        val bangla = numberPrefs.banglaDigits(locale)
        val style = numberPrefs.style(locale)
        fun digits(n: Int) = if (bangla) Digits.toBangla(n.toString()) else n.toString()

        val summary = due.summary
        val debt = summary.debt
        val amount = MoneyFormatter.format(summary.remaining, style)
        val dueText = debt.dueDate?.let { DateText.formatShort(it, LocalDate.now(), locale, bangla) }.orEmpty()
        val title = if (debt.direction == Direction.LENT) {
            localized.getString(R.string.notif_title_owes_you, summary.personName, amount)
        } else {
            localized.getString(R.string.notif_title_you_owe, summary.personName, amount)
        }
        val text = when (val kind = due.kind) {
            is ReminderKind.Overdue -> localized.resources.getQuantityString(R.plurals.notif_overdue, kind.daysLate, digits(kind.daysLate), dueText)
            ReminderKind.DueToday -> localized.getString(R.string.notif_due_today)
            is ReminderKind.DueSoon -> localized.resources.getQuantityString(R.plurals.notif_due_soon, kind.daysLeft, digits(kind.daysLeft), dueText)
            ReminderKind.FollowUp -> localized.getString(R.string.notif_follow_up)
        }
        val channel = if (due.kind is ReminderKind.Overdue) CHANNEL_OVERDUE else CHANNEL_DUE
        val id = notificationId(debt.id)

        // Lock screen shows no names or amounts.
        val publicVersion = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(localized.getString(R.string.app_name))
            .setContentText(localized.getString(R.string.notif_public_text))
            .build()

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setAutoCancel(true)
            .setContentIntent(openIntent(debt.id, MainActivity.ACTION_OPEN_RECORD, requestOffset = 0))
            .addAction(0, localized.getString(R.string.action_add_repayment), openIntent(debt.id, MainActivity.ACTION_ADD_REPAYMENT, requestOffset = 1))
            .addAction(0, localized.getString(R.string.notif_action_snooze), snoozeIntent(debt.id))
            .build()
        @Suppress("MissingPermission") // checked in canPost()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun cancel(debtId: String) = NotificationManagerCompat.from(context).cancel(notificationId(debtId))

    private fun openIntent(debtId: String, action: String, requestOffset: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            putExtra(MainActivity.EXTRA_DEBT_ID, debtId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            notificationId(debtId) * 4 + requestOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun snoozeIntent(debtId: String): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_SNOOZE
            putExtra(MainActivity.EXTRA_DEBT_ID, debtId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId(debtId) * 4 + 2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * Context in the app's language. On Android 13+ the system already applies the per-app language;
     * on older versions AppCompat's choice (or the stored copy) is applied here.
     */
    private fun localizedContext(storedTag: String): Context {
        val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore(',').ifEmpty { storedTag }
        if (tag.isEmpty()) return context
        val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        return context.createConfigurationContext(config)
    }

    companion object {
        const val CHANNEL_DUE = "reminders_due"
        const val CHANNEL_OVERDUE = "reminders_overdue"

        fun notificationId(debtId: String): Int = debtId.hashCode() and 0x0FFFFFFF
    }
}
