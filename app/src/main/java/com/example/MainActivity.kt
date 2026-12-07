package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AcademyDatabase
import com.example.data.AcademyRepository
import com.example.data.PlaceholderAiRepository
import com.example.data.StudentEntity
import com.example.data.ThemePreference
import com.example.data.TransactionEntity
import com.example.data.TuitionInvoiceEntity
import com.example.reminders.TuitionReminderManager
import com.example.ui.AcademyViewModel
import com.example.ui.AppTab
import com.example.ui.components.EmptyStateCard
import com.example.ui.screens.CreateInvoiceDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinancesScreen
import com.example.ui.screens.MarkPaidDialog
import com.example.ui.screens.ReceiptScannerSheet
import com.example.ui.screens.SendReminderSheet
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StudentDetailScreen
import com.example.ui.screens.StudentEditorDialog
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.TransactionDetailSheet
import com.example.ui.screens.TransactionEditorDialog
import com.example.ui.screens.TuitionScreen
import com.example.ui.theme.MathZoneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTab = tabFromIntent(intent)
        val appContext = applicationContext
        val database = AcademyDatabase.getInstance(appContext)
        val repository = AcademyRepository(database.academyDao())
        val aiRepository = PlaceholderAiRepository()
        val reminderManager = TuitionReminderManager(appContext)

        setContent {
            val vm: AcademyViewModel = viewModel(
                factory = AcademyViewModel.factory(repository, aiRepository, reminderManager)
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themePreference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                else -> isSystemInDarkTheme()
            }

            MathZoneTheme(darkTheme = darkTheme) {
                MathZoneApp(
                    viewModel = vm,
                    reminderManager = reminderManager,
                    initialTab = initialTab,
                )
            }
        }
    }

    private fun tabFromIntent(intent: Intent?): AppTab {
        return when (intent?.getStringExtra(TuitionReminderManager.EXTRA_OPEN_TAB)) {
            TuitionReminderManager.TAB_TUITION -> AppTab.TUITION
            else -> AppTab.DASHBOARD
        }
    }
}

private data class NavItemSpec(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
)

@Composable
private fun MathZoneApp(
    viewModel: AcademyViewModel,
    reminderManager: TuitionReminderManager,
    initialTab: AppTab,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTabName by rememberSaveable { mutableStateOf(initialTab.name) }
    val currentTab = remember(currentTabName) {
        AppTab.entries.firstOrNull { it.name == currentTabName } ?: AppTab.DASHBOARD
    }
    val setTab: (AppTab) -> Unit = { tab ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        currentTabName = tab.name
        if (tab != AppTab.STUDENTS) {
            viewModel.selectStudent(null)
        }
    }

    // Modal states
    var showScannerSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showNewTransactionDialog by remember { mutableStateOf(false) }
    var inspectingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showNewStudentDialog by remember { mutableStateOf(false) }
    var remindingInvoice by remember { mutableStateOf<TuitionInvoiceEntity?>(null) }
    var markingPaidInvoice by remember { mutableStateOf<TuitionInvoiceEntity?>(null) }
    var showCreateInvoiceDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.runReminderCheckNow()
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press from secondary tabs returns cleanly to Dashboard
    if (currentTab != AppTab.DASHBOARD && state.selectedStudentId == null) {
        BackHandler { setTab(AppTab.DASHBOARD) }
    }

    val overdueCount = state.overdueInvoices.size
    val navItems = listOf(
        NavItemSpec(AppTab.DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        NavItemSpec(AppTab.FINANCES, R.string.nav_finances, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        NavItemSpec(AppTab.STUDENTS, R.string.nav_students, Icons.Filled.School, Icons.Outlined.School),
        NavItemSpec(
            AppTab.TUITION,
            R.string.nav_tuition,
            Icons.Filled.NotificationsActive,
            Icons.Outlined.NotificationsActive,
            badgeCount = overdueCount,
        ),
    )

    val triggerReminderCheck: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.runReminderCheckNow()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val useListDetail = maxWidth >= 840.dp
            val isWideDashboard = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Spacer(modifier = Modifier.height(8.dp))
                            FloatingActionButton(
                                onClick = { showScannerSheet = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("rail_scan_fab"),
                            ) {
                                Icon(
                                    Icons.Filled.DocumentScanner,
                                    contentDescription = stringResource(R.string.action_scan_receipt),
                                )
                            }
                        },
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { setTab(item.tab) },
                                icon = { NavBadgeIcon(item, selected) },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag("nav_${item.tab.route}"),
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        if (!useRail && currentTab == AppTab.FINANCES) {
                            ExtendedFloatingActionButton(
                                onClick = { showScannerSheet = true },
                                icon = { Icon(Icons.Filled.DocumentScanner, contentDescription = null) },
                                text = { Text("Scan Receipt") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("finances_scan_fab"),
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail && !(currentTab == AppTab.STUDENTS && state.selectedStudentId != null)) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 2.dp,
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { setTab(item.tab) },
                                        icon = { NavBadgeIcon(item, selected) },
                                        label = { Text(stringResource(item.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag("nav_${item.tab.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            AppTab.DASHBOARD -> {
                                DashboardScreen(
                                    state = state,
                                    isWideLayout = isWideDashboard,
                                    onSelectPeriod = viewModel::setDashboardPeriod,
                                    onOpenSettings = { showSettingsSheet = true },
                                    onScanReceipt = { showScannerSheet = true },
                                    onAddTransaction = { showNewTransactionDialog = true },
                                    onAddStudent = { showNewStudentDialog = true },
                                    onOpenFinances = { setTab(AppTab.FINANCES) },
                                    onOpenStudents = { setTab(AppTab.STUDENTS) },
                                    onOpenTuition = { setTab(AppTab.TUITION) },
                                    onRemindInvoice = { remindingInvoice = it },
                                    onSelectStudent = { id ->
                                        currentTabName = AppTab.STUDENTS.name
                                        viewModel.selectStudent(id)
                                    },
                                    onInspectTransaction = { inspectingTransaction = it },
                                )
                            }

                            AppTab.FINANCES -> {
                                FinancesScreen(
                                    state = state,
                                    onSearchChange = viewModel::setFinanceSearch,
                                    onTypeFilterChange = viewModel::setFinanceTypeFilter,
                                    onCategoryFilterChange = viewModel::setFinanceCategoryFilter,
                                    onOpenScanner = { showScannerSheet = true },
                                    onAddTransaction = { showNewTransactionDialog = true },
                                    onInspectTransaction = { inspectingTransaction = it },
                                )
                            }

                            AppTab.STUDENTS -> {
                                val selectedSummary = state.studentSummaries.firstOrNull {
                                    it.student.id == state.selectedStudentId
                                }
                                if (useListDetail) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        StudentsScreen(
                                            state = state,
                                            onSearchChange = viewModel::setStudentSearch,
                                            onBatchFilterChange = viewModel::setStudentBatchFilter,
                                            onToggleShowArchived = viewModel::setShowArchivedStudents,
                                            onAddStudent = { showNewStudentDialog = true },
                                            onSelectStudent = viewModel::selectStudent,
                                            modifier = Modifier.weight(0.46f),
                                        )
                                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        if (selectedSummary != null) {
                                            StudentDetailPane(
                                                summary = selectedSummary,
                                                viewModel = viewModel,
                                                reminderManager = reminderManager,
                                                showBackButton = false,
                                                onEditStudent = { editingStudent = it },
                                                onRemindInvoice = { remindingInvoice = it },
                                                onMarkInvoicePaid = { markingPaidInvoice = it },
                                                modifier = Modifier.weight(0.54f),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.54f)
                                                    .fillMaxHeight()
                                                    .padding(32.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                EmptyStateCard(
                                                    icon = Icons.Outlined.School,
                                                    title = "Select a student",
                                                    description = "Choose a student from the roster to track math topic mastery, test scores, attendance, and tuition.",
                                                )
                                            }
                                        }
                                    }
                                } else if (selectedSummary != null) {
                                    StudentDetailPane(
                                        summary = selectedSummary,
                                        viewModel = viewModel,
                                        reminderManager = reminderManager,
                                        showBackButton = true,
                                        onEditStudent = { editingStudent = it },
                                        onRemindInvoice = { remindingInvoice = it },
                                        onMarkInvoicePaid = { markingPaidInvoice = it },
                                    )
                                } else {
                                    StudentsScreen(
                                        state = state,
                                        onSearchChange = viewModel::setStudentSearch,
                                        onBatchFilterChange = viewModel::setStudentBatchFilter,
                                        onToggleShowArchived = viewModel::setShowArchivedStudents,
                                        onAddStudent = { showNewStudentDialog = true },
                                        onSelectStudent = viewModel::selectStudent,
                                    )
                                }
                            }

                            AppTab.TUITION -> {
                                TuitionScreen(
                                    state = state,
                                    onShiftMonth = viewModel::shiftBillingMonth,
                                    onFilterChange = viewModel::setTuitionFilter,
                                    onGenerateInvoices = viewModel::generateMonthlyInvoicesForSelectedMonth,
                                    onCreateManualInvoice = { showCreateInvoiceDialog = true },
                                    onRunReminderCheckNow = triggerReminderCheck,
                                    onOpenSettings = { showSettingsSheet = true },
                                    onSendReminder = { remindingInvoice = it },
                                    onMarkPaid = { markingPaidInvoice = it },
                                    onReopenInvoice = viewModel::reopenInvoice,
                                    onDeleteInvoice = { viewModel.deleteInvoice(it.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Modal Sheets & Dialogs ---
    if (showScannerSheet) {
        ReceiptScannerSheet(
            scanState = state.scanState,
            currencyCode = state.settings.currencyCode,
            isLiveAiEnabled = state.isLiveAiEnabled,
            onImageSelected = { uri -> viewModel.scanReceiptFromUri(context, uri) },
            onRetryScan = viewModel::retryScan,
            onSaveScannedTransaction = { type, title, merchant, amount, tax, cat, method, dateMillis, notes, lineItems, path ->
                viewModel.saveTransaction(
                    type = type,
                    title = title,
                    merchant = merchant,
                    amount = amount,
                    taxAmount = tax,
                    category = cat,
                    paymentMethod = method,
                    dateMillis = dateMillis,
                    notes = notes,
                    lineItems = lineItems,
                    localReceiptPath = path,
                    scannedWithAi = true,
                )
                viewModel.clearScanState(deleteUnusedImage = false)
                showScannerSheet = false
            },
            onDismiss = { deleteUnused ->
                viewModel.clearScanState(deleteUnusedImage = deleteUnused)
                showScannerSheet = false
            },
        )
    }

    if (showNewTransactionDialog || editingTransaction != null) {
        val current = editingTransaction
        TransactionEditorDialog(
            initial = current,
            currencyCode = state.settings.currencyCode,
            onDismiss = {
                showNewTransactionDialog = false
                editingTransaction = null
            },
            onSave = { id, type, title, merchant, amount, tax, cat, method, dateMillis, notes ->
                viewModel.saveTransaction(
                    id = id,
                    type = type,
                    title = title,
                    merchant = merchant,
                    amount = amount,
                    taxAmount = tax,
                    category = cat,
                    paymentMethod = method,
                    dateMillis = dateMillis,
                    notes = notes,
                    lineItems = current?.lineItems().orEmpty(),
                    localReceiptPath = current?.localReceiptPath,
                    scannedWithAi = current?.scannedWithAi ?: false,
                    linkedInvoiceId = current?.linkedInvoiceId,
                )
                showNewTransactionDialog = false
                editingTransaction = null
            },
        )
    }

    inspectingTransaction?.let { tx ->
        val fresh = state.transactions.firstOrNull { it.id == tx.id } ?: tx
        TransactionDetailSheet(
            tx = fresh,
            currencyCode = state.settings.currencyCode,
            onEdit = {
                inspectingTransaction = null
                editingTransaction = fresh
            },
            onDelete = {
                viewModel.deleteTransaction(fresh)
                inspectingTransaction = null
            },
            onDismiss = { inspectingTransaction = null },
        )
    }

    if (showNewStudentDialog || editingStudent != null) {
        StudentEditorDialog(
            initial = editingStudent,
            currencyCode = state.settings.currencyCode,
            onDismiss = {
                showNewStudentDialog = false
                editingStudent = null
            },
            onSave = { student ->
                viewModel.saveStudent(student)
                showNewStudentDialog = false
                editingStudent = null
            },
        )
    }

    remindingInvoice?.let { inv ->
        SendReminderSheet(
            invoice = inv,
            settings = state.settings,
            onShare = { msg, subject ->
                if (reminderManager.shareMessage(msg, subject)) {
                    viewModel.recordReminderDispatched(inv.id, "Shared")
                } else {
                    viewModel.emitMessage("No sharing app found on this device.")
                }
                remindingInvoice = null
            },
            onSms = { phone, msg ->
                if (reminderManager.openSms(phone, msg)) {
                    viewModel.recordReminderDispatched(inv.id, "SMS")
                } else {
                    viewModel.emitMessage("No SMS app available. Copied instead.")
                    reminderManager.copyToClipboard("Tuition Reminder", msg)
                }
                remindingInvoice = null
            },
            onEmail = { email, subject, msg ->
                if (reminderManager.openEmail(email, subject, msg)) {
                    viewModel.recordReminderDispatched(inv.id, "Email")
                } else {
                    viewModel.emitMessage("No email app available. Copied instead.")
                    reminderManager.copyToClipboard("Tuition Reminder", msg)
                }
                remindingInvoice = null
            },
            onCopy = { msg ->
                reminderManager.copyToClipboard("Tuition Reminder", msg)
                viewModel.recordReminderDispatched(inv.id, "Copied")
                remindingInvoice = null
            },
            onDismiss = { remindingInvoice = null },
        )
    }

    markingPaidInvoice?.let { inv ->
        MarkPaidDialog(
            invoice = inv,
            currencyCode = state.settings.currencyCode,
            onDismiss = { markingPaidInvoice = null },
            onConfirm = { method, recordIncome ->
                viewModel.markInvoicePaid(inv, method, recordIncome)
                markingPaidInvoice = null
            },
        )
    }

    if (showCreateInvoiceDialog) {
        CreateInvoiceDialog(
            students = state.students,
            billingMonth = state.selectedBillingMonth,
            currencyCode = state.settings.currencyCode,
            onDismiss = { showCreateInvoiceDialog = false },
            onCreate = { student, amount, dueMillis ->
                viewModel.createManualInvoice(student, state.selectedBillingMonth, amount, dueMillis)
                showCreateInvoiceDialog = false
            },
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = state.settings,
            isLiveAiEnabled = state.isLiveAiEnabled,
            onSave = { updated ->
                viewModel.saveSettings(updated)
                showSettingsSheet = false
            },
            onDismiss = { showSettingsSheet = false },
        )
    }
}

@Composable
private fun StudentDetailPane(
    summary: com.example.ui.StudentSummary,
    viewModel: AcademyViewModel,
    reminderManager: TuitionReminderManager,
    showBackButton: Boolean,
    onEditStudent: (StudentEntity) -> Unit,
    onRemindInvoice: (TuitionInvoiceEntity) -> Unit,
    onMarkInvoicePaid: (TuitionInvoiceEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sid = summary.student.id
    val sAssessments = remember(state.assessments, sid) {
        state.assessments.filter { it.studentId == sid }
    }
    val sAttendance = remember(state.attendance, sid) {
        state.attendance.filter { it.studentId == sid }
    }
    val sInvoices = remember(state.invoices, sid) {
        state.invoices.filter { it.studentId == sid }.sortedByDescending { it.dueDateMillis }
    }

    StudentDetailScreen(
        summary = summary,
        assessments = sAssessments,
        attendance = sAttendance,
        invoices = sInvoices,
        currencyCode = state.settings.currencyCode,
        leadDays = state.settings.reminderLeadDays,
        showBackButton = showBackButton,
        onBack = { viewModel.selectStudent(null) },
        onEditStudent = onEditStudent,
        onToggleArchive = viewModel::toggleStudentActive,
        onDeleteStudent = viewModel::deleteStudent,
        onSaveMastery = viewModel::updateTopicMastery,
        onAddAssessment = { id, title, topic, score, max, remarks ->
            viewModel.addAssessment(id, title, topic, score, max, System.currentTimeMillis(), remarks)
        },
        onDeleteAssessment = viewModel::deleteAssessment,
        onLogAttendance = { id, status, note ->
            viewModel.logAttendance(id, status, System.currentTimeMillis(), note)
        },
        onDeleteAttendance = viewModel::deleteAttendance,
        onRemindInvoice = onRemindInvoice,
        onMarkInvoicePaid = onMarkInvoicePaid,
        onSmsGuardian = { phone ->
            if (!reminderManager.openSms(phone, "Hello from ${state.settings.academyName}, ")) {
                viewModel.emitMessage("No SMS app available on this device.")
            }
        },
        onEmailGuardian = { email ->
            if (!reminderManager.openEmail(email, "${state.settings.academyName} — Student Update", "")) {
                viewModel.emitMessage("No email app available on this device.")
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun NavBadgeIcon(item: NavItemSpec, selected: Boolean) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    val desc = stringResource(item.labelRes)
    if (item.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.error) {
                    Text(if (item.badgeCount > 9) "9+" else item.badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = desc)
        }
    } else {
        Icon(imageVector = icon, contentDescription = desc)
    }
}
