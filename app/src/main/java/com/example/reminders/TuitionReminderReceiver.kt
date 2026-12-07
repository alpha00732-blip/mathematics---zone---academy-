package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AcademyDatabase
import com.example.data.AcademyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Checks pending Room tuition invoices on scheduled daily reminders and restores
 * the inexact repeating schedule after device reboot.
 */
class TuitionReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = AcademyRepository(AcademyDatabase.getInstance(appContext).academyDao())
                val settings = repo.getSettingsOnce()
                val manager = TuitionReminderManager(appContext)
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED -> {
                        manager.syncDailySchedule(settings)
                    }
                    TuitionReminderManager.ACTION_CHECK_REMINDERS -> {
                        if (settings.remindersEnabled) {
                            val pending = repo.getPendingInvoicesOnce()
                            manager.notifyIfDue(pending, settings, notifyEvenIfClear = false)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
