package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

object TransactionType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
}

object AttendanceStatus {
    const val PRESENT = "PRESENT"
    const val LATE = "LATE"
    const val ABSENT = "ABSENT"
}

object InvoiceStatus {
    const val PENDING = "PENDING"
    const val PAID = "PAID"
}

object ThemePreference {
    const val SYSTEM = "SYSTEM"
    const val LIGHT = "LIGHT"
    const val DARK = "DARK"
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String,
)

object AcademyDefaults {
    const val ACADEMY_NAME = "Mathematics Zone Academy"
    const val DEFAULT_CURRENCY = "USD"
    const val DEFAULT_REMINDER_TEMPLATE =
        "Hello {guardian}, this is a friendly reminder from {academy} that {student}'s tuition fee of {amount} for {month} is due on {due_date}. Thank you!"

    val supportedCurrencies = listOf(
        CurrencyOption("USD", "$", "US Dollar (USD)"),
        CurrencyOption("INR", "₹", "Indian Rupee (INR)"),
        CurrencyOption("PKR", "Rs ", "Pakistani Rupee (PKR)"),
        CurrencyOption("GBP", "£", "British Pound (GBP)"),
        CurrencyOption("EUR", "€", "Euro (EUR)"),
        CurrencyOption("CAD", "CA$", "Canadian Dollar (CAD)"),
        CurrencyOption("AUD", "A$", "Australian Dollar (AUD)"),
        CurrencyOption("AED", "AED ", "UAE Dirham (AED)"),
    )

    val expenseCategories = listOf(
        "Books & Supplies",
        "Rent & Utilities",
        "Instructor Pay",
        "Software & Tech",
        "Printing & Stationery",
        "Marketing",
        "Classroom Equipment",
        "Refreshments",
        "Other Expense",
    )

    val incomeCategories = listOf(
        "Tuition Fees",
        "Registration Fees",
        "Workshop & Bootcamp",
        "Study Materials",
        "Private Tutoring",
        "Exam Prep Package",
        "Other Income",
    )

    val paymentMethods = listOf(
        "Bank Transfer",
        "Cash",
        "Card",
        "Mobile Wallet",
        "Check",
        "Online Portal",
    )

    val defaultMathTopics = listOf(
        "Algebra",
        "Geometry",
        "Trigonometry",
        "Calculus",
        "Statistics",
        "Number Theory",
    )

    val defaultBatches = listOf(
        "Grade 9 Foundations",
        "Grade 10 Algebra",
        "Grade 11 Pre-Calculus",
        "Grade 12 Calculus",
        "SAT Math Prep",
        "Olympiad Coaching",
    )
}

data class ReceiptLineItem(
    val description: String,
    val quantity: Int = 1,
    val amount: Double,
)

fun serializeLineItems(items: List<ReceiptLineItem>): String {
    val array = JSONArray()
    items.forEach { item ->
        array.put(
            JSONObject().apply {
                put("description", item.description)
                put("quantity", item.quantity)
                put("amount", item.amount)
            }
        )
    }
    return array.toString()
}

fun deserializeLineItems(raw: String): List<ReceiptLineItem> {
    if (raw.isBlank()) return emptyList()
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { idx ->
            val obj = array.optJSONObject(idx) ?: return@mapNotNull null
            val desc = obj.optString("description").trim()
            if (desc.isEmpty()) return@mapNotNull null
            ReceiptLineItem(
                description = desc,
                quantity = obj.optInt("quantity", 1).coerceAtLeast(1),
                amount = obj.optDouble("amount", 0.0).coerceAtLeast(0.0),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun serializeTopicMastery(map: Map<String, Int>): String {
    val obj = JSONObject()
    map.forEach { (topic, value) ->
        obj.put(topic, value.coerceIn(0, 100))
    }
    return obj.toString()
}

fun deserializeTopicMastery(raw: String): Map<String, Int> {
    if (raw.isBlank()) {
        return AcademyDefaults.defaultMathTopics.associateWith { 0 }
    }
    return try {
        val obj = JSONObject(raw)
        val result = linkedMapOf<String, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = obj.optInt(key, 0).coerceIn(0, 100)
        }
        if (result.isEmpty()) AcademyDefaults.defaultMathTopics.associateWith { 0 } else result
    } catch (_: Exception) {
        AcademyDefaults.defaultMathTopics.associateWith { 0 }
    }
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // INCOME or EXPENSE
    val title: String,
    val merchant: String = "",
    val amount: Double,
    val taxAmount: Double = 0.0,
    val category: String,
    val paymentMethod: String = "Cash",
    val dateMillis: Long,
    val notes: String = "",
    val lineItemsJson: String = "[]",
    val localReceiptPath: String? = null,
    val scannedWithAi: Boolean = false,
    val linkedInvoiceId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    fun lineItems(): List<ReceiptLineItem> = deserializeLineItems(lineItemsJson)
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val batchName: String,
    val gradeLevel: String,
    val monthlyFee: Double,
    val billingDay: Int = 5, // 1..28
    val guardianName: String = "",
    val guardianPhone: String = "",
    val guardianEmail: String = "",
    val topicMasteryJson: String = serializeTopicMastery(
        AcademyDefaults.defaultMathTopics.associateWith { 0 }
    ),
    val notes: String = "",
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    fun topicMastery(): Map<String, Int> = deserializeTopicMastery(topicMasteryJson)
}

@Entity(
    tableName = "assessments",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("studentId")],
)
data class AssessmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val title: String,
    val topic: String,
    val score: Double,
    val maxScore: Double,
    val dateMillis: Long,
    val remarks: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val percentage: Double
        get() = if (maxScore > 0.0) (score / maxScore * 100.0).coerceIn(0.0, 100.0) else 0.0
}

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("studentId")],
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val dateMillis: Long,
    val status: String, // PRESENT, LATE, ABSENT
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "tuition_invoices",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("studentId"), Index(value = ["studentId", "billingMonth"])],
)
data class TuitionInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val studentName: String,
    val guardianName: String = "",
    val guardianPhone: String = "",
    val guardianEmail: String = "",
    val billingMonth: String, // YYYY-MM
    val amount: Double,
    val dueDateMillis: Long,
    val status: String = InvoiceStatus.PENDING, // PENDING or PAID
    val paidAtMillis: Long? = null,
    val lastRemindedAtMillis: Long? = null,
    val reminderCount: Int = 0,
    val linkedTransactionId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "academy_settings")
data class AcademySettingsEntity(
    @PrimaryKey val id: Int = 1,
    val academyName: String = AcademyDefaults.ACADEMY_NAME,
    val currencyCode: String = AcademyDefaults.DEFAULT_CURRENCY,
    val remindersEnabled: Boolean = true,
    val reminderLeadDays: Int = 3,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val reminderTemplate: String = AcademyDefaults.DEFAULT_REMINDER_TEMPLATE,
    val themePreference: String = ThemePreference.SYSTEM,
)
