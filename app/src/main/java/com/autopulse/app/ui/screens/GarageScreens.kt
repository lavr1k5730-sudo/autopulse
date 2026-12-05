@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.autopulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.model.DistanceUnit
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.model.VolumeUnit
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.components.SectionHeader
import com.autopulse.app.ui.label
import com.autopulse.app.ui.theme.PulseTheme

private val CurrencyPresets = listOf(
    "₴" to "UAH",
    "$" to "USD",
    "€" to "EUR",
    "£" to "GBP",
    "zł" to "PLN",
)

private val AccentPresets = listOf(
    0xFF38BDF8L,
    0xFF34D399L,
    0xFFFB923CL,
    0xFFA78BFAL,
    0xFFF472B6L,
    0xFFFBBF24L,
)

@Composable
fun GarageScreen(
    vm: AutoPulseViewModel,
    onEditVehicle: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val vehicles by vm.vehicles.collectAsStateWithLifecycle()
    val active by vm.activeVehicle.collectAsStateWithLifecycle()
    val c = PulseTheme.colors

    Scaffold(
        containerColor = c.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.garage_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEditVehicle(0L) },
                containerColor = c.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_vehicle))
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
            vehicles.forEach { v ->
                val isSelected = v.id == active?.id
                PulseCard(
                    accentBorder = if (isSelected) Color(v.accentHex) else null,
                    onClick = { vm.selectVehicle(v.id) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(Color(v.accentHex).copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = Color(v.accentHex))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(v.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.textPrimary)
                            val sub = listOfNotNull(
                                v.powertrain.label(),
                                v.year?.toString(),
                                v.licensePlate.takeIf { it.isNotBlank() },
                                v.currencyCode,
                            ).joinToString(" · ")
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        if (isSelected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color(v.accentHex))
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = { onEditVehicle(v.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit), tint = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditVehicleScreen(
    vm: AutoPulseViewModel,
    vehicleId: Long,
    onBack: () -> Unit,
) {
    val isNew = vehicleId == 0L
    val c = PulseTheme.colors

    var loaded by rememberSaveable { mutableStateOf(isNew) }
    var original by remember { mutableStateOf<Vehicle?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var make by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("") }
    var yearText by rememberSaveable { mutableStateOf("") }
    var plate by rememberSaveable { mutableStateOf("") }
    var powertrain by rememberSaveable { mutableStateOf(PowertrainType.BIFUEL_LPG) }
    var currencySymbol by rememberSaveable { mutableStateOf("₴") }
    var currencyCode by rememberSaveable { mutableStateOf("UAH") }
    var distanceUnit by rememberSaveable { mutableStateOf(DistanceUnit.KM) }
    var volumeUnit by rememberSaveable { mutableStateOf(VolumeUnit.LITERS) }
    var baselinePetrolText by rememberSaveable { mutableStateOf("") }
    var refPetrolPriceText by rememberSaveable { mutableStateOf("") }
    var conversionCostText by rememberSaveable { mutableStateOf("") }
    var accentHex by rememberSaveable { mutableLongStateOf(AccentPresets.first()) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(vehicleId) {
        if (!isNew) {
            val v = vm.loadVehicle(vehicleId)
            if (v == null) {
                onBack()
                return@LaunchedEffect
            }
            original = v
            if (!loaded) {
                name = v.name
                make = v.make
                model = v.model
                yearText = v.year?.toString().orEmpty()
                plate = v.licensePlate
                powertrain = v.powertrain
                currencySymbol = v.currencySymbol
                currencyCode = v.currencyCode
                distanceUnit = v.distanceUnit
                volumeUnit = v.volumeUnit
                baselinePetrolText = v.baselinePetrolPer100?.let(Fmt::input).orEmpty()
                refPetrolPriceText = v.referencePetrolPrice?.let(Fmt::input).orEmpty()
                conversionCostText = v.conversionCost?.let(Fmt::input).orEmpty()
                accentHex = v.accentHex
                loaded = true
            }
        }
    }

    fun save() {
        showErrors = true
        if (name.trim().isEmpty()) return
        val v = Vehicle(
            id = original?.id ?: 0L,
            name = name.trim(),
            make = make.trim(),
            model = model.trim(),
            year = yearText.toIntOrNull(),
            licensePlate = plate.trim().uppercase(),
            powertrain = powertrain,
            currencySymbol = currencySymbol,
            currencyCode = currencyCode,
            distanceUnit = distanceUnit,
            volumeUnit = volumeUnit,
            baselinePetrolPer100 = Fmt.parse(baselinePetrolText),
            referencePetrolPrice = Fmt.parse(refPetrolPriceText),
            conversionCost = Fmt.parse(conversionCostText),
            accentHex = accentHex,
            createdAt = original?.createdAt ?: System.currentTimeMillis(),
        )
        vm.saveVehicle(v) { onBack() }
    }

    Scaffold(
        containerColor = c.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isNew) R.string.add_vehicle else R.string.edit_vehicle)) },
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
                onClick = ::save,
                enabled = loaded,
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.vehicle_name)) },
                placeholder = { Text(stringResource(R.string.vehicle_name_hint)) },
                singleLine = true,
                isError = showErrors && name.trim().isEmpty(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = make,
                    onValueChange = { make = it },
                    label = { Text(stringResource(R.string.vehicle_make)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text(stringResource(R.string.vehicle_model)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.vehicle_year)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text(stringResource(R.string.vehicle_plate)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Accent color picker
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AccentPresets.forEach { hex ->
                    val chosen = hex == accentHex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (chosen) 3.dp else 0.dp, if (chosen) c.textPrimary else Color.Transparent, CircleShape)
                            .clickable { accentHex = hex },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (chosen) Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF0A0E15), modifier = Modifier.size(18.dp))
                    }
                }
            }

            Text(stringResource(R.string.powertrain_label), style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PowertrainType.entries.forEach { pt ->
                    FilterChip(
                        selected = powertrain == pt,
                        onClick = { powertrain = pt },
                        label = { Text(pt.label()) },
                    )
                }
            }

            Text(stringResource(R.string.currency_label), style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurrencyPresets.forEach { (sym, code) ->
                    FilterChip(
                        selected = currencyCode == code,
                        onClick = {
                            currencySymbol = sym
                            currencyCode = code
                        },
                        label = { Text("$sym $code") },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.distance_unit_label), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DistanceUnit.entries.forEach { u ->
                            FilterChip(
                                selected = distanceUnit == u,
                                onClick = { distanceUnit = u },
                                label = { Text(Fmt.distanceSuffix(u)) },
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.volume_unit_label), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(VolumeUnit.LITERS, VolumeUnit.GALLONS_US).forEach { u ->
                            FilterChip(
                                selected = volumeUnit == u,
                                onClick = { volumeUnit = u },
                                label = { Text(if (u == VolumeUnit.LITERS) "L" else "gal") },
                            )
                        }
                    }
                }
            }

            if (powertrain.supportsSavingsComparison) {
                PulseCard {
                    SectionHeader(stringResource(R.string.savings_settings_title))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = baselinePetrolText,
                        onValueChange = { baselinePetrolText = it },
                        label = { Text(stringResource(R.string.baseline_petrol_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = refPetrolPriceText,
                        onValueChange = { refPetrolPriceText = it },
                        label = { Text(stringResource(R.string.reference_petrol_price_label)) },
                        suffix = { Text(currencySymbol) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = conversionCostText,
                        onValueChange = { conversionCostText = it },
                        label = { Text(stringResource(R.string.conversion_cost_label)) },
                        suffix = { Text(currencySymbol) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_vehicle_title)) },
            text = { Text(stringResource(R.string.delete_vehicle_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    original?.let { vm.deleteVehicle(it, onDone = onBack) }
                }) { Text(stringResource(R.string.delete), color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
