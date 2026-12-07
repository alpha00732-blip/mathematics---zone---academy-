package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AcademyDefaults
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.AcademyUiState
import com.example.ui.FinanceTypeFilter
import com.example.ui.components.ClearImeOnDispose
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MathZoneColors
import com.example.ui.theme.MonoTextStyles
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import java.io.File
import java.util.Locale

@Composable
fun FinancesScreen(
    state: AcademyUiState,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (FinanceTypeFilter) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onOpenScanner: () -> Unit,
    onAddTransaction: () -> Unit,
    onInspectTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = MathZoneColors.extended
    val currency = state.settings.currencyCode
    val filteredIncome = state.filteredTransactions
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amount }
    val filteredExpense = state.filteredTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amount }

    val availableCategories = remember(state.transactions, state.financeTypeFilter) {
        state.transactions
            .filter { tx ->
                when (state.financeTypeFilter) {
                    FinanceTypeFilter.ALL -> true
                    FinanceTypeFilter.INCOME -> tx.type == TransactionType.INCOME
                    FinanceTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
                }
            }
            .map { it.category }
            .distinct()
            .sorted()
    }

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
                            text = "Income & Expenses",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${state.transactions.size} ledger entries saved locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddTransaction,
                        modifier = Modifier.testTag("finances_add_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            // Receipt Scanner Callout Card
            item {
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("finances_scanner_card"),
                    onClick = onOpenScanner,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_scanner_card_1796646095804),
                            contentDescription = stringResource(R.string.cd_scanner_illustration),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 88.dp, height = 68.dp)
                                .clip(MaterialTheme.shapes.small),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Scan a Receipt",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!state.isLiveAiEnabled) {
                                    StatusPill(
                                        text = "Sample AI",
                                        containerColor = ext.warningContainer,
                                        contentColor = ext.warning,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Capture or choose a photo to attach and pre-fill merchant, tax, and line items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = stringResource(R.string.action_scan_receipt),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Summary Strip for current filters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LedgerCard(
                        modifier = Modifier.weight(1f),
                        containerColor = ext.incomeContainer.copy(alpha = 0.5f),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = "INFLOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.income,
                        )
                        Text(
                            text = CurrencyFormatter.format(filteredIncome, currency),
                            style = MonoTextStyles.MetricMedium,
                            color = ext.income,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    LedgerCard(
                        modifier = Modifier.weight(1f),
                        containerColor = ext.expenseContainer.copy(alpha = 0.5f),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = "OUTFLOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.expense,
                        )
                        Text(
                            text = CurrencyFormatter.format(filteredExpense, currency),
                            style = MonoTextStyles.MetricMedium,
                            color = ext.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Search & Filter Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.financeSearch,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search title, merchant, category...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.financeSearch.isNotEmpty()) {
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
                            .testTag("finances_search_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FinanceTypeFilter.entries) { filter ->
                            FilterChip(
                                selected = state.financeTypeFilter == filter,
                                onClick = { onTypeFilterChange(filter) },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("fin_type_${filter.name.lowercase()}"),
                            )
                        }
                        if (availableCategories.isNotEmpty()) {
                            items(availableCategories) { cat ->
                                FilterChip(
                                    selected = state.financeCategoryFilter == cat,
                                    onClick = {
                                        onCategoryFilterChange(if (state.financeCategoryFilter == cat) null else cat)
                                    },
                                    label = { Text(cat) },
                                )
                            }
                        }
                    }
                }
            }

            if (state.filteredTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = if (state.transactions.isEmpty()) "No transactions yet" else "No matching transactions",
                        description = if (state.transactions.isEmpty()) {
                            "Record academy income and expenses manually, or tap Scan a Receipt to pre-fill an entry."
                        } else {
                            "Try clearing your search or category filter."
                        },
                        actionLabel = if (state.transactions.isEmpty()) "Add Transaction" else "Reset Filters",
                        actionTestTag = "finances_empty_action",
                        onAction = {
                            if (state.transactions.isEmpty()) {
                                onAddTransaction()
                            } else {
                                onSearchChange("")
                                onTypeFilterChange(FinanceTypeFilter.ALL)
                            }
                        },
                    )
                }
            } else {
                items(state.filteredTransactions, key = { it.id }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        currencyCode = currency,
                        onClick = { onInspectTransaction(tx) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    currencyCode: String,
    onClick: () -> Unit,
) {
    val ext = MathZoneColors.extended
    val isIncome = tx.type == TransactionType.INCOME
    LedgerCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_row_${tx.id}"),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!tx.localReceiptPath.isNullOrBlank() && File(tx.localReceiptPath).exists()) {
                AsyncImage(
                    model = File(tx.localReceiptPath),
                    contentDescription = stringResource(R.string.cd_receipt_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isIncome) ext.incomeContainer else ext.expenseContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = if (isIncome) ext.income else ext.expense,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(tx.category)
                        if (tx.merchant.isNotBlank() && tx.merchant != tx.title) {
                            append(" • ")
                            append(tx.merchant)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${DateUtils.formatDate(tx.dateMillis)} • ${tx.paymentMethod}",
                        style = MonoTextStyles.AxisLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (tx.scannedWithAi) {
                        StatusPill(
                            text = "Scanned",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = Icons.Outlined.AutoAwesome,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = CurrencyFormatter.format(
                    if (isIncome) tx.amount else -tx.amount,
                    currencyCode,
                    showSign = isIncome,
                ),
                style = MonoTextStyles.MetricMedium,
                color = if (isIncome) ext.income else ext.expense,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorDialog(
    initial: TransactionEntity?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        type: String,
        title: String,
        merchant: String,
        amount: Double,
        taxAmount: Double,
        category: String,
        paymentMethod: String,
        dateMillis: Long,
        notes: String,
    ) -> Unit,
) {
    var type by remember { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var merchant by remember { mutableStateOf(initial?.merchant ?: "") }
    var amountText by remember {
        mutableStateOf(initial?.let { String.format(Locale.US, "%.2f", it.amount) } ?: "")
    }
    var taxText by remember {
        mutableStateOf(
            initial?.takeIf { it.taxAmount > 0.0 }?.let { String.format(Locale.US, "%.2f", it.taxAmount) } ?: ""
        )
    }
    val categories = if (type == TransactionType.INCOME) {
        AcademyDefaults.incomeCategories
    } else {
        AcademyDefaults.expenseCategories
    }
    var category by remember { mutableStateOf(initial?.category ?: categories.first()) }
    var paymentMethod by remember { mutableStateOf(initial?.paymentMethod ?: AcademyDefaults.paymentMethods.first()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var catExpanded by remember { mutableStateOf(false) }
    var payExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(type) {
        if (category !in categories) category = categories.first()
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissSafely: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = dismissSafely,
        title = {
            Text(
                text = if (initial == null) "New Transaction" else "Edit Transaction",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        label = { Text("Income") },
                        modifier = Modifier.testTag("tx_editor_income_chip"),
                    )
                    FilterChip(
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        label = { Text("Expense") },
                        modifier = Modifier.testTag("tx_editor_expense_chip"),
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    placeholder = { Text(if (type == TransactionType.INCOME) "e.g., SAT Prep Workshop" else "e.g., Whiteboard Markers") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_editor_title"),
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text(if (type == TransactionType.INCOME) "Payer / Source" else "Merchant / Vendor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (${CurrencyFormatter.symbolFor(currencyCode).trim()}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f).testTag("tx_editor_amount"),
                    )
                    OutlinedTextField(
                        value = taxText,
                        onValueChange = { taxText = it },
                        label = { Text("Tax") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        catExpanded = it
                    },
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        singleLine = true,
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false },
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                },
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = payExpanded,
                    onExpandedChange = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        payExpanded = it
                    },
                ) {
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Method") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(payExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        singleLine = true,
                    )
                    ExposedDropdownMenu(
                        expanded = payExpanded,
                        onDismissRequest = { payExpanded = false },
                    ) {
                        AcademyDefaults.paymentMethods.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = {
                                    paymentMethod = m
                                    payExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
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
                    onSave(
                        initial?.id ?: 0L,
                        type,
                        title,
                        merchant,
                        parsedAmount,
                        taxText.toDoubleOrNull() ?: 0.0,
                        category,
                        paymentMethod,
                        initial?.dateMillis ?: System.currentTimeMillis(),
                        notes,
                    )
                },
                enabled = title.isNotBlank() && parsedAmount > 0.0,
                modifier = Modifier.testTag("tx_editor_save"),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    tx: TransactionEntity,
    currencyCode: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = MathZoneColors.extended
    val isIncome = tx.type == TransactionType.INCOME
    val lineItems = remember(tx) { tx.lineItems() }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = if (isIncome) "INCOME" else "EXPENSE",
                    containerColor = if (isIncome) ext.incomeContainer else ext.expenseContainer,
                    contentColor = if (isIncome) ext.income else ext.expense,
                )
                Text(
                    text = DateUtils.formatDate(tx.dateMillis),
                    style = MonoTextStyles.AxisLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = tx.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = CurrencyFormatter.format(if (isIncome) tx.amount else -tx.amount, currencyCode, showSign = isIncome),
                style = MonoTextStyles.HeroAmount,
                color = if (isIncome) ext.income else ext.expense,
            )

            HorizontalDivider()

            DetailPair("Category", tx.category)
            if (tx.merchant.isNotBlank()) DetailPair(if (isIncome) "Payer" else "Merchant", tx.merchant)
            DetailPair("Payment Method", tx.paymentMethod)
            if (tx.taxAmount > 0.0) {
                DetailPair("Tax Included", CurrencyFormatter.format(tx.taxAmount, currencyCode))
            }
            if (tx.notes.isNotBlank()) {
                DetailPair("Notes", tx.notes)
            }

            if (lineItems.isNotEmpty()) {
                HorizontalDivider()
                Text("Receipt Line Items", style = MaterialTheme.typography.titleSmall)
                lineItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (item.quantity > 1) "${item.quantity}x ${item.description}" else item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = CurrencyFormatter.format(item.amount, currencyCode),
                            style = MonoTextStyles.MetricSmall,
                        )
                    }
                }
            }

            if (!tx.localReceiptPath.isNullOrBlank() && File(tx.localReceiptPath).exists()) {
                HorizontalDivider()
                Text("Attached Receipt Photo", style = MaterialTheme.typography.titleSmall)
                AsyncImage(
                    model = File(tx.localReceiptPath),
                    contentDescription = stringResource(R.string.cd_receipt_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.weight(1f).testTag("tx_detail_delete"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete")
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1.2f).testTag("tx_detail_edit"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Transaction?") },
            text = { Text("This will permanently remove \"${tx.title}\" from your local academy ledger.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DetailPair(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 110.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
