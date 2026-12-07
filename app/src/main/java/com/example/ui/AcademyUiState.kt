package com.example.ui

import com.example.data.AcademySettingsEntity
import com.example.data.AssessmentEntity
import com.example.data.AttendanceEntity
import com.example.data.ReceiptScanResult
import com.example.data.StudentEntity
import com.example.data.TransactionEntity
import com.example.data.TuitionInvoiceEntity
import com.example.util.DateUtils

enum class AppTab(val route: String) {
    DASHBOARD("dashboard"),
    FINANCES("finances"),
    STUDENTS("students"),
    TUITION("tuition"),
}

enum class DashboardPeriod(val label: String) {
    THIS_MONTH("This Month"),
    THREE_MONTHS("3 Months"),
    YEAR("12 Months"),
    ALL("All Time"),
}

enum class FinanceTypeFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSE("Expenses"),
}

enum class TuitionFilter(val label: String) {
    ALL("All"),
    OVERDUE("Overdue"),
    DUE_SOON("Due Soon"),
    PENDING("Pending"),
    PAID("Paid"),
}

data class MonthlyCashFlowPoint(
    val label: String,
    val income: Double,
    val expense: Double,
)

data class CategorySlice(
    val category: String,
    val amount: Double,
    val percentage: Float,
)

data class StudentSummary(
    val student: StudentEntity,
    val averageScorePercent: Double?,
    val attendancePercent: Double?,
    val assessmentCount: Int,
    val attendanceCount: Int,
    val averageMasteryPercent: Int,
    val pendingTuitionAmount: Double,
    val overdueCount: Int,
)

sealed interface ReceiptScanUiState {
    data object Idle : ReceiptScanUiState
    data class Scanning(val localImagePath: String) : ReceiptScanUiState
    data class Review(val localImagePath: String, val result: ReceiptScanResult) : ReceiptScanUiState
    data class Error(val message: String, val localImagePath: String? = null) : ReceiptScanUiState
}

data class AcademyUiState(
    val settings: AcademySettingsEntity = AcademySettingsEntity(),
    val isLiveAiEnabled: Boolean = false,
    val transactions: List<TransactionEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val assessments: List<AssessmentEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val invoices: List<TuitionInvoiceEntity> = emptyList(),

    // Dashboard
    val dashboardPeriod: DashboardPeriod = DashboardPeriod.THIS_MONTH,
    val periodIncome: Double = 0.0,
    val periodExpense: Double = 0.0,
    val periodNet: Double = 0.0,
    val allTimeBalance: Double = 0.0,
    val pendingTuitionTotal: Double = 0.0,
    val overdueInvoices: List<TuitionInvoiceEntity> = emptyList(),
    val dueSoonInvoices: List<TuitionInvoiceEntity> = emptyList(),
    val monthlyCashFlow: List<MonthlyCashFlowPoint> = emptyList(),
    val expenseSlices: List<CategorySlice> = emptyList(),
    val overallAvgScore: Double? = null,
    val overallAttendanceRate: Double? = null,

    // Finances filters
    val financeSearch: String = "",
    val financeTypeFilter: FinanceTypeFilter = FinanceTypeFilter.ALL,
    val financeCategoryFilter: String? = null,
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val scanState: ReceiptScanUiState = ReceiptScanUiState.Idle,

    // Students filters
    val studentSearch: String = "",
    val studentBatchFilter: String? = null,
    val showArchivedStudents: Boolean = false,
    val availableBatches: List<String> = emptyList(),
    val studentSummaries: List<StudentSummary> = emptyList(),
    val filteredStudentSummaries: List<StudentSummary> = emptyList(),
    val selectedStudentId: Long? = null,

    // Tuition filters
    val selectedBillingMonth: String = DateUtils.currentBillingMonth(),
    val tuitionFilter: TuitionFilter = TuitionFilter.ALL,
    val monthInvoices: List<TuitionInvoiceEntity> = emptyList(),
    val filteredMonthInvoices: List<TuitionInvoiceEntity> = emptyList(),
    val monthCollectedAmount: Double = 0.0,
    val monthBilledAmount: Double = 0.0,
)
