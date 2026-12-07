package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.TuitionInvoiceEntity
import com.example.ui.AcademyUiState
import com.example.ui.DashboardPeriod
import com.example.ui.components.CashFlowBarChart
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.MathZoneColors
import com.example.ui.theme.MonoTextStyles
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.InvoiceHelper
import java.util.Locale

@Composable
fun DashboardScreen(
    state: AcademyUiState,
    isWideLayout: Boolean,
    onSelectPeriod: (DashboardPeriod) -> Unit,
    onOpenSettings: () -> Unit,
    onScanReceipt: () -> Unit,
    onAddTransaction: () -> Unit,
    onAddStudent: () -> Unit,
    onOpenFinances: () -> Unit,
    onOpenStudents: () -> Unit,
    onOpenTuition: () -> Unit,
    onRemindInvoice: (TuitionInvoiceEntity) -> Unit,
    onSelectStudent: (Long) -> Unit,
    onInspectTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = MathZoneColors.extended
    val currency = state.settings.currencyCode
    val activeStudents = state.students.count { it.active }
    val urgentInvoices = (state.overdueInvoices + state.dueSoonInvoices).take(4)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.settings.academyName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            // Editorial Emerald Net Balance Hero Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = ext.heroStart,
                    tonalElevation = 3.dp,
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_academy_banner_1796646097505),
                            contentDescription = stringResource(R.string.cd_academy_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                            alpha = 0.55f,
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ext.heroEnd.copy(alpha = 0.90f),
                                            ext.heroStart.copy(alpha = 0.65f),
                                            ext.heroEnd.copy(alpha = 0.45f),
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "NET ${state.dashboardPeriod.label.uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.heroAccent,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "Balance ${CurrencyFormatter.formatCompact(state.allTimeBalance, currency)}",
                                        style = MonoTextStyles.AxisLabel,
                                        color = ext.heroText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = CurrencyFormatter.format(state.periodNet, currency, showSign = state.periodNet > 0),
                                style = MonoTextStyles.HeroAmount,
                                color = ext.heroText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                HeroFlowBadge(
                                    label = "Income",
                                    amount = CurrencyFormatter.format(state.periodIncome, currency),
                                    icon = Icons.Filled.ArrowDownward,
                                    iconTint = ext.heroAccent,
                                    textColor = ext.heroText,
                                    subtextColor = ext.heroSubtext,
                                    modifier = Modifier.weight(1f),
                                )
                                HeroFlowBadge(
                                    label = "Expenses",
                                    amount = CurrencyFormatter.format(state.periodExpense, currency),
                                    icon = Icons.Filled.ArrowUpward,
                                    iconTint = Color(0xFFFFB4AB),
                                    textColor = ext.heroText,
                                    subtextColor = ext.heroSubtext,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Period Selector Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DashboardPeriod.entries) { period ->
                        val selected = period == state.dashboardPeriod
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("period_chip_${period.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionTile(
                        label = "Scan\nReceipt",
                        icon = Icons.Filled.DocumentScanner,
                        container = MaterialTheme.colorScheme.primary,
                        content = MaterialTheme.colorScheme.onPrimary,
                        testTag = "quick_scan_receipt",
                        onClick = onScanReceipt,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        label = "Add\nEntry",
                        icon = Icons.Filled.Add,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        testTag = "quick_add_entry",
                        onClick = onAddTransaction,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        label = "Enroll\nStudent",
                        icon = Icons.Filled.PersonAdd,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                        testTag = "quick_add_student",
                        onClick = onAddStudent,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        label = "Fee\nAlerts",
                        icon = Icons.Filled.NotificationsActive,
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                        testTag = "quick_tuition_alerts",
                        onClick = onOpenTuition,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // KPI Metrics Grid
            item {
                val overdueCount = state.overdueInvoices.size
                val dueSoonCount = state.dueSoonInvoices.size
                val scoreText = state.overallAvgScore?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                val attText = state.overallAttendanceRate?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—"

                if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MetricMiniCard(
                            label = "Pending Tuition",
                            value = CurrencyFormatter.formatCompact(state.pendingTuitionTotal, currency),
                            subtitle = if (overdueCount > 0) "$overdueCount overdue" else "$dueSoonCount due soon",
                            icon = Icons.Outlined.AccountBalanceWallet,
                            tint = if (overdueCount > 0) ext.expense else ext.warning,
                            tintBg = if (overdueCount > 0) ext.expenseContainer else ext.warningContainer,
                            onClick = onOpenTuition,
                            modifier = Modifier.weight(1f).testTag("kpi_pending_tuition"),
                        )
                        MetricMiniCard(
                            label = "Active Students",
                            value = activeStudents.toString(),
                            subtitle = "${state.availableBatches.size} active batches",
                            icon = Icons.Filled.School,
                            tint = MaterialTheme.colorScheme.primary,
                            tintBg = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenStudents,
                            modifier = Modifier.weight(1f).testTag("kpi_students"),
                        )
                        MetricMiniCard(
                            label = "Avg Math Score",
                            value = scoreText,
                            subtitle = "${state.assessments.size} assessments",
                            icon = Icons.Outlined.BarChart,
                            tint = MaterialTheme.colorScheme.tertiary,
                            tintBg = MaterialTheme.colorScheme.tertiaryContainer,
                            onClick = onOpenStudents,
                            modifier = Modifier.weight(1f),
                        )
                        MetricMiniCard(
                            label = "Attendance",
                            value = attText,
                            subtitle = "${state.attendance.size} logged sessions",
                            icon = Icons.Outlined.CheckCircle,
                            tint = ext.income,
                            tintBg = ext.incomeContainer,
                            onClick = onOpenStudents,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MetricMiniCard(
                                label = "Pending Tuition",
                                value = CurrencyFormatter.formatCompact(state.pendingTuitionTotal, currency),
                                subtitle = if (overdueCount > 0) "$overdueCount overdue" else "$dueSoonCount due soon",
                                icon = Icons.Outlined.AccountBalanceWallet,
                                tint = if (overdueCount > 0) ext.expense else ext.warning,
                                tintBg = if (overdueCount > 0) ext.expenseContainer else ext.warningContainer,
                                onClick = onOpenTuition,
                                modifier = Modifier.weight(1f).testTag("kpi_pending_tuition"),
                            )
                            MetricMiniCard(
                                label = "Active Students",
                                value = activeStudents.toString(),
                                subtitle = "${state.availableBatches.size} batch(es)",
                                icon = Icons.Filled.School,
                                tint = MaterialTheme.colorScheme.primary,
                                tintBg = MaterialTheme.colorScheme.primaryContainer,
                                onClick = onOpenStudents,
                                modifier = Modifier.weight(1f).testTag("kpi_students"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MetricMiniCard(
                                label = "Avg Math Score",
                                value = scoreText,
                                subtitle = "${state.assessments.size} logged tests",
                                icon = Icons.Outlined.BarChart,
                                tint = MaterialTheme.colorScheme.tertiary,
                                tintBg = MaterialTheme.colorScheme.tertiaryContainer,
                                onClick = onOpenStudents,
                                modifier = Modifier.weight(1f),
                            )
                            MetricMiniCard(
                                label = "Attendance",
                                value = attText,
                                subtitle = "${state.attendance.size} check-ins",
                                icon = Icons.Outlined.CheckCircle,
                                tint = ext.income,
                                tintBg = ext.incomeContainer,
                                onClick = onOpenStudents,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Cash Flow & Expense Breakdown Charts (side-by-side on wide screens)
            item {
                if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CashFlowSectionCard(state, currency, Modifier.weight(1.2f))
                        ExpenseBreakdownCard(state, currency, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CashFlowSectionCard(state, currency, Modifier.fillMaxWidth())
                        ExpenseBreakdownCard(state, currency, Modifier.fillMaxWidth())
                    }
                }
            }

            // Urgent Tuition Fee Reminders
            if (urgentInvoices.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Tuition Follow-Ups",
                        subtitle = "Overdue and upcoming fees needing reminders",
                        actionLabel = "View All",
                        actionTestTag = "dashboard_view_all_tuition",
                        onAction = onOpenTuition,
                    )
                }
                items(urgentInvoices, key = { "dash_inv_${it.id}" }) { inv ->
                    val isOverdue = state.overdueInvoices.any { it.id == inv.id }
                    val badgeText = InvoiceHelper.dueBadgeText(inv, state.settings.reminderLeadDays)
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
                                    text = inv.studentName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StatusPill(
                                        text = badgeText,
                                        containerColor = if (isOverdue) ext.expenseContainer else ext.warningContainer,
                                        contentColor = if (isOverdue) ext.expense else ext.warning,
                                        icon = Icons.Outlined.Schedule,
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(inv.amount, currency),
                                        style = MonoTextStyles.MetricSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { onRemindInvoice(inv) },
                                modifier = Modifier.testTag("dashboard_remind_${inv.id}"),
                            ) {
                                Text("Remind")
                            }
                        }
                    }
                }
            }

            // Student Progress Snapshot
            if (state.studentSummaries.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Student Progress",
                        subtitle = "Latest mastery & exam averages",
                        actionLabel = "Roster",
                        actionTestTag = "dashboard_view_students",
                        onAction = onOpenStudents,
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.studentSummaries.filter { it.student.active }.take(6), key = { it.student.id }) { summary ->
                            LedgerCard(
                                modifier = Modifier
                                    .width(196.dp)
                                    .testTag("dash_student_${summary.student.id}"),
                                onClick = { onSelectStudent(summary.student.id) },
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = summary.student.fullName.take(1).uppercase(Locale.getDefault()),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = summary.student.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = summary.student.batchName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = "SCORE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = summary.averageScorePercent?.let {
                                                String.format(Locale.US, "%.0f%%", it)
                                            } ?: "—",
                                            style = MonoTextStyles.MetricMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "MASTERY",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "${summary.averageMasteryPercent}%",
                                            style = MonoTextStyles.MetricMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Activity or First-Launch Empty State
            item {
                SectionHeader(
                    title = "Recent Activity",
                    actionLabel = if (state.transactions.isNotEmpty()) "Ledger" else null,
                    actionTestTag = "dashboard_view_ledger",
                    onAction = onOpenFinances,
                )
            }

            if (state.transactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.ReceiptLong,
                        title = "Welcome to Mathematics Zone Academy",
                        description = "Start by logging an income or expense entry, scanning your first receipt, or enrolling your students to track progress and tuition reminders.",
                        actionLabel = "Add First Transaction",
                        actionTestTag = "dashboard_empty_add_tx",
                        onAction = onAddTransaction,
                    )
                }
            } else {
                items(state.transactions.take(5), key = { "dash_tx_${it.id}" }) { tx ->
                    val isIncome = tx.type == TransactionType.INCOME
                    LedgerCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onInspectTransaction(tx) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (isIncome) ext.incomeContainer else ext.expenseContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (isIncome) ext.income else ext.expense,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${tx.category} • ${DateUtils.formatShortDate(tx.dateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = CurrencyFormatter.format(
                                    if (isIncome) tx.amount else -tx.amount,
                                    currency,
                                    showSign = isIncome,
                                ),
                                style = MonoTextStyles.MetricMedium,
                                color = if (isIncome) ext.income else ext.expense,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeroFlowBadge(
    label: String,
    amount: String,
    icon: ImageVector,
    iconTint: Color,
    textColor: Color,
    subtextColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp),
                )
            }
            Spacer(modifier = Modifier.width(9.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtextColor,
                )
                Text(
                    text = amount,
                    style = MonoTextStyles.MetricSmall,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = container,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = content,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun CashFlowSectionCard(
    state: AcademyUiState,
    currencyCode: String,
    modifier: Modifier = Modifier,
) {
    LedgerCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "6-Month Cash Flow",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Monthly income vs. academy expenses",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        CashFlowBarChart(
            points = state.monthlyCashFlow,
            currencyCode = currencyCode,
        )
    }
}

@Composable
private fun ExpenseBreakdownCard(
    state: AcademyUiState,
    currencyCode: String,
    modifier: Modifier = Modifier,
) {
    LedgerCard(modifier = modifier) {
        Text(
            text = "Expense Breakdown",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = state.dashboardPeriod.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (state.expenseSlices.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PieChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "No expenses logged in this period yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            CategoryDonutChart(
                slices = state.expenseSlices,
                totalExpense = state.periodExpense,
                currencyCode = currencyCode,
            )
        }
    }
}
