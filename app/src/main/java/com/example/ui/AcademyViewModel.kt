package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyRepository
import com.example.data.AcademySettingsEntity
import com.example.data.AiRepository
import com.example.data.AssessmentEntity
import com.example.data.AttendanceEntity
import com.example.data.AttendanceStatus
import com.example.data.InvoiceStatus
import com.example.data.ReceiptLineItem
import com.example.data.StudentEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.TuitionInvoiceEntity
import com.example.data.serializeLineItems
import com.example.reminders.TuitionReminderManager
import com.example.util.ComputedInvoiceState
import com.example.util.DateUtils
import com.example.util.InvoiceHelper
import com.example.util.ReceiptImageHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

private data class FilterBundle(
    val dashboardPeriod: DashboardPeriod = DashboardPeriod.THIS_MONTH,
    val financeSearch: String = "",
    val financeTypeFilter: FinanceTypeFilter = FinanceTypeFilter.ALL,
    val financeCategoryFilter: String? = null,
    val studentSearch: String = "",
    val studentBatchFilter: String? = null,
    val showArchivedStudents: Boolean = false,
    val selectedStudentId: Long? = null,
    val selectedBillingMonth: String = DateUtils.currentBillingMonth(),
    val tuitionFilter: TuitionFilter = TuitionFilter.ALL,
)

private data class DataBundle(
    val transactions: List<TransactionEntity>,
    val students: List<StudentEntity>,
    val assessments: List<AssessmentEntity>,
    val attendance: List<AttendanceEntity>,
    val invoices: List<TuitionInvoiceEntity>,
    val settings: AcademySettingsEntity,
)

class AcademyViewModel(
    private val repository: AcademyRepository,
    private val aiRepository: AiRepository,
    private val reminderManager: TuitionReminderManager,
) : ViewModel() {

    private val filters = MutableStateFlow(FilterBundle())
    private val scanState = MutableStateFlow<ReceiptScanUiState>(ReceiptScanUiState.Idle)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val dataBundle = combine(
        repository.transactions,
        repository.students,
        repository.assessments,
        repository.attendance,
        repository.invoices,
    ) { txs, students, assessments, attendance, invoices ->
        DataBundle(txs, students, assessments, attendance, invoices, AcademySettingsEntity())
    }.combine(repository.settings) { bundle, settings ->
        bundle.copy(settings = settings)
    }

    val uiState: StateFlow<AcademyUiState> = combine(
        dataBundle,
        filters,
        scanState,
    ) { data, f, scan ->
        buildUiState(data, f, scan)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AcademyUiState(isLiveAiEnabled = aiRepository.isLiveAiEnabled),
    )

    init {
        viewModelScope.launch {
            val settings = repository.getSettingsOnce()
            reminderManager.ensureChannel()
            reminderManager.syncDailySchedule(settings)
        }
    }

    // --- Filter Mutations ---
    fun setDashboardPeriod(period: DashboardPeriod) {
        filters.value = filters.value.copy(dashboardPeriod = period)
    }

    fun setFinanceSearch(query: String) {
        filters.value = filters.value.copy(financeSearch = query)
    }

    fun setFinanceTypeFilter(filter: FinanceTypeFilter) {
        filters.value = filters.value.copy(financeTypeFilter = filter, financeCategoryFilter = null)
    }

    fun setFinanceCategoryFilter(category: String?) {
        filters.value = filters.value.copy(financeCategoryFilter = category)
    }

    fun setStudentSearch(query: String) {
        filters.value = filters.value.copy(studentSearch = query)
    }

    fun setStudentBatchFilter(batch: String?) {
        filters.value = filters.value.copy(studentBatchFilter = batch)
    }

    fun setShowArchivedStudents(show: Boolean) {
        filters.value = filters.value.copy(showArchivedStudents = show)
    }

    fun selectStudent(studentId: Long?) {
        filters.value = filters.value.copy(selectedStudentId = studentId)
    }

    fun shiftBillingMonth(delta: Int) {
        val next = DateUtils.shiftBillingMonth(filters.value.selectedBillingMonth, delta)
        filters.value = filters.value.copy(selectedBillingMonth = next)
    }

    fun setTuitionFilter(filter: TuitionFilter) {
        filters.value = filters.value.copy(tuitionFilter = filter)
    }

    // --- Transactions & Receipt Scanner ---
    fun saveTransaction(
        id: Long = 0L,
        type: String,
        title: String,
        merchant: String,
        amount: Double,
        taxAmount: Double,
        category: String,
        paymentMethod: String,
        dateMillis: Long,
        notes: String,
        lineItems: List<ReceiptLineItem> = emptyList(),
        localReceiptPath: String? = null,
        scannedWithAi: Boolean = false,
        linkedInvoiceId: Long? = null,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || amount <= 0.0) {
            emitMessage("Please enter a title and an amount greater than 0.")
            return
        }
        viewModelScope.launch {
            repository.saveTransaction(
                TransactionEntity(
                    id = id,
                    type = type,
                    title = cleanTitle,
                    merchant = merchant.trim(),
                    amount = amount,
                    taxAmount = taxAmount.coerceAtLeast(0.0),
                    category = category.trim().ifEmpty {
                        if (type == TransactionType.INCOME) "Other Income" else "Other Expense"
                    },
                    paymentMethod = paymentMethod.trim().ifEmpty { "Cash" },
                    dateMillis = dateMillis,
                    notes = notes.trim(),
                    lineItemsJson = serializeLineItems(lineItems),
                    localReceiptPath = localReceiptPath,
                    scannedWithAi = scannedWithAi,
                    linkedInvoiceId = linkedInvoiceId,
                )
            )
            emitMessage(if (id == 0L) "Transaction saved." else "Transaction updated.")
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            ReceiptImageHelper.deleteLocalReceipt(tx.localReceiptPath)
            repository.deleteTransaction(tx.id)
            emitMessage("Transaction deleted.")
        }
    }

    fun scanReceiptFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ReceiptImageHelper.persistDownscaledReceipt(context, uri)
                .getOrElse { err ->
                    scanState.value = ReceiptScanUiState.Error(
                        err.localizedMessage ?: "Unable to read the selected receipt image."
                    )
                    return@launch
                }
            scanState.value = ReceiptScanUiState.Scanning(savedPath)
            try {
                val currency = uiState.value.settings.currencyCode
                val result = aiRepository.scanReceipt(savedPath, currency)
                scanState.value = ReceiptScanUiState.Review(savedPath, result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                scanState.value = ReceiptScanUiState.Error(
                    message = e.localizedMessage ?: "Receipt scan failed.",
                    localImagePath = savedPath,
                )
            }
        }
    }

    fun retryScan() {
        val current = scanState.value
        val path = when (current) {
            is ReceiptScanUiState.Error -> current.localImagePath
            is ReceiptScanUiState.Review -> current.localImagePath
            else -> null
        } ?: return
        viewModelScope.launch {
            scanState.value = ReceiptScanUiState.Scanning(path)
            try {
                val result = aiRepository.scanReceipt(path, uiState.value.settings.currencyCode)
                scanState.value = ReceiptScanUiState.Review(path, result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                scanState.value = ReceiptScanUiState.Error(
                    message = e.localizedMessage ?: "Receipt scan failed.",
                    localImagePath = path,
                )
            }
        }
    }

    fun clearScanState(deleteUnusedImage: Boolean = false) {
        if (deleteUnusedImage) {
            val path = when (val s = scanState.value) {
                is ReceiptScanUiState.Review -> s.localImagePath
                is ReceiptScanUiState.Error -> s.localImagePath
                is ReceiptScanUiState.Scanning -> s.localImagePath
                ReceiptScanUiState.Idle -> null
            }
            ReceiptImageHelper.deleteLocalReceipt(path)
        }
        scanState.value = ReceiptScanUiState.Idle
    }

    // --- Students, Mastery, Scores & Attendance ---
    fun saveStudent(entity: StudentEntity) {
        if (entity.fullName.trim().isEmpty()) {
            emitMessage("Please enter the student's full name.")
            return
        }
        viewModelScope.launch {
            val cleaned = entity.copy(
                fullName = entity.fullName.trim(),
                batchName = entity.batchName.trim().ifEmpty { "General Math" },
                gradeLevel = entity.gradeLevel.trim().ifEmpty { "Standard" },
                monthlyFee = entity.monthlyFee.coerceAtLeast(0.0),
                billingDay = entity.billingDay.coerceIn(1, 28),
                guardianName = entity.guardianName.trim(),
                guardianPhone = entity.guardianPhone.trim(),
                guardianEmail = entity.guardianEmail.trim(),
                notes = entity.notes.trim(),
            )
            val savedId = repository.saveStudent(cleaned)
            emitMessage(if (entity.id == 0L) "${cleaned.fullName} enrolled." else "Student profile updated.")
            if (filters.value.selectedStudentId == entity.id && entity.id != 0L) {
                filters.value = filters.value.copy(selectedStudentId = savedId)
            }
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            if (filters.value.selectedStudentId == student.id) {
                filters.value = filters.value.copy(selectedStudentId = null)
            }
            repository.deleteStudent(student.id)
            emitMessage("${student.fullName} removed.")
        }
    }

    fun toggleStudentActive(student: StudentEntity) {
        viewModelScope.launch {
            repository.saveStudent(student.copy(active = !student.active))
            emitMessage(if (student.active) "${student.fullName} archived." else "${student.fullName} restored.")
        }
    }

    fun updateTopicMastery(studentId: Long, mastery: Map<String, Int>) {
        viewModelScope.launch {
            repository.updateTopicMastery(studentId, mastery)
            emitMessage("Topic mastery updated.")
        }
    }

    fun addAssessment(
        studentId: Long,
        title: String,
        topic: String,
        score: Double,
        maxScore: Double,
        dateMillis: Long,
        remarks: String,
    ) {
        if (title.trim().isEmpty() || maxScore <= 0.0 || score < 0.0) {
            emitMessage("Enter a valid assessment title and score.")
            return
        }
        viewModelScope.launch {
            repository.addAssessment(
                AssessmentEntity(
                    studentId = studentId,
                    title = title.trim(),
                    topic = topic.trim().ifEmpty { "General" },
                    score = score.coerceAtMost(maxScore),
                    maxScore = maxScore,
                    dateMillis = dateMillis,
                    remarks = remarks.trim(),
                )
            )
            emitMessage("Score logged.")
        }
    }

    fun deleteAssessment(id: Long) {
        viewModelScope.launch {
            repository.deleteAssessment(id)
            emitMessage("Score removed.")
        }
    }

    fun logAttendance(studentId: Long, status: String, dateMillis: Long, note: String = "") {
        viewModelScope.launch {
            repository.addAttendance(
                AttendanceEntity(
                    studentId = studentId,
                    dateMillis = dateMillis,
                    status = status,
                    note = note.trim(),
                )
            )
            val label = status.lowercase().replaceFirstChar { it.uppercase() }
            emitMessage("Attendance marked: $label.")
        }
    }

    fun deleteAttendance(id: Long) {
        viewModelScope.launch {
            repository.deleteAttendance(id)
            emitMessage("Attendance entry deleted.")
        }
    }

    // --- Tuition & Automated Reminders ---
    fun generateMonthlyInvoicesForSelectedMonth() {
        val month = filters.value.selectedBillingMonth
        viewModelScope.launch {
            val created = repository.generateMonthlyInvoices(month)
            val label = DateUtils.formatBillingMonth(month)
            emitMessage(
                if (created > 0) "Generated $created invoice(s) for $label."
                else "All active students already have invoices for $label (or set a monthly fee)."
            )
        }
    }

    fun createManualInvoice(
        student: StudentEntity,
        billingMonth: String,
        amount: Double,
        dueDateMillis: Long,
    ) {
        if (amount <= 0.0) {
            emitMessage("Invoice amount must be greater than 0.")
            return
        }
        viewModelScope.launch {
            repository.saveInvoice(
                TuitionInvoiceEntity(
                    studentId = student.id,
                    studentName = student.fullName,
                    guardianName = student.guardianName,
                    guardianPhone = student.guardianPhone,
                    guardianEmail = student.guardianEmail,
                    billingMonth = billingMonth,
                    amount = amount,
                    dueDateMillis = dueDateMillis,
                    status = InvoiceStatus.PENDING,
                )
            )
            emitMessage("Tuition invoice created for ${student.fullName}.")
        }
    }

    fun markInvoicePaid(invoice: TuitionInvoiceEntity, paymentMethod: String, recordAsIncome: Boolean) {
        viewModelScope.launch {
            repository.markInvoicePaid(invoice, paymentMethod, recordAsIncome)
            emitMessage(
                if (recordAsIncome) "Marked paid & recorded as Tuition Income."
                else "Invoice marked as paid."
            )
        }
    }

    fun reopenInvoice(invoice: TuitionInvoiceEntity) {
        viewModelScope.launch {
            repository.reopenInvoice(invoice)
            emitMessage("Invoice reopened as pending.")
        }
    }

    fun deleteInvoice(id: Long) {
        viewModelScope.launch {
            repository.deleteInvoice(id)
            emitMessage("Invoice deleted.")
        }
    }

    fun recordReminderDispatched(invoiceId: Long, channelLabel: String) {
        viewModelScope.launch {
            repository.recordReminderSent(invoiceId)
            emitMessage("Reminder logged ($channelLabel).")
        }
    }

    fun runReminderCheckNow() {
        viewModelScope.launch {
            val pending = repository.getPendingInvoicesOnce()
            val settings = repository.getSettingsOnce()
            val feedback = reminderManager.notifyIfDue(
                pendingInvoices = pending,
                settings = settings,
                notifyEvenIfClear = true,
            )
            if (feedback.isNotBlank()) emitMessage(feedback)
        }
    }

    fun saveSettings(updated: AcademySettingsEntity) {
        viewModelScope.launch {
            val cleaned = updated.copy(
                id = 1,
                academyName = updated.academyName.trim().ifEmpty { "Mathematics Zone Academy" },
                reminderLeadDays = updated.reminderLeadDays.coerceIn(1, 14),
                reminderHour = updated.reminderHour.coerceIn(0, 23),
                reminderMinute = updated.reminderMinute.coerceIn(0, 59),
            )
            repository.saveSettings(cleaned)
            reminderManager.syncDailySchedule(cleaned)
            emitMessage("Academy settings saved.")
        }
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    // --- State Computation ---
    private fun buildUiState(
        data: DataBundle,
        f: FilterBundle,
        scan: ReceiptScanUiState,
    ): AcademyUiState {
        val now = System.currentTimeMillis()
        val periodStart = when (f.dashboardPeriod) {
            DashboardPeriod.THIS_MONTH -> DateUtils.startOfCurrentMonthMillis()
            DashboardPeriod.THREE_MONTHS -> DateUtils.monthsAgoStartMillis(2)
            DashboardPeriod.YEAR -> DateUtils.monthsAgoStartMillis(11)
            DashboardPeriod.ALL -> 0L
        }

        val periodTxs = data.transactions.filter { it.dateMillis >= periodStart }
        val periodIncome = periodTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val periodExpense = periodTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val allIncome = data.transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val allExpense = data.transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        // 6-month cash flow trend
        val monthlyPoints = (5 downTo 0).map { back ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -back)
            }
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH)
            val key = year to month
            var inc = 0.0
            var exp = 0.0
            for (tx in data.transactions) {
                if (DateUtils.monthYearKey(tx.dateMillis) == key) {
                    if (tx.type == TransactionType.INCOME) inc += tx.amount else exp += tx.amount
                }
            }
            MonthlyCashFlowPoint(
                label = DateUtils.formatShortMonth(year, month),
                income = inc,
                expense = exp,
            )
        }

        // Expense breakdown slices
        val expenseByCategory = periodTxs
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
        val expenseSlices = if (periodExpense > 0.0) {
            expenseByCategory.take(6).map { (cat, amt) ->
                CategorySlice(cat, amt, ((amt / periodExpense) * 100.0).toFloat())
            }
        } else {
            emptyList()
        }

        // Invoice statuses across all months
        val leadDays = data.settings.reminderLeadDays
        val pendingInvoices = data.invoices.filter { it.status == InvoiceStatus.PENDING }
        val overdueInvoices = pendingInvoices.filter {
            InvoiceHelper.computeState(it, leadDays, now) == ComputedInvoiceState.OVERDUE
        }
        val dueSoonInvoices = pendingInvoices.filter {
            InvoiceHelper.computeState(it, leadDays, now) == ComputedInvoiceState.DUE_SOON
        }

        // Filtered finances
        val qFin = f.financeSearch.trim().lowercase()
        val filteredTxs = data.transactions.filter { tx ->
            val matchesType = when (f.financeTypeFilter) {
                FinanceTypeFilter.ALL -> true
                FinanceTypeFilter.INCOME -> tx.type == TransactionType.INCOME
                FinanceTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
            }
            val matchesCat = f.financeCategoryFilter == null || tx.category == f.financeCategoryFilter
            val matchesQuery = qFin.isEmpty() ||
                tx.title.lowercase().contains(qFin) ||
                tx.merchant.lowercase().contains(qFin) ||
                tx.category.lowercase().contains(qFin) ||
                tx.notes.lowercase().contains(qFin)
            matchesType && matchesCat && matchesQuery
        }

        // Student summaries
        val assessmentsByStudent = data.assessments.groupBy { it.studentId }
        val attendanceByStudent = data.attendance.groupBy { it.studentId }
        val invoicesByStudent = data.invoices.groupBy { it.studentId }

        val studentSummaries = data.students.map { s ->
            val sAssessments = assessmentsByStudent[s.id].orEmpty()
            val sAttendance = attendanceByStudent[s.id].orEmpty()
            val sInvoices = invoicesByStudent[s.id].orEmpty()
            val avgScore = if (sAssessments.isNotEmpty()) {
                sAssessments.map { it.percentage }.average()
            } else null
            val attRate = if (sAttendance.isNotEmpty()) {
                val attended = sAttendance.count {
                    it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE
                }
                attended * 100.0 / sAttendance.size
            } else null
            val masteryValues = s.topicMastery().values
            val avgMastery = if (masteryValues.isNotEmpty()) masteryValues.average().toInt() else 0
            val pendingForStudent = sInvoices.filter { it.status == InvoiceStatus.PENDING }
            val overdueCount = pendingForStudent.count {
                InvoiceHelper.computeState(it, leadDays, now) == ComputedInvoiceState.OVERDUE
            }
            StudentSummary(
                student = s,
                averageScorePercent = avgScore,
                attendancePercent = attRate,
                assessmentCount = sAssessments.size,
                attendanceCount = sAttendance.size,
                averageMasteryPercent = avgMastery,
                pendingTuitionAmount = pendingForStudent.sumOf { it.amount },
                overdueCount = overdueCount,
            )
        }

        val qStu = f.studentSearch.trim().lowercase()
        val filteredStudents = studentSummaries.filter { summary ->
            val s = summary.student
            val matchesActive = f.showArchivedStudents || s.active
            val matchesBatch = f.studentBatchFilter == null || s.batchName == f.studentBatchFilter
            val matchesQuery = qStu.isEmpty() ||
                s.fullName.lowercase().contains(qStu) ||
                s.batchName.lowercase().contains(qStu) ||
                s.gradeLevel.lowercase().contains(qStu) ||
                s.guardianName.lowercase().contains(qStu)
            matchesActive && matchesBatch && matchesQuery
        }

        val availableBatches = data.students.map { it.batchName }.filter { it.isNotBlank() }.distinct().sorted()
        val overallAvgScore = if (data.assessments.isNotEmpty()) {
            data.assessments.map { it.percentage }.average()
        } else null
        val overallAttendanceRate = if (data.attendance.isNotEmpty()) {
            val present = data.attendance.count {
                it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE
            }
            present * 100.0 / data.attendance.size
        } else null

        // Selected month tuition invoices
        val monthInvoices = data.invoices
            .filter { it.billingMonth == f.selectedBillingMonth }
            .sortedWith(
                compareBy<TuitionInvoiceEntity> {
                    when (InvoiceHelper.computeState(it, leadDays, now)) {
                        ComputedInvoiceState.OVERDUE -> 0
                        ComputedInvoiceState.DUE_SOON -> 1
                        ComputedInvoiceState.PENDING -> 2
                        ComputedInvoiceState.PAID -> 3
                    }
                }.thenBy { it.dueDateMillis }
            )
        val filteredMonthInvoices = monthInvoices.filter { inv ->
            val state = InvoiceHelper.computeState(inv, leadDays, now)
            when (f.tuitionFilter) {
                TuitionFilter.ALL -> true
                TuitionFilter.OVERDUE -> state == ComputedInvoiceState.OVERDUE
                TuitionFilter.DUE_SOON -> state == ComputedInvoiceState.DUE_SOON
                TuitionFilter.PENDING -> state != ComputedInvoiceState.PAID
                TuitionFilter.PAID -> state == ComputedInvoiceState.PAID
            }
        }
        val monthBilled = monthInvoices.sumOf { it.amount }
        val monthCollected = monthInvoices.filter { it.status == InvoiceStatus.PAID }.sumOf { it.amount }

        return AcademyUiState(
            settings = data.settings,
            isLiveAiEnabled = aiRepository.isLiveAiEnabled,
            transactions = data.transactions,
            students = data.students,
            assessments = data.assessments,
            attendance = data.attendance,
            invoices = data.invoices,
            dashboardPeriod = f.dashboardPeriod,
            periodIncome = periodIncome,
            periodExpense = periodExpense,
            periodNet = periodIncome - periodExpense,
            allTimeBalance = allIncome - allExpense,
            pendingTuitionTotal = pendingInvoices.sumOf { it.amount },
            overdueInvoices = overdueInvoices,
            dueSoonInvoices = dueSoonInvoices,
            monthlyCashFlow = monthlyPoints,
            expenseSlices = expenseSlices,
            overallAvgScore = overallAvgScore,
            overallAttendanceRate = overallAttendanceRate,
            financeSearch = f.financeSearch,
            financeTypeFilter = f.financeTypeFilter,
            financeCategoryFilter = f.financeCategoryFilter,
            filteredTransactions = filteredTxs,
            scanState = scan,
            studentSearch = f.studentSearch,
            studentBatchFilter = f.studentBatchFilter,
            showArchivedStudents = f.showArchivedStudents,
            availableBatches = availableBatches,
            studentSummaries = studentSummaries,
            filteredStudentSummaries = filteredStudents,
            selectedStudentId = f.selectedStudentId,
            selectedBillingMonth = f.selectedBillingMonth,
            tuitionFilter = f.tuitionFilter,
            monthInvoices = monthInvoices,
            filteredMonthInvoices = filteredMonthInvoices,
            monthCollectedAmount = monthCollected,
            monthBilledAmount = monthBilled,
        )
    }

    companion object {
        fun factory(
            repository: AcademyRepository,
            aiRepository: AiRepository,
            reminderManager: TuitionReminderManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AcademyViewModel(repository, aiRepository, reminderManager) as T
            }
        }
    }
}
