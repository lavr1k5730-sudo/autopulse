@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.autopulse.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.RefillOrder
import com.autopulse.app.core.model.pricePerUnit
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.label
import com.autopulse.app.ui.theme.PulseTheme
import com.autopulse.app.ui.theme.accentColor
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun EditRefillScreen(
    vm: AutoPulseViewModel,
    refillId: Long,
    autoScan: Boolean,
    onBack: () -> Unit,
) {
    val isNew = refillId == 0L
    val vehicle by vm.activeVehicle.collectAsStateWithLifecycle()
    val allRefills by vm.refills.collectAsStateWithLifecycle()
    val knownStations by vm.knownStations.collectAsStateWithLifecycle()
    val c = PulseTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeCar = vehicle
    if (activeCar == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var loaded by rememberSaveable { mutableStateOf(isNew) }
    var original by remember { mutableStateOf<Refill?>(null) }
    var fuelType by rememberSaveable { mutableStateOf(activeCar.powertrain.primaryFuel) }
    var timestamp by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var qtyText by rememberSaveable { mutableStateOf("") }
    var sumText by rememberSaveable { mutableStateOf("") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var odoText by rememberSaveable { mutableStateOf("") }
    var isFullTank by rememberSaveable { mutableStateOf(true) }
    var isMissedPrevious by rememberSaveable { mutableStateOf(false) }
    var stationName by rememberSaveable { mutableStateOf("") }
    var drivingMode by rememberSaveable { mutableStateOf(DrivingMode.MIXED) }
    var comment by rememberSaveable { mutableStateOf("") }
    var sumIsMaster by rememberSaveable { mutableStateOf(true) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var ocrStatusMsg by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val ocrSuccessStr = stringResource(R.string.ocr_success)
    val ocrPartialStr = stringResource(R.string.ocr_partial)
    val ocrFailedStr = stringResource(R.string.ocr_failed)

    fun processReceiptUri(uri: Uri) {
        scope.launch {
            scanning = true
            ocrStatusMsg = null
            val res = vm.scanReceipt(uri)
            scanning = false
            res.onSuccess { parsed ->
                if (!parsed.hasUsefulData) {
                    ocrStatusMsg = ocrFailedStr
                    return@onSuccess
                }
                parsed.fuelType?.let { fuelType = it }
                parsed.stationName?.let { if (stationName.isBlank()) stationName = it }
                parsed.timestampMs?.let { timestamp = it }
                parsed.quantity?.let { q ->
                    val displayQ = if (fuelType.isElectric) q else activeCar.volumeUnit.fromLiters(q)
                    qtyText = Fmt.input(displayQ)
                }
                parsed.totalCost?.let {
                    sumText = Fmt.input(it)
                    sumIsMaster = true
                }
                parsed.pricePerUnit?.let { priceText = Fmt.input(it) }
                ocrStatusMsg = if (parsed.isCompleteCore) ocrSuccessStr else ocrPartialStr
            }.onFailure {
                ocrStatusMsg = ocrFailedStr
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) processReceiptUri(uri)
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) processReceiptUri(uri)
    }

    fun launchCamera() {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    LaunchedEffect(refillId) {
        if (!isNew) {
            val r = vm.loadRefill(refillId)
            if (r == null) {
                onBack()
                return@LaunchedEffect
            }
            original = r
            if (!loaded) {
                fuelType = r.fuelType
                timestamp = r.timestamp
                val dispQty = if (r.fuelType.isElectric) r.quantity else activeCar.volumeUnit.fromLiters(r.quantity)
                qtyText = Fmt.input(dispQty)
                sumText = Fmt.input(r.totalCost)
                val dispPrice = if (r.fuelType.isElectric) r.pricePerUnit else r.pricePerUnit * activeCar.volumeUnit.toLitersFactor
                priceText = Fmt.input(dispPrice)
                odoText = activeCar.distanceUnit.fromKm(r.odometer.toDouble()).roundToInt().toString()
                isFullTank = r.isFullTank
                isMissedPrevious = r.isMissedPrevious
                stationName = r.stationName
                drivingMode = r.drivingMode
                comment = r.comment
                loaded = true
            }
        } else if (autoScan) {
            launchCamera()
        }
    }

    val others = remember(allRefills, refillId) { allRefills.filter { it.id != refillId } }
    val lastOdoKm = others.maxOfOrNull { it.odometer }
    val lastPrice = others.filter { it.fuelType == fuelType }.maxWithOrNull(RefillOrder)?.pricePerUnit

    val displayQty = Fmt.parse(qtyText)
    val sum = Fmt.parse(sumText)
    val price = Fmt.parse(priceText)
    val displayOdo = odoText.filter { it.isDigit() }.toIntOrNull()
    val effectiveSum = sum ?: if (displayQty != null && price != null) displayQty * price else null

    val qtyError = displayQty == null || displayQty <= 0.0
    val sumError = effectiveSum == null || effectiveSum <= 0.0
    val odoError = displayOdo == null || displayOdo <= 0
    val odoKm = displayOdo?.let { activeCar.distanceUnit.toKm(it.toDouble()).roundToInt() }
    val odoWarning = isNew && odoKm != null && lastOdoKm != null && odoKm <= lastOdoKm

    fun onQtyChange(text: String) {
        qtyText = text
        val q = Fmt.parse(text) ?: return
        if (q <= 0.0) return
        if (sumIsMaster) {
            Fmt.parse(sumText)?.let { priceText = Fmt.input(it / q) }
        } else {
            Fmt.parse(priceText)?.let { sumText = Fmt.input(it * q) }
        }
    }

    fun onSumChange(text: String) {
        sumText = text
        sumIsMaster = true
        val s = Fmt.parse(text) ?: return
        val q = Fmt.parse(qtyText) ?: return
        if (q > 0.0) priceText = Fmt.input(s / q)
    }

    fun onPriceChange(text: String) {
        priceText = text
        sumIsMaster = false
        val p = Fmt.parse(text) ?: return
        val q = Fmt.parse(qtyText) ?: return
        if (q > 0.0) sumText = Fmt.input(p * q)
    }

    fun save() {
        showErrors = true
        if (qtyError || sumError || odoError || saving) return
        saving = true
        val baseQty = if (fuelType.isElectric) displayQty!! else activeCar.volumeUnit.toLiters(displayQty!!)
        val refill = Refill(
            id = original?.id ?: 0L,
            vehicleId = activeCar.id,
            timestamp = timestamp,
            fuelType = fuelType,
            quantity = baseQty,
            totalCost = (effectiveSum!! * 100.0).roundToLong() / 100.0,
            odometer = odoKm!!,
            isFullTank = isFullTank,
            isMissedPrevious = isMissedPrevious,
            stationName = stationName.trim(),
            drivingMode = drivingMode,
            comment = comment.trim(),
            legacyId = original?.legacyId,
        )
        vm.saveRefill(refill, onDone = onBack)
    }

    val fuelColor = fuelType.accentColor(c)
    val unitSuffix = Fmt.volumeSuffix(fuelType, activeCar.volumeUnit)

    Scaffold(
        containerColor = c.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isNew) R.string.new_refill else R.string.edit_refill)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete), tint = c.danger)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
            )
        },
        bottomBar = {
            Button(
                onClick = { save() },
                enabled = loaded && !saving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = fuelColor,
                    contentColor = if (c.isDark) Color(0xFF04140B) else Color.White,
                ),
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
        if (!loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent)
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Offline OCR Receipt Scanner Card
                PulseCard(accentBorder = c.accent.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = null, tint = c.accent)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.scan_receipt_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { launchCamera() },
                            enabled = !scanning,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.take_photo))
                        }
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !scanning,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.pick_gallery))
                        }
                    }
                    if (scanning) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.ocr_scanning), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    }
                    ocrStatusMsg?.let { msg ->
                        Spacer(Modifier.height(6.dp))
                        Text(msg, style = MaterialTheme.typography.labelMedium, color = c.accent, fontWeight = FontWeight.Medium)
                    }
                }

                // Fuel Type Selector
                val fuelChoices = remember(activeCar.powertrain) {
                    (activeCar.powertrain.supportedFuels + FuelType.entries).distinct()
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    fuelChoices.forEach { ft ->
                        FilterChip(
                            selected = fuelType == ft,
                            onClick = { fuelType = ft },
                            label = { Text(ft.label()) },
                        )
                    }
                }

                // Date & Time
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(Fmt.date(timestamp))
                    }
                    OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(Fmt.time(timestamp))
                    }
                }

                OutlinedTextField(
                    value = qtyText,
                    onValueChange = ::onQtyChange,
                    label = { Text(stringResource(R.string.quantity_label)) },
                    suffix = { Text(unitSuffix) },
                    singleLine = true,
                    isError = showErrors && qtyError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = sumText,
                        onValueChange = ::onSumChange,
                        label = { Text(stringResource(R.string.total_sum_label)) },
                        suffix = { Text(activeCar.currencySymbol) },
                        singleLine = true,
                        isError = showErrors && sumError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = ::onPriceChange,
                        label = { Text(stringResource(R.string.unit_price_label, unitSuffix)) },
                        suffix = { Text(activeCar.currencySymbol) },
                        placeholder = { if (lastPrice != null) Text(Fmt.input(lastPrice)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = stringResource(R.string.auto_calc_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (showErrors && sumError) c.danger else c.textSecondary,
                )

                OutlinedTextField(
                    value = odoText,
                    onValueChange = { odoText = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text(stringResource(R.string.odometer_label)) },
                    suffix = { Text(Fmt.distanceSuffix(activeCar.distanceUnit)) },
                    singleLine = true,
                    isError = showErrors && odoError,
                    supportingText = {
                        when {
                            odoWarning && lastOdoKm != null -> Text(
                                stringResource(R.string.odometer_lower_warn, Fmt.distance(lastOdoKm, activeCar.distanceUnit)),
                                color = c.warning,
                            )
                            lastOdoKm != null -> Text(
                                stringResource(R.string.last_odometer_hint, Fmt.distance(lastOdoKm, activeCar.distanceUnit)),
                            )
                            else -> Unit
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Full tank & Missed previous toggles
                PulseCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.full_tank_label), fontWeight = FontWeight.Medium, color = c.textPrimary)
                            Text(stringResource(R.string.full_tank_hint), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Switch(checked = isFullTank, onCheckedChange = { isFullTank = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.missed_prev_label), fontWeight = FontWeight.Medium, color = c.textPrimary)
                            Text(stringResource(R.string.missed_prev_hint), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Switch(checked = isMissedPrevious, onCheckedChange = { isMissedPrevious = it })
                    }
                }

                // Station name + quick chips
                OutlinedTextField(
                    value = stationName,
                    onValueChange = { stationName = it },
                    label = { Text(stringResource(R.string.station_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                val quickStations = remember(knownStations) {
                    (knownStations + listOf("OKKO", "WOG", "UPG", "SOCAR", "БРСМ-Нафта", "Shell")).distinct().take(6)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickStations.forEach { st ->
                        SuggestionChip(
                            onClick = { stationName = st },
                            label = { Text(st) },
                        )
                    }
                }

                // Driving mode
                Text(stringResource(R.string.driving_mode_label), style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DrivingMode.entries.forEach { mode ->
                        FilterChip(
                            selected = drivingMode == mode,
                            onClick = { drivingMode = mode },
                            label = { Text(mode.label()) },
                        )
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(stringResource(R.string.comment_label)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showDatePicker) {
        val zone = ZoneId.systemDefault()
        val local = Instant.ofEpochMilli(timestamp).atZone(zone)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = local.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        timestamp = date.atTime(local.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val zone = ZoneId.systemDefault()
        val local = Instant.ofEpochMilli(timestamp).atZone(zone)
        val state = rememberTimePickerState(initialHour = local.hour, initialMinute = local.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            text = { TimeInput(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    timestamp = local.withHour(state.hour).withMinute(state.minute).toInstant().toEpochMilli()
                    showTimePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_refill_title)) },
            text = { Text(stringResource(R.string.delete_refill_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    original?.let { vm.deleteRefill(it, onDone = onBack) }
                }) { Text(stringResource(R.string.delete), color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
