package com.example.util

import com.example.data.AcademyDefaults
import com.example.data.AcademySettingsEntity
import com.example.data.InvoiceStatus
import com.example.data.TuitionInvoiceEntity
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class ComputedInvoiceState {
    PAID,
    OVERDUE,
    DUE_SOON,
    PENDING,
}

object CurrencyFormatter {
    fun symbolFor(currencyCode: String): String {
        return AcademyDefaults.supportedCurrencies
            .firstOrNull { it.code.equals(currencyCode, ignoreCase = true) }
            ?.symbol ?: "$"
    }

    fun format(amount: Double, currencyCode: String, showSign: Boolean = false): String {
        val symbol = symbolFor(currencyCode)
        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("#,##0.00", symbols)
        val formatted = df.format(abs(amount))
        return when {
            amount < 0 -> "-$symbol$formatted"
            showSign && amount > 0 -> "+$symbol$formatted"
            else -> "$symbol$formatted"
        }
    }

    fun formatCompact(amount: Double, currencyCode: String): String {
        val symbol = symbolFor(currencyCode)
        val absVal = abs(amount)
        val prefix = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000 -> String.format(Locale.US, "%s%s%.1fM", prefix, symbol, absVal / 1_000_000.0)
            absVal >= 1_000 -> String.format(Locale.US, "%s%s%.1fk", prefix, symbol, absVal / 1_000.0)
            absVal == absVal.toLong().toDouble() -> String.format(Locale.US, "%s%s%.0f", prefix, symbol, absVal)
            else -> String.format(Locale.US, "%s%s%.0f", prefix, symbol, absVal)
        }
    }
}

object DateUtils {
    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun currentBillingMonth(): String {
        val cal = Calendar.getInstance()
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun shiftBillingMonth(billingMonth: String, deltaMonths: Int): String {
        val (year, month) = parseBillingMonth(billingMonth)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun parseBillingMonth(billingMonth: String): Pair<Int, Int> {
        val parts = billingMonth.split("-")
        val now = Calendar.getInstance()
        val year = parts.getOrNull(0)?.toIntOrNull() ?: now.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: (now.get(Calendar.MONTH) + 1)).coerceIn(1, 12)
        return year to month
    }

    fun dueDateMillisForMonth(billingMonth: String, billingDay: Int): Long {
        val (year, month) = parseBillingMonth(billingMonth)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, billingDay.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatBillingMonth(billingMonth: String): String {
        val (year, month) = parseBillingMonth(billingMonth)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatShortMonth(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
    }

    fun formatDate(millis: Long): String {
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
    }

    fun formatTime(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }

    fun startOfCurrentMonthMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun monthsAgoStartMillis(monthsBack: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.MONTH, -monthsBack)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun daysDeltaFromToday(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val todayStart = startOfDay(nowMillis)
        val targetStart = startOfDay(targetMillis)
        return TimeUnit.MILLISECONDS.toDays(targetStart - todayStart)
    }

    fun monthYearKey(millis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }
}

object InvoiceHelper {
    fun computeState(
        invoice: TuitionInvoiceEntity,
        leadDays: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): ComputedInvoiceState {
        if (invoice.status == InvoiceStatus.PAID) return ComputedInvoiceState.PAID
        val daysUntilDue = DateUtils.daysDeltaFromToday(invoice.dueDateMillis, nowMillis)
        return when {
            daysUntilDue < 0 -> ComputedInvoiceState.OVERDUE
            daysUntilDue <= leadDays.coerceAtLeast(1) -> ComputedInvoiceState.DUE_SOON
            else -> ComputedInvoiceState.PENDING
        }
    }

    fun dueBadgeText(invoice: TuitionInvoiceEntity, leadDays: Int): String {
        if (invoice.status == InvoiceStatus.PAID) {
            return invoice.paidAtMillis?.let { "Paid ${DateUtils.formatShortDate(it)}" } ?: "Paid"
        }
        val days = DateUtils.daysDeltaFromToday(invoice.dueDateMillis)
        return when {
            days < -1 -> "${abs(days)}d overdue"
            days == -1L -> "1d overdue"
            days == 0L -> "Due today"
            days == 1L -> "Due tomorrow"
            days <= leadDays -> "Due in ${days}d"
            else -> "Due ${DateUtils.formatShortDate(invoice.dueDateMillis)}"
        }
    }

    fun buildReminderMessage(
        invoice: TuitionInvoiceEntity,
        settings: AcademySettingsEntity,
    ): String {
        val template = settings.reminderTemplate.ifBlank { AcademyDefaults.DEFAULT_REMINDER_TEMPLATE }
        val guardianLabel = invoice.guardianName.ifBlank { "Parent/Guardian" }
        val amountStr = CurrencyFormatter.format(invoice.amount, settings.currencyCode)
        val dueDateStr = DateUtils.formatDate(invoice.dueDateMillis)
        val monthStr = DateUtils.formatBillingMonth(invoice.billingMonth)
        return template
            .replace("{guardian}", guardianLabel)
            .replace("{student}", invoice.studentName)
            .replace("{amount}", amountStr)
            .replace("{due_date}", dueDateStr)
            .replace("{month}", monthStr)
            .replace("{academy}", settings.academyName.ifBlank { AcademyDefaults.ACADEMY_NAME })
    }
}
