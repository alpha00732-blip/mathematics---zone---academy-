package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AcademyDao {
    // --- Transactions ---
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(entity: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)

    // --- Students ---
    @Query("SELECT * FROM students ORDER BY active DESC, fullName ASC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE active = 1 ORDER BY fullName ASC")
    suspend fun getActiveStudentsOnce(): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(entity: StudentEntity): Long

    @Update
    suspend fun updateStudent(entity: StudentEntity)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudent(id: Long)

    @Query("UPDATE students SET topicMasteryJson = :masteryJson WHERE id = :studentId")
    suspend fun updateStudentMastery(studentId: Long, masteryJson: String)

    // --- Assessments ---
    @Query("SELECT * FROM assessments ORDER BY dateMillis DESC, id DESC")
    fun observeAllAssessments(): Flow<List<AssessmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessment(entity: AssessmentEntity): Long

    @Query("DELETE FROM assessments WHERE id = :id")
    suspend fun deleteAssessment(id: Long)

    // --- Attendance ---
    @Query("SELECT * FROM attendance ORDER BY dateMillis DESC, id DESC")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(entity: AttendanceEntity): Long

    @Query("DELETE FROM attendance WHERE id = :id")
    suspend fun deleteAttendance(id: Long)

    // --- Tuition Invoices ---
    @Query("SELECT * FROM tuition_invoices ORDER BY dueDateMillis ASC, id DESC")
    fun observeInvoices(): Flow<List<TuitionInvoiceEntity>>

    @Query("SELECT * FROM tuition_invoices WHERE status = 'PENDING'")
    suspend fun getPendingInvoicesOnce(): List<TuitionInvoiceEntity>

    @Query("SELECT COUNT(*) FROM tuition_invoices WHERE studentId = :studentId AND billingMonth = :billingMonth")
    suspend fun countInvoiceForStudentMonth(studentId: Long, billingMonth: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(entity: TuitionInvoiceEntity): Long

    @Update
    suspend fun updateInvoice(entity: TuitionInvoiceEntity)

    @Query("DELETE FROM tuition_invoices WHERE id = :id")
    suspend fun deleteInvoice(id: Long)

    @Query(
        "UPDATE tuition_invoices SET lastRemindedAtMillis = :timestampMillis, " +
            "reminderCount = reminderCount + 1 WHERE id = :invoiceId"
    )
    suspend fun recordInvoiceReminder(invoiceId: Long, timestampMillis: Long)

    @Query(
        "UPDATE tuition_invoices SET studentName = :studentName, guardianName = :guardianName, " +
            "guardianPhone = :guardianPhone, guardianEmail = :guardianEmail WHERE studentId = :studentId"
    )
    suspend fun syncStudentInfoOnInvoices(
        studentId: Long,
        studentName: String,
        guardianName: String,
        guardianPhone: String,
        guardianEmail: String,
    )

    @Transaction
    suspend fun markInvoicePaidAtomic(
        invoice: TuitionInvoiceEntity,
        paidAtMillis: Long,
        paymentMethod: String,
        recordAsIncome: Boolean,
        monthDisplayLabel: String,
    ): Long? {
        var linkedTxId = invoice.linkedTransactionId
        if (recordAsIncome && linkedTxId == null) {
            linkedTxId = insertTransaction(
                TransactionEntity(
                    type = TransactionType.INCOME,
                    title = "Tuition — ${invoice.studentName}",
                    merchant = invoice.studentName,
                    amount = invoice.amount,
                    taxAmount = 0.0,
                    category = "Tuition Fees",
                    paymentMethod = paymentMethod,
                    dateMillis = paidAtMillis,
                    notes = "Monthly tuition fee for $monthDisplayLabel",
                    linkedInvoiceId = invoice.id,
                    createdAtMillis = paidAtMillis,
                )
            )
        }
        updateInvoice(
            invoice.copy(
                status = InvoiceStatus.PAID,
                paidAtMillis = paidAtMillis,
                linkedTransactionId = linkedTxId,
            )
        )
        return linkedTxId
    }

    @Transaction
    suspend fun reopenInvoiceAtomic(invoice: TuitionInvoiceEntity) {
        invoice.linkedTransactionId?.let { txId ->
            deleteTransaction(txId)
        }
        updateInvoice(
            invoice.copy(
                status = InvoiceStatus.PENDING,
                paidAtMillis = null,
                linkedTransactionId = null,
            )
        )
    }

    // --- Settings ---
    @Query("SELECT * FROM academy_settings WHERE id = 1")
    fun observeSettings(): Flow<AcademySettingsEntity?>

    @Query("SELECT * FROM academy_settings WHERE id = 1")
    suspend fun getSettingsOnce(): AcademySettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: AcademySettingsEntity)
}
