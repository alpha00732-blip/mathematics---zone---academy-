package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AcademyDefaults
import com.example.data.ReceiptLineItem
import com.example.data.TransactionType
import com.example.ui.ReceiptScanUiState
import com.example.ui.components.ClearImeOnDispose
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.MathZoneColors
import com.example.ui.theme.MonoTextStyles
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.ReceiptImageHelper
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScannerSheet(
    scanState: ReceiptScanUiState,
    currencyCode: String,
    isLiveAiEnabled: Boolean,
    onImageSelected: (Uri) -> Unit,
    onRetryScan: () -> Unit,
    onSaveScannedTransaction: (
        type: String,
        title: String,
        merchant: String,
        amount: Double,
        taxAmount: Double,
        category: String,
        paymentMethod: String,
        dateMillis: Long,
        notes: String,
        lineItems: List<ReceiptLineItem>,
        localReceiptPath: String,
    ) -> Unit,
    onDismiss: (deleteUnusedImage: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            permissionDeniedNote = false
            onImageSelected(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onImageSelected(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            val (uri, _) = ReceiptImageHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            permissionDeniedNote = true
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissSafely: (Boolean) -> Unit = { deleteUnused ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss(deleteUnused)
    }

    ModalBottomSheet(
        onDismissRequest = { dismissSafely(true) },
        sheetState = sheetState,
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Automated Receipt Scanner",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Snap or pick a receipt to extract and review fields",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { dismissSafely(true) },
                    modifier = Modifier.testTag("scanner_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            }

            if (!isLiveAiEnabled) {
                FirebaseAiNoticeBanner()
            }

            when (scanState) {
                ReceiptScanUiState.Idle -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_scanner_card_1796646095804),
                        contentDescription = stringResource(R.string.cd_scanner_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(MaterialTheme.shapes.medium),
                    )

                    if (permissionDeniedNote) {
                        Text(
                            text = "Camera permission was denied. You can still choose a receipt photo from your gallery below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    val (uri, _) = ReceiptImageHelper.createCameraCaptureUri(context)
                                    pendingCameraUri = uri
                                    takePictureLauncher.launch(uri)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("scanner_take_photo_button"),
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Take Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("scanner_pick_gallery_button"),
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gallery")
                        }
                    }
                }

                is ReceiptScanUiState.Scanning -> {
                    ScanningPreviewBox(localImagePath = scanState.localImagePath)
                    Text(
                        text = if (isLiveAiEnabled) "Analyzing receipt with Gemini..." else "Preparing editable sample receipt extraction...",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }

                is ReceiptScanUiState.Error -> {
                    Text(
                        text = scanState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (scanState.localImagePath != null) {
                            Button(onClick = onRetryScan) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Text("Pick Another")
                        }
                    }
                }

                is ReceiptScanUiState.Review -> {
                    val res = scanState.result
                    var txType by remember(res) { mutableStateOf(res.transactionType) }
                    var title by remember(res) { mutableStateOf(res.title) }
                    var merchant by remember(res) { mutableStateOf(res.merchant) }
                    var amountText by remember(res) { mutableStateOf(String.format(Locale.US, "%.2f", res.amount)) }
                    var taxText by remember(res) { mutableStateOf(String.format(Locale.US, "%.2f", res.taxAmount)) }
                    var category by remember(res) { mutableStateOf(res.category) }
                    var paymentMethod by remember(res) { mutableStateOf(res.paymentMethod) }
                    var notes by remember(res) { mutableStateOf(res.notes) }
                    var dateMillis by remember(res) { mutableStateOf(res.dateMillis) }
                    var catExpanded by remember { mutableStateOf(false) }
                    var payExpanded by remember { mutableStateOf(false) }
                    val lineItems = remember(res) { mutableStateListOf<ReceiptLineItem>().apply { addAll(res.lineItems) } }

                    val categories = if (txType == TransactionType.INCOME) {
                        AcademyDefaults.incomeCategories
                    } else {
                        AcademyDefaults.expenseCategories
                    }
                    LaunchedEffect(txType) {
                        if (category !in categories) category = categories.first()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = File(scanState.localImagePath),
                            contentDescription = stringResource(R.string.cd_receipt_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (res.isPlaceholder) {
                                StatusPill(
                                    text = stringResource(R.string.ai_sample_badge),
                                    containerColor = MathZoneColors.extended.warningContainer,
                                    contentColor = MathZoneColors.extended.warning,
                                )
                            } else {
                                StatusPill(
                                    text = "Extracted with Gemini",
                                    containerColor = MathZoneColors.extended.incomeContainer,
                                    contentColor = MathZoneColors.extended.income,
                                )
                            }
                            Text(
                                text = "Review & edit any field before saving to ledger.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Date: ${DateUtils.formatDate(dateMillis)}",
                                style = MonoTextStyles.AxisLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = txType == TransactionType.EXPENSE,
                            onClick = { txType = TransactionType.EXPENSE },
                            label = { Text("Expense") },
                        )
                        FilterChip(
                            selected = txType == TransactionType.INCOME,
                            onClick = { txType = TransactionType.INCOME },
                            label = { Text("Income") },
                        )
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("scan_review_title"),
                    )
                    OutlinedTextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        label = { Text("Merchant / Vendor") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("Total (${CurrencyFormatter.symbolFor(currencyCode).trim()})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("scan_review_amount"),
                        )
                        OutlinedTextField(
                            value = taxText,
                            onValueChange = { taxText = it },
                            label = { Text("Tax") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = catExpanded,
                            onExpandedChange = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                catExpanded = it
                            },
                            modifier = Modifier.weight(1.2f),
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
                            modifier = Modifier.weight(1f),
                        ) {
                            OutlinedTextField(
                                value = paymentMethod,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Method") },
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
                                AcademyDefaults.paymentMethods.forEach { method ->
                                    DropdownMenuItem(
                                        text = { Text(method) },
                                        onClick = {
                                            paymentMethod = method
                                            payExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Editable Line Items
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Line Items (${lineItems.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        TextButton(
                            onClick = {
                                lineItems.add(ReceiptLineItem("Item ${lineItems.size + 1}", 1, 0.0))
                            }
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }
                    lineItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = item.description,
                                onValueChange = { lineItems[idx] = item.copy(description = it) },
                                label = { Text("Description") },
                                singleLine = true,
                                modifier = Modifier.weight(1.5f),
                            )
                            OutlinedTextField(
                                value = if (item.amount == 0.0) "" else String.format(Locale.US, "%.2f", item.amount),
                                onValueChange = { txt ->
                                    lineItems[idx] = item.copy(amount = txt.toDoubleOrNull() ?: 0.0)
                                },
                                label = { Text("Amt") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(0.75f),
                            )
                            IconButton(onClick = { lineItems.removeAt(idx) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove line item",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Rescan")
                        }
                        val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
                        Button(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onSaveScannedTransaction(
                                    txType,
                                    title,
                                    merchant,
                                    parsedAmount,
                                    taxText.toDoubleOrNull() ?: 0.0,
                                    category,
                                    paymentMethod,
                                    dateMillis,
                                    notes,
                                    lineItems.filter { it.description.isNotBlank() },
                                    scanState.localImagePath,
                                )
                            },
                            enabled = title.isNotBlank() && parsedAmount > 0.0,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("scan_save_transaction_button"),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Transaction")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanningPreviewBox(localImagePath: String) {
    val transition = rememberInfiniteTransition(label = "scan_beam")
    val beamY by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "beam_y",
    )
    val beamColor = MathZoneColors.extended.heroAccent
    val frameColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        AsyncImage(
            model = File(localImagePath),
            contentDescription = stringResource(R.string.cd_receipt_photo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val y = size.height * beamY
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        beamColor.copy(alpha = 0f),
                        beamColor.copy(alpha = 0.35f),
                        beamColor.copy(alpha = 0f),
                    ),
                    startY = (y - 40f).coerceAtLeast(0f),
                    endY = (y + 40f).coerceAtMost(size.height),
                ),
            )
            drawLine(
                color = beamColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 5f,
            )
            val corner = 32f
            val stroke = 7f
            // Viewfinder corners
            drawLine(frameColor, Offset(12f, 12f), Offset(12f + corner, 12f), stroke)
            drawLine(frameColor, Offset(12f, 12f), Offset(12f, 12f + corner), stroke)
            drawLine(frameColor, Offset(size.width - 12f, 12f), Offset(size.width - 12f - corner, 12f), stroke)
            drawLine(frameColor, Offset(size.width - 12f, 12f), Offset(size.width - 12f, 12f + corner), stroke)
            drawLine(frameColor, Offset(12f, size.height - 12f), Offset(12f + corner, size.height - 12f), stroke)
            drawLine(frameColor, Offset(12f, size.height - 12f), Offset(12f, size.height - 12f - corner), stroke)
            drawLine(frameColor, Offset(size.width - 12f, size.height - 12f), Offset(size.width - 12f - corner, size.height - 12f), stroke)
            drawLine(frameColor, Offset(size.width - 12f, size.height - 12f), Offset(size.width - 12f, size.height - 12f - corner), stroke)
        }
    }
}
