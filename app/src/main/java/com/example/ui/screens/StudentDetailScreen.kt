package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AcademyDefaults
import com.example.data.AssessmentEntity
import com.example.data.AttendanceEntity
import com.example.data.AttendanceStatus
import com.example.data.InvoiceStatus
import com.example.data.StudentEntity
import com.example.data.TuitionInvoiceEntity
import com.example.ui.StudentSummary
import com.example.ui.components.ClearImeOnDispose
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.ScoreTrendChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.MathZoneColors
import com.example.ui.theme.MonoTextStyles
import com.example.util.ComputedInvoiceState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.InvoiceHelper
import java.util.Locale
import kotlin.math.roundToInt

private enum class StudentDetailTab(val label: String) {
    MASTERY("Mastery"),
    SCORES("Scores"),
    ATTENDANCE("Attendance"),
    TUITION("Tuition"),
}

@Composable
fun StudentDetailScreen(
    summary: StudentSummary,
    assessments: List<AssessmentEntity>,
    attendance: List<AttendanceEntity>,
    invoices: List<TuitionInvoiceEntity>,
    currencyCode: String,
    leadDays: Int,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditStudent: (StudentEntity) -> Unit,
    onToggleArchive: (StudentEntity) -> Unit,
    onDeleteStudent: (StudentEntity) -> Unit,
    onSaveMastery: (Long, Map<String, Int>) -> Unit,
    onAddAssessment: (studentId: Long, title: String, topic: String, score: Double, maxScore: Double, remarks: String) -> Unit,
    onDeleteAssessment: (Long) -> Unit,
    onLogAttendance: (studentId: Long, status: String, note: String) -> Unit,
    onDeleteAttendance: (Long) -> Unit,
    onRemindInvoice: (TuitionInvoiceEntity) -> Unit,
    onMarkInvoicePaid: (TuitionInvoiceEntity) -> Unit,
    onSmsGuardian: (String) -> Unit,
    onEmailGuardian: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val student = summary.student
    val ext = MathZoneColors.extended
    var activeTab by remember(student.id) { mutableStateOf(StudentDetailTab.MASTERY) }
    var showAddScoreDialog by remember { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val draftMastery = remember(student.id, student.topicMasteryJson) {
        mutableStateMapOf<String, Int>().apply { putAll(student.topicMastery()) }
    }
    var masteryDirty by remember(student.id, student.topicMasteryJson) { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("student_detail_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_back),
                            )
                        }
                    }
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row {
                    IconButton(
                        onClick = { onEditStudent(student) },
                        modifier = Modifier.testTag("student_detail_edit"),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit))
                    }
                    IconButton(
                        onClick = { onToggleArchive(student) },
                        modifier = Modifier.testTag("student_detail_archive"),
                    ) {
                        Icon(
                            imageVector = if (student.active) Icons.Filled.Archive else Icons.Filled.Unarchive,
                            contentDescription = if (student.active) "Archive student" else "Restore student",
                        )
                    }
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("student_detail_delete"),
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        // Student Profile Overview Card
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = student.fullName.take(1).uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${student.batchName} • ${student.gradeLevel}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Fee: ${CurrencyFormatter.format(student.monthlyFee, currencyCode)}/mo • Due day ${student.billingDay}",
                            style = MonoTextStyles.AxisLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (student.guardianName.isNotBlank()) {
                            Text(
                                text = "Guardian: ${student.guardianName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (student.guardianPhone.isNotBlank()) {
                        IconButton(onClick = { onSmsGuardian(student.guardianPhone) }) {
                            Icon(
                                Icons.Filled.Sms,
                                contentDescription = "Message guardian",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (student.guardianEmail.isNotBlank()) {
                        IconButton(onClick = { onEmailGuardian(student.guardianEmail) }) {
                            Icon(
                                Icons.Filled.Email,
                                contentDescription = "Email guardian",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ProfileStat(
                        label = "SCORE AVG",
                        value = summary.averageScorePercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    ProfileStat(
                        label = "ATTENDANCE",
                        value = summary.attendancePercent?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    ProfileStat(
                        label = "MASTERY",
                        value = "${summary.averageMasteryPercent}%",
                        modifier = Modifier.weight(1f),
                    )
                    ProfileStat(
                        label = "PENDING",
                        value = CurrencyFormatter.formatCompact(summary.pendingTuitionAmount, currencyCode),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (student.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = student.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Sub-Tab Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StudentDetailTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        when (activeTab) {
            StudentDetailTab.MASTERY -> {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Math Topic Mastery", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Slide to update progress per syllabus area",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = { showAddTopicDialog = true },
                                modifier = Modifier.testTag("student_add_topic"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Topic")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        draftMastery.entries.forEach { (topic, value) ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(topic, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "$value%",
                                        style = MonoTextStyles.MetricSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Slider(
                                    value = value.toFloat(),
                                    onValueChange = {
                                        draftMastery[topic] = (it / 5f).roundToInt() * 5
                                        masteryDirty = true
                                    },
                                    valueRange = 0f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }
                        }
                        if (masteryDirty) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onSaveMastery(student.id, draftMastery.toMap())
                                    masteryDirty = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_save_mastery"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Topic Mastery")
                            }
                        }
                    }
                }
            }

            StudentDetailTab.SCORES -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Tests & Quizzes (${assessments.size})", style = MaterialTheme.typography.titleMedium)
                        FilledTonalButton(
                            onClick = { showAddScoreDialog = true },
                            modifier = Modifier.testTag("student_log_score_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log Score")
                        }
                    }
                }
                if (assessments.isNotEmpty()) {
                    item {
                        val chronological = remember(assessments) { assessments.reversed() }
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Score Progression", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            ScoreTrendChart(
                                percentages = chronological.map { it.percentage },
                                labels = chronological.map { DateUtils.formatShortDate(it.dateMillis) },
                            )
                        }
                    }
                    items(assessments, key = { it.id }) { a ->
                        val pct = a.percentage
                        LedgerCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${a.topic} • ${DateUtils.formatDate(a.dateMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (a.remarks.isNotBlank()) {
                                        Text(
                                            a.remarks,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = String.format(Locale.US, "%.0f%%", pct),
                                        style = MonoTextStyles.MetricMedium,
                                        color = when {
                                            pct >= 80.0 -> ext.income
                                            pct >= 60.0 -> ext.warning
                                            else -> ext.expense
                                        },
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.0f / %.0f", a.score, a.maxScore),
                                        style = MonoTextStyles.AxisLabel,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteAssessment(a.id) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete score",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Assessment,
                            title = "No exam scores yet",
                            description = "Log quiz, midterm, or mock exam results to generate a progress trend chart.",
                            actionLabel = "Log First Score",
                            onAction = { showAddScoreDialog = true },
                        )
                    }
                }
            }

            StudentDetailTab.ATTENDANCE -> {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Mark Today's Session", style = MaterialTheme.typography.titleMedium)
                        Text(
                            DateUtils.formatDate(System.currentTimeMillis()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onLogAttendance(student.id, AttendanceStatus.PRESENT, "") },
                                modifier = Modifier.weight(1f).testTag("att_mark_present"),
                                colors = ButtonDefaults.buttonColors(containerColor = ext.statusPresent),
                            ) { Text("Present") }
                            FilledTonalButton(
                                onClick = { onLogAttendance(student.id, AttendanceStatus.LATE, "") },
                                modifier = Modifier.weight(1f).testTag("att_mark_late"),
                            ) { Text("Late") }
                            OutlinedButton(
                                onClick = { onLogAttendance(student.id, AttendanceStatus.ABSENT, "") },
                                modifier = Modifier.weight(1f).testTag("att_mark_absent"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.statusAbsent),
                            ) { Text("Absent") }
                        }
                    }
                }
                if (attendance.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.EventAvailable,
                            title = "No attendance recorded",
                            description = "Use the quick buttons above to record class check-ins.",
                        )
                    }
                } else {
                    items(attendance, key = { it.id }) { rec ->
                        val (bg, fg) = when (rec.status) {
                            AttendanceStatus.PRESENT -> ext.incomeContainer to ext.statusPresent
                            AttendanceStatus.LATE -> ext.warningContainer to ext.statusLate
                            else -> ext.expenseContainer to ext.statusAbsent
                        }
                        LedgerCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        DateUtils.formatDate(rec.dateMillis),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    if (rec.note.isNotBlank()) {
                                        Text(
                                            rec.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = rec.status,
                                        containerColor = bg,
                                        contentColor = fg,
                                    )
                                    IconButton(onClick = { onDeleteAttendance(rec.id) }) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete attendance",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StudentDetailTab.TUITION -> {
                if (invoices.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "No tuition invoices yet",
                            description = "Generate monthly tuition invoices from the Tuition tab to track payments and reminders for ${student.fullName}.",
                        )
                    }
                } else {
                    items(invoices, key = { it.id }) { inv ->
                        val state = InvoiceHelper.computeState(inv, leadDays)
                        val (bg, fg) = when (state) {
                            ComputedInvoiceState.PAID -> ext.incomeContainer to ext.income
                            ComputedInvoiceState.OVERDUE -> ext.expenseContainer to ext.expense
                            ComputedInvoiceState.DUE_SOON -> ext.warningContainer to ext.warning
                            ComputedInvoiceState.PENDING -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        LedgerCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        DateUtils.formatBillingMonth(inv.billingMonth),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusPill(
                                        text = InvoiceHelper.dueBadgeText(inv, leadDays),
                                        containerColor = bg,
                                        contentColor = fg,
                                    )
                                }
                                Text(
                                    CurrencyFormatter.format(inv.amount, currencyCode),
                                    style = MonoTextStyles.MetricMedium,
                                )
                            }
                            if (inv.status != InvoiceStatus.PAID) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onRemindInvoice(inv) },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Remind") }
                                    Button(
                                        onClick = { onMarkInvoicePaid(inv) },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Mark Paid") }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }

    if (showAddScoreDialog) {
        AddScoreDialog(
            topics = draftMastery.keys.toList().ifEmpty { AcademyDefaults.defaultMathTopics },
            onDismiss = { showAddScoreDialog = false },
            onSave = { title, topic, score, maxScore, remarks ->
                onAddAssessment(student.id, title, topic, score, maxScore, remarks)
                showAddScoreDialog = false
            },
        )
    }

    if (showAddTopicDialog) {
        var topicName by remember { mutableStateOf("") }
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        AlertDialog(
            onDismissRequest = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                showAddTopicDialog = false
            },
            title = { Text("Add Math Topic") },
            text = {
                ClearImeOnDispose()
                OutlinedTextField(
                    value = topicName,
                    onValueChange = { topicName = it },
                    label = { Text("Topic Name") },
                    placeholder = { Text("e.g., Linear Algebra, Matrices") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        val cleaned = topicName.trim()
                        if (cleaned.isNotEmpty() && !draftMastery.containsKey(cleaned)) {
                            draftMastery[cleaned] = 0
                            masteryDirty = true
                        }
                        showAddTopicDialog = false
                    },
                    enabled = topicName.isNotBlank(),
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        showAddTopicDialog = false
                    }
                ) { Text("Cancel") }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove ${student.fullName}?") },
            text = { Text("This deletes the student's profile, exam scores, attendance logs, and tuition invoice records.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeleteStudent(student)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoTextStyles.MetricSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun AddScoreDialog(
    topics: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, topic: String, score: Double, maxScore: Double, remarks: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var topicIdx by remember { mutableIntStateOf(0) }
    var scoreText by remember { mutableStateOf("") }
    var maxText by remember { mutableStateOf("100") }
    var remarks by remember { mutableStateOf("") }
    val score = scoreText.toDoubleOrNull()
    val maxScore = maxText.toDoubleOrNull()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissSafely: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = dismissSafely,
        title = { Text("Log Assessment Score") },
        text = {
            ClearImeOnDispose()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Quiz / Exam Title *") },
                    placeholder = { Text("e.g., Chapter 4 Quiz") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("score_dialog_title"),
                )
                OutlinedTextField(
                    value = topics.getOrElse(topicIdx) { "Algebra" },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Topic (tap Next to cycle)") },
                    trailingIcon = {
                        TextButton(onClick = { topicIdx = (topicIdx + 1) % topics.size.coerceAtLeast(1) }) {
                            Text("Next")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it },
                        label = { Text("Score *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("score_dialog_score"),
                    )
                    OutlinedTextField(
                        value = maxText,
                        onValueChange = { maxText = it },
                        label = { Text("Out of *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Teacher Remarks") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    if (score != null && maxScore != null && maxScore > 0.0) {
                        onSave(title, topics.getOrElse(topicIdx) { "General" }, score, maxScore, remarks)
                    }
                },
                enabled = title.isNotBlank() && score != null && maxScore != null && maxScore > 0.0 && score >= 0.0,
                modifier = Modifier.testTag("score_dialog_save"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = dismissSafely) { Text("Cancel") }
        },
    )
}
