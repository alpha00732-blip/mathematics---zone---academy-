package com.example.data

import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AcademyRepository(private val dao: AcademyDao) {

    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val students: Flow<List<StudentEntity>> = dao.observeStudents()
    val assessments: Flow<List<AssessmentEntity>> = dao.observeAllAssessments()
    val attendance: Flow<List<AttendanceEntity>> = dao.observeAllAttendance()
    val invoices: Flow<List<TuitionInvoiceEntity>> = dao.observeInvoices()
    val settings: Flow<AcademySettingsEntity> = dao.observeSettings().map {
        it ?: AcademySettingsEntity()
    }

    suspend fun saveTransaction(entity: TransactionEntity): Long {
        return if (entity.id == 0L) {
            dao.insertTransaction(entity)
        } else {
            dao.updateTransaction(entity)
            entity.id
        }
    }

    suspend fun deleteTransaction(id: Long) {
        dao.deleteTransaction(id)
    }

    suspend fun saveStudent(entity: StudentEntity): Long {
        return if (entity.id == 0L) {
            dao.insertStudent(entity)
        } else {
            dao.updateStudent(entity)
            dao.syncStudentInfoOnInvoices(
                studentId = entity.id,
                studentName = entity.fullName,
                guardianName = entity.guardianName,
                guardianPhone = entity.guardianPhone,
                guardianEmail = entity.guardianEmail,
            )
            entity.id
        }
    }

    suspend fun deleteStudent(id: Long) {
        dao.deleteStudent(id)
    }

    suspend fun updateTopicMastery(studentId: Long, mastery: Map<String, Int>) {
        dao.updateStudentMastery(studentId, serializeTopicMastery(mastery))
    }

    suspend fun addAssessment(entity: AssessmentEntity): Long = dao.insertAssessment(entity)

    suspend fun deleteAssessment(id: Long) = dao.deleteAssessment(id)

    suspend fun addAttendance(entity: AttendanceEntity): Long = dao.insertAttendance(entity)

    suspend fun deleteAttendance(id: Long) = dao.deleteAttendance(id)

    suspend fun saveInvoice(entity: TuitionInvoiceEntity): Long {
        return if (entity.id == 0L) {
            dao.insertInvoice(entity)
        } else {
            dao.updateInvoice(entity)
            entity.id
        }
    }

    suspend fun deleteInvoice(id: Long) = dao.deleteInvoice(id)

    suspend fun generateMonthlyInvoices(billingMonth: String): Int {
        val activeStudents = dao.getActiveStudentsOnce()
        var createdCount = 0
        for (student in activeStudents) {
            if (student.monthlyFee <= 0.0) continue
            val existing = dao.countInvoiceForStudentMonth(student.id, billingMonth)
            if (existing == 0) {
                val dueMillis = DateUtils.dueDateMillisForMonth(billingMonth, student.billingDay)
                dao.insertInvoice(
                    TuitionInvoiceEntity(
                        studentId = student.id,
                        studentName = student.fullName,
                        guardianName = student.guardianName,
                        guardianPhone = student.guardianPhone,
                        guardianEmail = student.guardianEmail,
                        billingMonth = billingMonth,
                        amount = student.monthlyFee,
                        dueDateMillis = dueMillis,
                        status = InvoiceStatus.PENDING,
                    )
                )
                createdCount++
            }
        }
        return createdCount
    }

    suspend fun markInvoicePaid(
        invoice: TuitionInvoiceEntity,
        paymentMethod: String,
        recordAsIncome: Boolean,
    ) {
        dao.markInvoicePaidAtomic(
            invoice = invoice,
            paidAtMillis = System.currentTimeMillis(),
            paymentMethod = paymentMethod,
            recordAsIncome = recordAsIncome,
            monthDisplayLabel = DateUtils.formatBillingMonth(invoice.billingMonth),
        )
    }

    suspend fun reopenInvoice(invoice: TuitionInvoiceEntity) {
        dao.reopenInvoiceAtomic(invoice)
    }

    suspend fun recordReminderSent(invoiceId: Long) {
        dao.recordInvoiceReminder(invoiceId, System.currentTimeMillis())
    }

    suspend fun getPendingInvoicesOnce(): List<TuitionInvoiceEntity> = dao.getPendingInvoicesOnce()

    suspend fun getSettingsOnce(): AcademySettingsEntity = dao.getSettingsOnce() ?: AcademySettingsEntity()

    suspend fun saveSettings(settings: AcademySettingsEntity) {
        dao.upsertSettings(settings.copy(id = 1))
    }
}
