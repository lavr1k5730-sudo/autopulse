@file:OptIn(ExperimentalMaterial3Api::class)

package com.autopulse.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.domain.ForecastEngine
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.components.SectionHeader
import com.autopulse.app.ui.theme.PulseTheme
import com.autopulse.app.ui.theme.accentColor
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(vm: AutoPulseViewModel, onBack: () -> Unit) {
    val dashboard by vm.dashboard.collectAsStateWithLifecycle()
    val car = dashboard.vehicle
    val forecast = dashboard.forecast
    val c = PulseTheme.colors

    var distanceText by rememberSaveable { mutableStateOf("") }
    var per100Text by rememberSaveable { mutableStateOf("") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var roundTrip by rememberSaveable { mutableStateOf(false) }
    var passengers by rememberSaveable { mutableIntStateOf(1) }

    LaunchedEffect(forecast) {
        if (forecast != null) {
            if (per100Text.isEmpty()) {
                forecast.recentPrimaryPer100Km?.let { per100Text = Fmt.input((it * 10).roundToInt() / 10.0) }
            }
            if (priceText.isEmpty()) priceText = Fmt.input(forecast.lastPrimaryPrice)
        }
    }

    val distInput = Fmt.parse(distanceText)
    val distKm = if (distInput != null && car != null) car.distanceUnit.toKm(distInput) else distInput
    val per100 = Fmt.parse(per100Text)
    val price = Fmt.parse(priceText)

    val estimate = if (distKm != null && per100 != null && price != null) {
        ForecastEngine.estimateTrip(
            distanceKm = distKm,
            roundTrip = roundTrip,
            per100Km = per100,
            pricePerUnit = price,
            passengers = passengers,
            tcoCostPerKm = forecast?.recentTotalCostPerKm,
        )
    } else {
        null
    }

    val currency = car?.currencySymbol ?: "₴"
    val distSuffix = car?.let { Fmt.distanceSuffix(it.distanceUnit) } ?: "km"

    Scaffold(
        containerColor = c.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calculator_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = distanceText,
                onValueChange = { distanceText = it },
                label = { Text(stringResource(R.string.distance_label)) },
                suffix = { Text(distSuffix) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )

            PulseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.round_trip_label), color = c.textPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = roundTrip, onCheckedChange = { roundTrip = it })
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.passengers_label), color = c.textPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (passengers > 1) passengers-- }) {
                        Icon(Icons.Filled.Remove, contentDescription = null)
                    }
                    Text(passengers.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.accent)
                    IconButton(onClick = { if (passengers < 12) passengers++ }) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = per100Text,
                    onValueChange = { per100Text = it },
                    label = { Text("Per 100 km") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.unit_price_label, "1")) },
                    suffix = { Text(currency) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1f),
                )
            }

            PulseCard(highlight = true) {
                if (estimate == null) {
                    Text(
                        text = stringResource(R.string.enter_distance_prompt),
                        color = c.textSecondary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    val primaryFuel = car?.powertrain?.primaryFuel
                    val fuelColor = primaryFuel?.accentColor(c) ?: c.lpg
                    Text(
                        text = car?.let { Fmt.distance(estimate.totalDistanceKm.roundToInt(), it.distanceUnit) }
                            ?: "${estimate.totalDistanceKm.roundToInt()} km",
                        color = c.textSecondary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "≈ ${Fmt.money(estimate.fuelCost, currency)}",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    val qtyText = if (car != null && primaryFuel != null) {
                        Fmt.quantity(estimate.estimatedQuantity, primaryFuel, car.volumeUnit)
                    } else {
                        Fmt.number1(estimate.estimatedQuantity)
                    }
                    Text(
                        text = "≈ $qtyText",
                        color = fuelColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    if (estimate.passengers > 1) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${stringResource(R.string.per_person, estimate.passengers)}: ≈ ${Fmt.money(estimate.fuelCostPerPassenger, currency)}",
                            color = c.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            estimate?.tcoCost?.let { tco ->
                PulseCard {
                    SectionHeader(stringResource(R.string.with_tco_title))
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.tco_total_cost), color = c.textSecondary, modifier = Modifier.weight(1f))
                        Text("≈ ${Fmt.money(tco, currency)}", fontWeight = FontWeight.Bold, color = c.textPrimary)
                    }
                    if (estimate.passengers > 1 && estimate.tcoCostPerPassenger != null) {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            Text(stringResource(R.string.per_person, estimate.passengers), color = c.textSecondary, modifier = Modifier.weight(1f))
                            Text("≈ ${Fmt.money(estimate.tcoCostPerPassenger, currency)}", fontWeight = FontWeight.SemiBold, color = c.accent)
                        }
                    }
                }
            }
        }
    }
}
