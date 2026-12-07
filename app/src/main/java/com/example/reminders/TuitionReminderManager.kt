package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AcademySettingsEntity
import com.example.data.TuitionInvoiceEntity
import com.example.util.ComputedInvoiceState
import com.example.util.CurrencyFormatter
import com.example.util.InvoiceHelper
import java.util.Calendar

class TuitionReminderManager(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "tuition_reminders_channel"
        const val NOTIFICATION_ID = 4102
        const val ACTION_CHECK_REMINDERS =
            "com.aistudio.mathzoneacademy.ACTION_CHECK_TUITION_REMINDERS"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_TUITION = "tuition"
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.notif_channel_tuition_name)
            val desc = context.getString(R.string.notif_channel_tuition_desc)
            val channel = NotificationChannel(
                CHANNEL_ID,
                name,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = desc
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun syncDailySchedule(settings: AcademySettingsEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TuitionReminderReceiver::class.java).apply {
            action = ACTION_CHECK_REMINDERS
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (!settings.remindersEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.reminderHour.coerceIn(0, 23))
            set(Calendar.MINUTE, settings.reminderMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Inexact repeating avoids restricted SCHEDULE_EXACT_ALARM permissions on Android 14+.
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerCal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent,
        )
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /**
     * Checks pending invoices and posts a grouped local notification if any are overdue or due soon.
     * Returns a human-readable status message for in-app snackbar feedback.
     */
    fun notifyIfDue(
        pendingInvoices: List<TuitionInvoiceEntity>,
        settings: AcademySettingsEntity,
        notifyEvenIfClear: Boolean = false,
    ): String {
        ensureChannel()
        val overdue = pendingInvoices.filter {
            InvoiceHelper.computeState(it, settings.reminderLeadDays) == ComputedInvoiceState.OVERDUE
        }
        val dueSoon = pendingInvoices.filter {
            InvoiceHelper.computeState(it, settings.reminderLeadDays) == ComputedInvoiceState.DUE_SOON
        }

        if (overdue.isEmpty() && dueSoon.isEmpty()) {
            return if (notifyEvenIfClear) {
                "All caught up — no overdue or due-soon tuition invoices."
            } else {
                ""
            }
        }

        val totalAtRisk = (overdue + dueSoon).sumOf { it.amount }
        val amountText = CurrencyFormatter.format(totalAtRisk, settings.currencyCode)
        val summary = buildString {
            if (overdue.isNotEmpty()) append("${overdue.size} overdue")
            if (overdue.isNotEmpty() && dueSoon.isNotEmpty()) append(" • ")
            if (dueSoon.isNotEmpty()) append("${dueSoon.size} due soon")
            append(" ($amountText total)")
        }

        val detailLines = (overdue + dueSoon).take(5).joinToString("\n") { inv ->
            val tag = InvoiceHelper.dueBadgeText(inv, settings.reminderLeadDays)
            val amt = CurrencyFormatter.format(inv.amount, settings.currencyCode)
            "• ${inv.studentName}: $amt ($tag)"
        }

        if (!canPostNotifications()) {
            return "Found $summary. Enable notifications to receive device alerts."
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_TUITION)
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID + 1,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = "${settings.academyName} — Tuition Alert"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$summary\n$detailLines"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(tapPendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
        return "Alert posted: $summary"
    }

    fun shareMessage(message: String, subject: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(intent, "Send tuition reminder").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(chooser); true }.getOrDefault(false)
    }

    fun openSms(phone: String, message: String): Boolean {
        val sanitized = phone.trim()
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(sanitized)}")
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openEmail(email: String, subject: String, body: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(email.trim())}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
