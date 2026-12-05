@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.autopulse.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.domain.ReminderEngine
import com.autopulse.app.core.domain.ReminderStatus
import com.autopulse.app.core.domain.ReminderUrgency
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.Reminder
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.components.ScreenTitle
import com.autopulse.app.ui.components.StatusPill
import com.autopulse.app.ui.label
import com.autopulse.app.ui.theme.PulseTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ServiceScreen(
    vm: AutoPulseViewModel,
    onEditReminder: (Long) -> Unit,
    onAddExpense: () -> Unit,
) {
    val vehicle by vm.activeVehicle.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val dashboard by vm.dashboard.collectAsStateWithLifecycle()
    val c = PulseTheme.colors
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }

    var completing by remember { mutableStateOf<ReminderStatus?>(null) }
    val v = vehicle

    val statuses = remember(reminders, dashboard.latestOdometer) {
        reminders.map { ReminderEngine.evaluate(it, dashboard.latestOdometer, today, zone) }
            .sortedBy { it.urgency.ordinal }
    }

    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    ScreenTitle(stringResource(R.string.service_title), modifier = Modifier.weight(1f))
                    if (v != null) {
                        TextButton(onClick = onAddExpense) {
                            Text("+ ${stringResource(R.string.btn_add_expense)}")
                        }
                    }
                }
            }

            if (v == null || statuses.isEmpty()) {
                item(key = "empty") {
                    PulseCard {
                        Text(stringResource(R.string.no_data), color = c.textSecondary)
                        if (v != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Quick presets:",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textSecondary,
                            )
                            Spacer(Modifier.height(6.dp))
                            val baseOdo = dashboard.latestOdometer ?: 0
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuggestionChip(
                                    onClick = {
                                        vm.saveReminder(
                                            Reminder(
                                                vehicleId = v.id,
                                                title = "Oil & Filters",
                                                category = ExpenseCategory.MAINTENANCE,
                                                intervalKm = 10_000,
                                                intervalMonths = 12,
                                                nextDueOdometer = if (baseOdo > 0) baseOdo + 10_000 else null,
                                                nextDueDate = today.plusMonths(12).atStartOfDay(zone).toInstant().toEpochMilli(),
                                            ),
                                            onDone = {},
                                        )
                                    },
                                    label = { Text("Oil · 10k km") },
                                )
                                SuggestionChip(
                                    onClick = {
                                        vm.saveReminder(
                                            Reminder(
                                                vehicleId = v.id,
                                                title = "LPG Filters / TO ГБО",
                                                category = ExpenseCategory.LPG_SERVICE,
                                                intervalKm = 10_000,
                                                intervalMonths = 12,
                                                nextDueOdometer = if (baseOdo > 0) baseOdo + 10_000 else null,
                                                nextDueDate = today.plusMonths(12).atStartOfDay(zone).toInstant().toEpochMilli(),
                                            ),
                                            onDone = {},
                                        )
                                    },
                                    label = { Text("LPG · 10k km") },
                                )
                                SuggestionChip(
                                    onClick = {
                                        vm.saveReminder(
                                            Reminder(
                                                vehicleId = v.id,
                                                title = "Insurance",
                                                category = ExpenseCategory.INSURANCE,
                                                intervalMonths = 12,
                                                nextDueDate = today.plusMonths(12).atStartOfDay(zone).toInstant().toEpochMilli(),
                                            ),
                                            onDone = {},
                                        )
                                    },
                                    label = { Text("Insurance · 12m") },
                                )
                            }
                        }
                    }
                }
            } else {
                items(statuses, key = { it.reminder.id }) { st ->
                    val statusColor = when (st.urgency) {
                        ReminderUrgency.OVERDUE -> c.danger
                        ReminderUrgency.DUE_SOON -> c.warning
                        ReminderUrgency.OK -> c.success
                        ReminderUrgency.DISABLED -> c.textSecondary
                    }
                    val statusLabel = when (st.urgency) {
                        ReminderUrgency.OVERDUE -> stringResource(R.string.status_overdue)
                        ReminderUrgency.DUE_SOON -> stringResource(R.string.status_due_soon)
                        ReminderUrgency.OK -> stringResource(R.string.status_ok)
                        ReminderUrgency.DISABLED -> "Off"
                    }

                    PulseCard(
                        accentBorder = if (st.urgency == ReminderUrgency.OVERDUE) c.danger.copy(alpha = 0.6f) else null,
                        onClick = { onEditReminder(st.reminder.id) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(st.reminder.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.textPrimary)
                                Text(st.reminder.category.label(), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            StatusPill(statusLabel, statusColor)
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { st.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = statusColor,
                            trackColor = c.border,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            val details = buildList {
                                st.kmRemaining?.let { km ->
                                    add(
                                        if (km <= 0) stringResource(R.string.overdue_km, Fmt.distance(abs(km), v.distanceUnit))
                                        else stringResource(R.string.remaining_km, Fmt.distance(km, v.distanceUnit))
                                    )
                                }
                                st.daysRemaining?.let { d ->
                                    add(
                                        if (d <= 0) stringResource(R.string.overdue_days, abs(d))
                                        else stringResource(R.string.remaining_days, d)
                                    )
                                }
                            }.joinToString(" · ")
                            Text(
                                text = details.ifEmpty { "—" },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { completing = st }) {
                                Icon(Icons.Filled.Check, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.mark_done))
                            }
                        }
                    }
                }
            }
        }

        if (v != null) {
            FloatingActionButton(
                onClick = { onEditReminder(0L) },
                containerColor = c.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_reminder))
            }
        }
    }

    completing?.let { st ->
        val car = v ?: return@let
        var odoInput by remember(st) {
            mutableStateOf(
                dashboard.latestOdometer?.let { car.distanceUnit.fromKm(it.toDouble()).roundToInt().toString() }.orEmpty()
            )
        }
        var costInput by remember(st) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { completing = null },
            title = { Text(stringResource(R.string.mark_done_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(st.reminder.title, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = odoInput,
                        onValueChange = { odoInput = it.filter(Char::isDigit).take(7) },
                        label = { Text(stringResource(R.string.odometer_label)) },
                        suffix = { Text(Fmt.distanceSuffix(car.distanceUnit)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = costInput,
                        onValueChange = { costInput = it },
                        label = { Text(stringResource(R.string.mark_done_cost_hint)) },
                        suffix = { Text(car.currencySymbol) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val odoKm = odoInput.toIntOrNull()?.let { car.distanceUnit.toKm(it.toDouble()).roundToInt() }
                    val cost = Fmt.parse(costInput)
                    vm.completeReminder(st.reminder, odoKm, cost)
                    completing = null
                }) { Text(stringResource(R.string.done)) }
            },
            dismissButton = {
                TextButton(onClick = { completing = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
fun EditReminderScreen(
    vm: AutoPulseViewModel,
    reminderId: Long,
    onBack: () -> Unit,
) {
    val isNew = reminderId == 0L
    val vehicle by vm.activeVehicle.collectAsStateWithLifecycle()
    val dashboard by vm.dashboard.collectAsStateWithLifecycle()
    val c = PulseTheme.colors
    val car = vehicle
    if (car == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var loaded by rememberSaveable { mutableStateOf(isNew) }
    var original by remember { mutableStateOf<Reminder?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(ExpenseCategory.MAINTENANCE) }
    var intervalKmText by rememberSaveable { mutableStateOf("10000") }
    var intervalMonthsText by rememberSaveable { mutableStateOf("12") }
    var nextOdoText by rememberSaveable { mutableStateOf("") }
    var nextDueDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var notes by rememberSaveable { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(reminderId) {
        if (!isNew) {
            val r = vm.loadReminder(reminderId)
            if (r == null) {
                onBack()
                return@LaunchedEffect
            }
            original = r
            if (!loaded) {
                title = r.title
                category = r.category
                intervalKmText = r.intervalKm?.let { car.distanceUnit.fromKm(it.toDouble()).roundToInt().toString() }.orEmpty()
                intervalMonthsText = r.intervalMonths?.toString().orEmpty()
                nextOdoText = r.nextDueOdometer?.let { car.distanceUnit.fromKm(it.toDouble()).roundToInt().toString() }.orEmpty()
                nextDueDate = r.nextDueDate
                notes = r.notes
                loaded = true
            }
        } else {
            val cur = dashboard.latestOdometer
            if (cur != null && nextOdoText.isEmpty()) {
                nextOdoText = car.distanceUnit.fromKm((cur + 10_000).toDouble()).roundToInt().toString()
            }
            if (nextDueDate == null) {
                nextDueDate = LocalDate.now().plusMonths(12).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }
    }

    fun save() {
        showErrors = true
        if (title.trim().isEmpty()) return
        val intKm = intervalKmText.toIntOrNull()?.takeIf { it > 0 }?.let { car.distanceUnit.toKm(it.toDouble()).roundToInt() }
        val intMonths = intervalMonthsText.toIntOrNull()?.takeIf { it > 0 }
        val nextOdo = nextOdoText.toIntOrNull()?.takeIf { it > 0 }?.let { car.distanceUnit.toKm(it.toDouble()).roundToInt() }
        val reminder = Reminder(
            id = original?.id ?: 0L,
            vehicleId = car.id,
            title = title.trim(),
            category = category,
            intervalKm = intKm,
            intervalMonths = intMonths,
            lastDoneOdometer = original?.lastDoneOdometer,
            lastDoneDate = original?.lastDoneDate,
            nextDueOdometer = nextOdo,
            nextDueDate = nextDueDate,
            isEnabled = original?.isEnabled ?: true,
            notes = notes.trim(),
        )
        vm.saveReminder(reminder, onDone = onBack)
    }

    Scaffold(
        containerColor = c.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isNew) R.string.add_reminder else R.string.edit_reminder)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!isNew) {
                        IconButton(onClick = { original?.let { vm.deleteReminder(it, onDone = onBack) } }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete), tint = c.danger)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
            )
        },
        bottomBar = {
            Button(
                onClick = ::save,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
                    .height(54.dp),
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.reminder_title_label)) },
                singleLine = true,
                isError = showErrors && title.trim().isEmpty(),
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ExpenseCategory.MAINTENANCE,
                    ExpenseCategory.LPG_SERVICE,
                    ExpenseCategory.INSURANCE,
                    ExpenseCategory.TIRES,
                    ExpenseCategory.REPAIR,
                ).forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label()) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = intervalKmText,
                    onValueChange = { intervalKmText = it.filter(Char::isDigit).take(6) },
                    label = { Text(stringResource(R.string.reminder_interval_km)) },
                    suffix = { Text(Fmt.distanceSuffix(car.distanceUnit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = intervalMonthsText,
                    onValueChange = { intervalMonthsText = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.reminder_interval_months)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = nextOdoText,
                onValueChange = { nextOdoText = it.filter(Char::isDigit).take(7) },
                label = { Text(stringResource(R.string.reminder_next_odo)) },
                suffix = { Text(Fmt.distanceSuffix(car.distanceUnit)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("${stringResource(R.string.reminder_next_date)}: ${nextDueDate?.let { Fmt.date(it) } ?: "—"}")
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.comment_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDatePicker) {
        val zone = ZoneId.systemDefault()
        val initMs = nextDueDate ?: System.currentTimeMillis()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = Instant.ofEpochMilli(initMs).atZone(zone).toLocalDate()
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        nextDueDate = d.atStartOfDay(zone).toInstant().toEpochMilli()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = state) }
    }
}
