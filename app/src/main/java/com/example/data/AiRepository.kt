package com.example.data

import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs

/**
 * Structured output returned by an automated receipt scan.
 */
data class ReceiptScanResult(
    val title: String,
    val merchant: String,
    val transactionType: String,
    val amount: Double,
    val taxAmount: Double,
    val category: String,
    val paymentMethod: String,
    val dateMillis: Long,
    val lineItems: List<ReceiptLineItem>,
    val notes: String,
    val isPlaceholder: Boolean,
    val statusNotice: String? = null,
)

/**
 * Single AI boundary interface so live Firebase AI Logic (Gemini) can be swapped in
 * seamlessly once Firebase is enabled in the project.
 */
interface AiRepository {
    val isLiveAiEnabled: Boolean
    suspend fun scanReceipt(imagePath: String, currencyCode: String): ReceiptScanResult
}

/**
 * Placeholder implementation used when Firebase setup is declined.
 * Returns clearly labeled, editable sample extractions so the full scan-review-save
 * flow remains testable without calling external REST endpoints or embedding API keys.
 */
class PlaceholderAiRepository : AiRepository {
    override val isLiveAiEnabled: Boolean = false

    private val sampleTemplates = listOf(
        ReceiptScanResult(
            title = "Sample: Whiteboard Markers & Graph Pads",
            merchant = "Apex Academic Supply Co.",
            transactionType = TransactionType.EXPENSE,
            amount = 64.80,
            taxAmount = 4.80,
            category = "Books & Supplies",
            paymentMethod = "Card",
            dateMillis = System.currentTimeMillis(),
            lineItems = listOf(
                ReceiptLineItem("Dry-Erase Marker Pack (24)", 2, 24.00),
                ReceiptLineItem("Coordinate Grid Pads A4", 4, 28.00),
                ReceiptLineItem("Compass & Protractor Set", 1, 8.00),
            ),
            notes = "[Sample placeholder extraction — replace with actual receipt values or enable Firebase for live Gemini scanning.]",
            isPlaceholder = true,
            statusNotice = "Placeholder sample response — live Gemini receipt scanning requires Firebase AI Logic.",
        ),
        ReceiptScanResult(
            title = "Sample: Exam Workbook Printing",
            merchant = "Campus Print & Copy Studio",
            transactionType = TransactionType.EXPENSE,
            amount = 118.50,
            taxAmount = 8.50,
            category = "Printing & Stationery",
            paymentMethod = "Bank Transfer",
            dateMillis = System.currentTimeMillis(),
            lineItems = listOf(
                ReceiptLineItem("Calculus Mock Exam Booklets", 25, 75.00),
                ReceiptLineItem("Formula Reference Sheets (Laminated)", 35, 35.00),
            ),
            notes = "[Sample placeholder extraction — replace with actual receipt values or enable Firebase for live Gemini scanning.]",
            isPlaceholder = true,
            statusNotice = "Placeholder sample response — live Gemini receipt scanning requires Firebase AI Logic.",
        ),
        ReceiptScanResult(
            title = "Sample: Classroom Utility Bill",
            merchant = "Metro Power & Fiber",
            transactionType = TransactionType.EXPENSE,
            amount = 142.00,
            taxAmount = 10.20,
            category = "Rent & Utilities",
            paymentMethod = "Online Portal",
            dateMillis = System.currentTimeMillis(),
            lineItems = listOf(
                ReceiptLineItem("Electricity Usage — Academy Suite", 1, 84.80),
                ReceiptLineItem("High-Speed Classroom Broadband", 1, 47.00),
            ),
            notes = "[Sample placeholder extraction — replace with actual receipt values or enable Firebase for live Gemini scanning.]",
            isPlaceholder = true,
            statusNotice = "Placeholder sample response — live Gemini receipt scanning requires Firebase AI Logic.",
        ),
    )

    override suspend fun scanReceipt(imagePath: String, currencyCode: String): ReceiptScanResult {
        delay(850L)
        val file = File(imagePath)
        val seed = abs(file.name.hashCode() + file.length().toInt())
        val template = sampleTemplates[seed % sampleTemplates.size]
        return template.copy(dateMillis = System.currentTimeMillis())
    }
}
