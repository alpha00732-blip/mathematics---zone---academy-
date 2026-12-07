package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.StudentEntity
import com.example.ui.AcademyUiState
import com.example.ui.StudentSummary
import com.example.ui.components.ClearImeOnDispose
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MathZoneColors
import com.example.ui.theme.MonoTextStyles
import com.example.util.CurrencyFormatter
import java.util.Locale

@Composable
fun StudentsScreen(
    state: AcademyUiState,
    onSearchChange: (String) -> Unit,
    onBatchFilterChange: (String?) -> Unit,
    onToggleShowArchived: (Boolean) -> Unit,
    onAddStudent: () -> Unit,
    onSelectStudent: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currency = state.settings.currencyCode
    val activeCount = state.students.count { it.active }
    val avgScore = state.overallAvgScore?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—"
    val avgAtt = state.overallAttendanceRate?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—"

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Students & Progress",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Track exam scores, attendance & topic mastery",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddStudent,
                        modifier = Modifier.testTag("students_add_button"),
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enroll")
                    }
                }
            }

            // Summary KPI Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudentKpiPill("ENROLLED", activeCount.toString(), Modifier.weight(1f))
                    StudentKpiPill("AVG SCORE", avgScore, Modifier.weight(1f))
                    StudentKpiPill("ATTENDANCE", avgAtt, Modifier.weight(1f))
                }
            }

            // Search & Batch Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.studentSearch,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search student, batch, or guardian...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.studentSearch.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("students_search_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.studentBatchFilter == null,
                                onClick = { onBatchFilterChange(null) },
                                label = { Text("All Batches") },
                            )
                        }
                        items(state.availableBatches) { batch ->
                            FilterChip(
                                selected = state.studentBatchFilter == batch,
                                onClick = {
                                    onBatchFilterChange(if (state.studentBatchFilter == batch) null else batch)
                                },
                                label = { Text(batch) },
                            )
                        }
                        if (state.students.any { !it.active }) {
                            item {
                                FilterChip(
                                    selected = state.showArchivedStudents,
                                    onClick = { onToggleShowArchived(!state.showArchivedStudents) },
                                    label = { Text("Include Archived") },
                                )
                            }
                        }
                    }
                }
            }

            if (state.filteredStudentSummaries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.School,
                        title = if (state.students.isEmpty()) "No students enrolled yet" else "No matching students",
                        description = if (state.students.isEmpty()) {
                            "Enroll your first student with their math batch, monthly fee, and guardian contact to track progress and automate tuition reminders."
                        } else {
                            "Adjust your search query or batch filter."
                        },
                        actionLabel = if (state.students.isEmpty()) "Enroll First Student" else "Clear Filters",
                        actionTestTag = "students_empty_action",
                        onAction = {
                            if (state.students.isEmpty()) {
                                onAddStudent()
                            } else {
                                onSearchChange("")
                                onBatchFilterChange(null)
                            }
                        },
                    )
                }
            } else {
                items(state.filteredStudentSummaries, key = { it.student.id }) { summary ->
                    StudentRosterCard(
                        summary = summary,
                        currencyCode = currency,
                        isSelected = summary.student.id == state.selectedStudentId,
                        onClick = { onSelectStudent(summary.student.id) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun StudentKpiPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    LedgerCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoTextStyles.MetricLarge,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun StudentRosterCard(
    summary: StudentSummary,
    currencyCode: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val s = summary.student
    val ext = MathZoneColors.extended
    val initials = remember(s.fullName) {
        s.fullName.trim().split(Regex("\\s+")).take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "S" }
    }

    LedgerCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_card_${s.id}"),
        containerColor = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        onClick = onClick,
        contentPadding = PaddingValues(15.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (s.active) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (s.active) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = s.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!s.active) {
                        StatusPill(
                            text = "Archived",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (summary.overdueCount > 0) {
                        StatusPill(
                            text = "Fee Due",
                            containerColor = ext.expenseContainer,
                            contentColor = ext.expense,
                        )
                    }
                }
                Text(
                    text = "${s.batchName} • ${s.gradeLevel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.formatCompact(s.monthlyFee, currencyCode),
                    style = MonoTextStyles.MetricSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "/month",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Topic Mastery",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${summary.averageMasteryPercent}%",
                style = MonoTextStyles.AxisLabel,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (summary.averageMasteryPercent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val scoreStr = summary.averageScorePercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "No scores"
            val attStr = summary.attendancePercent?.let { String.format(Locale.US, "%.0f%% present", it) } ?: "No check-ins"
            Text(
                text = "Exam avg: $scoreStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = attStr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentEditorDialog(
    initial: StudentEntity?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (StudentEntity) -> Unit,
) {
    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var batchName by remember { mutableStateOf(initial?.batchName ?: AcademyDefaults.defaultBatches.first()) }
    var gradeLevel by remember { mutableStateOf(initial?.gradeLevel ?: "Grade 10") }
    var feeText by remember {
        mutableStateOf(
            initial?.takeIf { it.monthlyFee > 0.0 }?.let { String.format(Locale.US, "%.2f", it.monthlyFee) } ?: ""
        )
    }
    var billingDayText by remember { mutableStateOf((initial?.billingDay ?: 5).toString()) }
    var guardianName by remember { mutableStateOf(initial?.guardianName ?: "") }
    var guardianPhone by remember { mutableStateOf(initial?.guardianPhone ?: "") }
    var guardianEmail by remember { mutableStateOf(initial?.guardianEmail ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var batchExpanded by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissSafely: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = dismissSafely,
        title = {
            Text(
                text = if (initial == null) "Enroll Student" else "Edit Student",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            ClearImeOnDispose()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Student Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_editor_name"),
                )

                ExposedDropdownMenuBox(
                    expanded = batchExpanded,
                    onExpandedChange = { batchExpanded = it },
                ) {
                    OutlinedTextField(
                        value = batchName,
                        onValueChange = { batchName = it },
                        label = { Text("Course / Batch") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(batchExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = batchExpanded,
                        onDismissRequest = { batchExpanded = false },
                    ) {
                        AcademyDefaults.defaultBatches.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset) },
                                onClick = {
                                    batchName = preset
                                    batchExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = gradeLevel,
                    onValueChange = { gradeLevel = it },
                    label = { Text("Grade / Level") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it },
                        label = { Text("Monthly Fee (${CurrencyFormatter.symbolFor(currencyCode).trim()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("student_editor_fee"),
                    )
                    OutlinedTextField(
                        value = billingDayText,
                        onValueChange = { billingDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Due Day") },
                        placeholder = { Text("1-28") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }

                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it },
                    label = { Text("Parent / Guardian Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = guardianPhone,
                    onValueChange = { guardianPhone = it },
                    label = { Text("Guardian Phone (SMS)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = guardianEmail,
                    onValueChange = { guardianEmail = it },
                    label = { Text("Guardian Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Instructor Notes") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    val entity = (initial ?: StudentEntity(
                        fullName = "",
                        batchName = "",
                        gradeLevel = "",
                        monthlyFee = 0.0,
                    )).copy(
                        fullName = fullName,
                        batchName = batchName,
                        gradeLevel = gradeLevel,
                        monthlyFee = feeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        billingDay = (billingDayText.toIntOrNull() ?: 5).coerceIn(1, 28),
                        guardianName = guardianName,
                        guardianPhone = guardianPhone,
                        guardianEmail = guardianEmail,
                        notes = notes,
                    )
                    onSave(entity)
                },
                enabled = fullName.isNotBlank(),
                modifier = Modifier.testTag("student_editor_save"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = dismissSafely) {
                Text("Cancel")
            }
        },
    )
}
