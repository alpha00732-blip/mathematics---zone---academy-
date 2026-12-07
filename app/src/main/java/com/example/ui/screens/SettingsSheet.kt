package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AcademyDefaults
import com.example.data.AcademySettingsEntity
import com.example.data.ThemePreference
import com.example.ui.components.ClearImeOnDispose
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.LedgerCard
import com.example.util.DateUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: AcademySettingsEntity,
    isLiveAiEnabled: Boolean,
    onSave: (AcademySettingsEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var academyName by remember(settings) { mutableStateOf(settings.academyName) }
    var currencyCode by remember(settings) { mutableStateOf(settings.currencyCode) }
    var themePref by remember(settings) { mutableStateOf(settings.themePreference) }
    var remindersEnabled by remember(settings) { mutableStateOf(settings.remindersEnabled) }
    var leadDays by remember(settings) { mutableIntStateOf(settings.reminderLeadDays) }
    var reminderHour by remember(settings) { mutableIntStateOf(settings.reminderHour) }
    var reminderTemplate by remember(settings) { mutableStateOf(settings.reminderTemplate) }
    var currencyExpanded by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        remindersEnabled = granted
    }

    val selectedCurrencyLabel = AcademyDefaults.supportedCurrencies
        .firstOrNull { it.code == currencyCode }?.label ?: currencyCode

    val placeholders = listOf("{guardian}", "{student}", "{amount}", "{due_date}", "{month}", "{academy}")

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissSafely: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = dismissSafely,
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Academy Settings", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = dismissSafely) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            OutlinedTextField(
                value = academyName,
                onValueChange = { academyName = it },
                label = { Text("Academy Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("settings_academy_name"),
            )

            ExposedDropdownMenuBox(
                expanded = currencyExpanded,
                onExpandedChange = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    currencyExpanded = it
                },
            ) {
                OutlinedTextField(
                    value = selectedCurrencyLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Currency") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(currencyExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("settings_currency"),
                    singleLine = true,
                )
                ExposedDropdownMenu(
                    expanded = currencyExpanded,
                    onDismissRequest = { currencyExpanded = false },
                ) {
                    AcademyDefaults.supportedCurrencies.forEach { option ->
                        DropdownMenuItem(
                            text = { Text("${option.symbol.trim()} — ${option.label}") },
                            onClick = {
                                currencyCode = option.code
                                currencyExpanded = false
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemePreference.SYSTEM to "System",
                        ThemePreference.LIGHT to "Light",
                        ThemePreference.DARK to "Dark",
                    ).forEach { (pref, label) ->
                        FilterChip(
                            selected = themePref == pref,
                            onClick = { themePref = pref },
                            label = { Text(label) },
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Tuition Reminder Alerts", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Notify when fees are upcoming or overdue",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                remindersEnabled = true
                            } else {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            remindersEnabled = wantEnable
                        }
                    },
                    modifier = Modifier.testTag("settings_reminders_switch"),
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Remind before due date", style = MaterialTheme.typography.bodyMedium)
                    Text("$leadDays day(s)", style = MaterialTheme.typography.titleSmall)
                }
                Slider(
                    value = leadDays.toFloat(),
                    onValueChange = { leadDays = it.roundToInt().coerceIn(1, 10) },
                    valueRange = 1f..10f,
                    steps = 8,
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Daily alert time", style = MaterialTheme.typography.bodyMedium)
                    Text(DateUtils.formatTime(reminderHour, 0), style = MaterialTheme.typography.titleSmall)
                }
                Slider(
                    value = reminderHour.toFloat(),
                    onValueChange = { reminderHour = it.roundToInt().coerceIn(7, 21) },
                    valueRange = 7f..21f,
                    steps = 13,
                )
            }

            OutlinedTextField(
                value = reminderTemplate,
                onValueChange = { reminderTemplate = it },
                label = { Text("Reminder Message Template") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                placeholders.forEach { token ->
                    AssistChip(
                        onClick = {
                            reminderTemplate = if (reminderTemplate.endsWith(" ") || reminderTemplate.isEmpty()) {
                                "$reminderTemplate$token"
                            } else {
                                "$reminderTemplate $token"
                            }
                        },
                        label = { Text(token, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            HorizontalDivider()

            if (!isLiveAiEnabled) {
                FirebaseAiNoticeBanner()
            }

            LedgerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.local_storage_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onSave(
                        settings.copy(
                            academyName = academyName,
                            currencyCode = currencyCode,
                            themePreference = themePref,
                            remindersEnabled = remindersEnabled,
                            reminderLeadDays = leadDays,
                            reminderHour = reminderHour,
                            reminderMinute = 0,
                            reminderTemplate = reminderTemplate.ifBlank { AcademyDefaults.DEFAULT_REMINDER_TEMPLATE },
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_save_button"),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Settings")
            }
        }
    }
}
