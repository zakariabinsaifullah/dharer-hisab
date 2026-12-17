package com.devzakaria.dharerhisab.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.devzakaria.dharerhisab.MainActivity
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.repository.ReminderRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Handles "Snooze 1 day" from a reminder notification. Not exported: only our notifications can call it. */
@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {

    @Inject lateinit var reminders: ReminderRepository

    @Inject lateinit var notifier: ReminderNotifier

    @Inject lateinit var time: TimeProvider

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SNOOZE) return
        val debtId = intent.getStringExtra(MainActivity.EXTRA_DEBT_ID) ?: return
        notifier.cancel(debtId)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                reminders.snooze(debtId, time.today())
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SNOOZE = "com.devzakaria.dharerhisab.action.SNOOZE_REMINDER"
    }
}
