package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.AcademySettingsEntity
import com.example.data.InvoiceStatus
import com.example.data.StudentEntity
import com.example.data.TuitionInvoiceEntity
import com.example.ui.AcademyUiState
import com.example.ui.TuitionFilter
import com.example.ui.components.ClearImeOnDispose
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MathZoneColors
import com.example.ui.theme.MonoTextStyles
import com.example.util.ComputedInvoiceState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.InvoiceHelper
import java.util.Locale

@Composable
fun TuitionScreen(
    state: AcademyUiState,
    onShiftMonth: (Int) -> Unit,
    onFilterChange: (TuitionFilter) -> Unit,
    onGenerateInvoices: () -> Unit,
    onCreateManualInvoice: () -> Unit,
    onRunReminderCheckNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onSendReminder: (TuitionInvoiceEntity) -> Unit,
    onMarkPaid: (TuitionInvoiceEntity) -> Unit,
    onReopenInvoice: (TuitionInvoiceEntity) -> Unit,
    onDeleteInvoice: (TuitionInvoiceEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = MathZoneColors.extended
    val settings = state.settings
    val currency = settings.currencyCode
    val collectionRatio = if (state.monthBilledAmount > 0.0) {
        (state.monthCollectedAmount / state.monthBilledAmount).toFloat().coerceIn(0f, 1f)
    } else 0f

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
                            text = "Tuition & Reminders",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Automated fee alerts & collection ledger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("tuition_settings_button"),
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings),
                        )
                    }
                }
            }

            // Month Switcher & Collection Progress Card
            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier.testTag("tuition_prev_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_previous_month),
                            )
                        }
                        Text(
                            text = DateUtils.formatBillingMonth(state.selectedBillingMonth),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier.testTag("tuition_next_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_month),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                "COLLECTED",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.income,
                            )
                            Text(
                                CurrencyFormatter.format(state.monthCollectedAmount, currency),
                                style = MonoTextStyles.MetricLarge,
                                color = ext.income,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "TOTAL BILLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                CurrencyFormatter.format(state.monthBilledAmount, currency),
                                style = MonoTextStyles.MetricLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { collectionRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = ext.income,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onGenerateInvoices,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("tuition_generate_invoices"),
                        ) {
                            Icon(Icons.Filled.AutoMode, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Month", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onCreateManualInvoice,
                            enabled = state.students.isNotEmpty(),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("tuition_add_invoice"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Single")
                        }
                    }
                }
            }

            // Automated Reminder Schedule Banner
            item {
                LedgerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (settings.remindersEnabled) {
                                        "Auto-Alerts: Daily at ${DateUtils.formatTime(settings.reminderHour, settings.reminderMinute)}"
                                    } else {
                                        "Auto-Alerts Paused"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = if (settings.remindersEnabled) {
                                        "Flags unpaid fees ${settings.reminderLeadDays}d before due date"
                                    } else {
                                        "Turn on in Settings for daily due-date alerts"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onRunReminderCheckNow,
                            modifier = Modifier.testTag("tuition_check_alerts_now"),
                        ) {
                            Text("Check Now")
                        }
                    }
                }
            }

            // Status Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TuitionFilter.entries) { f ->
                        FilterChip(
                            selected = state.tuitionFilter == f,
                            onClick = { onFilterChange(f) },
                            label = { Text(f.label) },
                            modifier = Modifier.testTag("tuition_filter_${f.name.lowercase()}"),
                        )
                    }
                }
            }

            if (state.filteredMonthInvoices.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.NotificationsActive,
                        title = if (state.monthInvoices.isEmpty()) {
                            "No invoices for ${DateUtils.formatBillingMonth(state.selectedBillingMonth)}"
                        } else {
                            "No invoices match this filter"
                        },
                        description = if (state.students.isEmpty()) {
                            "Enroll students first, then generate their monthly tuition invoices in one tap."
                        } else if (state.monthInvoices.isEmpty()) {
                            "Tap Generate Month to create invoices for all active students based on their monthly fee and due day."
                        } else {
                            "Try selecting All to see every invoice for this month."
                        },
                        actionLabel = if (state.students.isNotEmpty() && state.monthInvoices.isEmpty()) {
                            "Generate Monthly Invoices"
                        } else if (state.monthInvoices.isNotEmpty()) {
                            "Show All"
                        } else null,
                        onAction = {
                            if (state.monthInvoices.isEmpty()) onGenerateInvoices()
                            else onFilterChange(TuitionFilter.ALL)
                        },
                    )
                }
            } else {
                items(state.filteredMonthInvoices, key = { it.id }) { inv ->
                    TuitionInvoiceCard(
                        invoice = inv,
                        currencyCode = currency,
                        leadDays = settings.reminderLeadDays,
                        onSendReminder = { onSendReminder(inv) },
                        onMarkPaid = { onMarkPaid(inv) },
                        onReopen = { onReopenInvoice(inv) },
                        onDelete = { onDeleteInvoice(inv) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun TuitionInvoiceCard(
    invoice: TuitionInvoiceEntity,
    currencyCode: String,
    leadDays: Int,
    onSendReminder: () -> Unit,
    onMarkPaid: () -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
) {
    val ext = MathZoneColors.extended
    val computed = InvoiceHelper.computeState(invoice, leadDays)
    val (pillBg, pillFg) = when (computed) {
        ComputedInvoiceState.PAID -> ext.incomeContainer to ext.income
        ComputedInvoiceState.OVERDUE -> ext.expenseContainer to ext.expense
        ComputedInvoiceState.DUE_SOON -> ext.warningContainer to ext.warning
        ComputedInvoiceState.PENDING -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    LedgerCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("invoice_card_${invoice.id}"),
        contentPadding = PaddingValues(15.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = invoice.studentName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (invoice.guardianName.isNotBlank()) {
                    Text(
                        text = "Guardian: ${invoice.guardianName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        text = InvoiceHelper.dueBadgeText(invoice, leadDays),
                        containerColor = pillBg,
                        contentColor = pillFg,
                    )
                    if (invoice.reminderCount > 0) {
                        Text(
                            text = "Reminded ${invoice.reminderCount}x",
                            style = MonoTextStyles.AxisLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.format(invoice.amount, currencyCode),
                    style = MonoTextStyles.MetricMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Due ${DateUtils.formatShortDate(invoice.dueDateMillis)}",
                    style = MonoTextStyles.AxisLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (invoice.status != InvoiceStatus.PAID) {
                OutlinedButton(
                    onClick = onSendReminder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("invoice_remind_${invoice.id}"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remind")
                }
                Button(
                    onClick = onMarkPaid,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("invoice_mark_paid_${invoice.id}"),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark Paid")
                }
            } else {
                OutlinedButton(
                    onClick = onReopen,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reopen Pending")
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete invoice",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendReminderSheet(
    invoice: TuitionInvoiceEntity,
    settings: AcademySettingsEntity,
    onShare: (message: String, subject: String) -> Unit,
    onSms: (phone: String, message: String) -> Unit,
    onEmail: (email: String, subject: String, message: String) -> Unit,
    onCopy: (message: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var message by remember(invoice.id, settings) {
        mutableStateOf(InvoiceHelper.buildReminderMessage(invoice, settings))
    }
    val subject = "Tuition Fee Reminder — ${invoice.studentName} (${DateUtils.formatBillingMonth(invoice.billingMonth)})"

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hideIme = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    ModalBottomSheet(
        onDismissRequest = {
            hideIme()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        ClearImeOnDispose()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Send Tuition Reminder",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "${invoice.studentName} • ${CurrencyFormatter.format(invoice.amount, settings.currencyCode)} due ${DateUtils.formatDate(invoice.dueDateMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Personalized Message") },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_message_input"),
            )
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        hideIme()
                        onShare(message, subject)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_share_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share / WhatsApp")
                }
                OutlinedButton(
                    onClick = {
                        hideIme()
                        onCopy(message)
                    },
                    modifier = Modifier.testTag("reminder_copy_button"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        hideIme()
                        onSms(invoice.guardianPhone, message)
                    },
                    modifier = Modifier.weight(1f).testTag("reminder_sms_button"),
                ) {
                    Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (invoice.guardianPhone.isNotBlank()) "SMS Guardian" else "SMS App")
                }
                FilledTonalButton(
                    onClick = {
                        hideIme()
                        onEmail(invoice.guardianEmail, subject, message)
                    },
                    modifier = Modifier.weight(1f).testTag("reminder_email_button"),
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (invoice.guardianEmail.isNotBlank()) "Email Guardian" else "Email App")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkPaidDialog(
    invoice: TuitionInvoiceEntity,
    currencyCode: String,
    onDismiss: () -> Unit,
    onConfirm: (paymentMethod: String, recordAsIncome: Boolean) -> Unit,
) {
    var paymentMethod by remember { mutableStateOf(AcademyDefaults.paymentMethods.first()) }
    var recordAsIncome by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    AlertDialog(
        onDismissRequest = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onDismiss()
        },
        title = { Text("Confirm Tuition Payment") },
        text = {
            ClearImeOnDispose()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Mark ${invoice.studentName}'s ${DateUtils.formatBillingMonth(invoice.billingMonth)} invoice (${CurrencyFormatter.format(invoice.amount, currencyCode)}) as paid?",
                    style = MaterialTheme.typography.bodyMedium,
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        expanded = it
                    },
                ) {
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Method") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        singleLine = true,
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        AcademyDefaults.paymentMethods.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method) },
                                onClick = {
                                    paymentMethod = method
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = recordAsIncome,
                        onCheckedChange = { recordAsIncome = it },
                    )
                    Text(
                        text = "Automatically add as Tuition Income in ledger",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onConfirm(paymentMethod, recordAsIncome)
                },
                modifier = Modifier.testTag("mark_paid_confirm"),
            ) { Text("Confirm Paid") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onDismiss()
                }
            ) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateInvoiceDialog(
    students: List<StudentEntity>,
    billingMonth: String,
    currencyCode: String,
    onDismiss: () -> Unit,
    onCreate: (StudentEntity, Double, Long) -> Unit,
) {
    val active = remember(students) { students.filter { it.active }.ifEmpty { students } }
    var selected by remember { mutableStateOf(active.firstOrNull()) }
    var amountText by remember(selected) {
        mutableStateOf(selected?.let { String.format(Locale.US, "%.2f", it.monthlyFee) } ?: "")
    }
    var dueDayText by remember(selected) { mutableStateOf((selected?.billingDay ?: 5).toString()) }
    var expanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissSafely: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = dismissSafely,
        title = { Text("New Tuition Invoice") },
        text = {
            ClearImeOnDispose()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Billing period: ${DateUtils.formatBillingMonth(billingMonth)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        expanded = it
                    },
                ) {
                    OutlinedTextField(
                        value = selected?.fullName ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Student") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        singleLine = true,
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        active.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.fullName} (${s.batchName})") },
                                onClick = {
                                    selected = s
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (${CurrencyFormatter.symbolFor(currencyCode).trim()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Due Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    val s = selected ?: return@Button
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    val dueMillis = DateUtils.dueDateMillisForMonth(
                        billingMonth,
                        (dueDayText.toIntOrNull() ?: s.billingDay).coerceIn(1, 28),
                    )
                    onCreate(s, amt, dueMillis)
                },
                enabled = selected != null && amt > 0.0,
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = dismissSafely) { Text("Cancel") }
        },
    )
}
