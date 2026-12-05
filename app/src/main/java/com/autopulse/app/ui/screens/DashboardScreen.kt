@file:OptIn(ExperimentalMaterial3Api::class)

package com.autopulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.domain.ConsumptionAnomaly
import com.autopulse.app.core.domain.Forecast
import com.autopulse.app.core.domain.ReminderStatus
import com.autopulse.app.core.domain.ReminderUrgency
import com.autopulse.app.core.domain.SavingsReport
import com.autopulse.app.core.domain.TcoSummary
import com.autopulse.app.core.model.StatsPeriod
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.DashboardState
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.ExpenseRow
import com.autopulse.app.ui.components.PeriodSegmentedRow
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.components.RefillRow
import com.autopulse.app.ui.components.SectionHeader
import com.autopulse.app.ui.components.StatusPill
import com.autopulse.app.ui.components.VehicleSwitcherPill
import com.autopulse.app.ui.label
import com.autopulse.app.ui.theme.PulseTheme
import com.autopulse.app.ui.theme.accentColor
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    vm: AutoPulseViewModel,
    onAddRefill: (openScanner: Boolean) -> Unit,
    onAddExpense: () -> Unit,
    onOpenRefill: (Long) -> Unit,
    onOpenExpense: (Long) -> Unit,
    onOpenLogbook: () -> Unit,
    onOpenService: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenCalculator: () -> Unit,
    onAddVehicle: () -> Unit,
    onOpenGarage: () -> Unit,
) {
    val state by vm.dashboard.collectAsStateWithLifecycle()
    val vehicles by vm.vehicles.collectAsStateWithLifecycle()
    val c = PulseTheme.colors
    var showVehiclePicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        when {
            !state.loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent)
            }

            state.vehicle == null -> OnboardingWelcome(
                onAddVehicle = onAddVehicle,
                onOpenImport = onOpenMore,
            )

            else -> {
                val vehicle = state.vehicle!!
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        VehicleSwitcherPill(
                            vehicle = vehicle,
                            showChevron = true,
                            onClick = { showVehiclePicker = true },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = onOpenCalculator,
                            modifier = Modifier.clip(CircleShape).background(c.card),
                        ) {
                            Icon(Icons.Outlined.Calculate, contentDescription = stringResource(R.string.calculator_title), tint = c.accent)
                        }
                    }

                    PeriodSegmentedRow(selected = state.period, onSelect = vm::setPeriod)

                    if (state.backupDue) {
                        PulseCard(onClick = onOpenMore, accentBorder = c.warning.copy(alpha = 0.5f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = c.warning)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.backup_due_title), fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                    Text(stringResource(R.string.backup_due_msg), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                }
                            }
                        }
                    }

                    state.anomaly?.let { AnomalyCard(it, vehicle) }

                    HeroSpendCard(state, vehicle)

                    if (state.summary.totalCostPerKm != null || state.summary.fuelCostPerKm != null) {
                        CostPerDistanceCard(state.summary, vehicle)
                    }

                    if (state.summary.primaryPer100Km != null) {
                        ConsumptionHeroCard(state, vehicle)
                    }

                    state.savings?.let { SavingsHeroCard(it, vehicle) }

                    if (state.dueReminders.isNotEmpty()) {
                        UpcomingRemindersCard(state.dueReminders, vehicle, onOpenService)
                    }

                    state.forecast?.let { ForecastHeroCard(it, vehicle, onOpenCalculator) }

                    if (state.recentRefills.isNotEmpty() || state.recentExpenses.isNotEmpty()) {
                        RecentActivityCard(
                            state = state,
                            vehicle = vehicle,
                            onOpenRefill = onOpenRefill,
                            onOpenExpense = onOpenExpense,
                            onOpenLogbook = onOpenLogbook,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                QuickActionBottomBar(
                    primaryFuelColor = vehicle.powertrain.primaryFuel.accentColor(c),
                    onAddRefill = { onAddRefill(false) },
                    onScanReceipt = { onAddRefill(true) },
                    onAddExpense = onAddExpense,
                )
            }
        }
    }

    if (showVehiclePicker) {
        ModalBottomSheet(
            onDismissRequest = { showVehiclePicker = false },
            containerColor = c.card,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(stringResource(R.string.garage_title), modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        showVehiclePicker = false
                        onOpenGarage()
                    }) { Text(stringResource(R.string.edit)) }
                }
                vehicles.forEach { v ->
                    val selected = v.id == state.vehicle?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) c.accent.copy(alpha = 0.14f) else c.cardHigh)
                            .clickable {
                                vm.selectVehicle(v.id)
                                showVehiclePicker = false
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = Color(v.accentHex))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(v.name, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                            Text(v.powertrain.label(), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = c.accent)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        showVehiclePicker = false
                        onAddVehicle()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.add_vehicle))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun OnboardingWelcome(
    onAddVehicle: () -> Unit,
    onOpenImport: () -> Unit,
) {
    val c = PulseTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(76.dp).background(c.accent.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = c.accent, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.welcome_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onAddVehicle,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.add_vehicle), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenImport,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(stringResource(R.string.import_section_title))
        }
    }
}

@Composable
private fun HeroSpendCard(state: DashboardState, vehicle: Vehicle) {
    val c = PulseTheme.colors
    val s = state.summary
    val periodSubtitle = when (state.period) {
        StatsPeriod.MONTH -> stringResource(R.string.period_label_month)
        StatsPeriod.QUARTER -> stringResource(R.string.period_label_quarter)
        StatsPeriod.YEAR -> stringResource(R.string.period_label_year, LocalDate.now().year)
        StatsPeriod.ALL -> stringResource(R.string.period_label_all)
    }

    PulseCard {
        Text(
            text = stringResource(R.string.total_ownership_cost),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = Fmt.money(s.totalCost, vehicle.currencySymbol),
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        val details = buildList {
            add(periodSubtitle)
            if (s.distanceKm > 0) add(Fmt.distance(s.distanceKm, vehicle.distanceUnit))
        }.joinToString(" · ")
        Text(
            text = details,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )

        if (s.totalCost > 0.0) {
            Spacer(Modifier.height(14.dp))
            val primaryColor = vehicle.powertrain.primaryFuel.accentColor(c)
            val secondaryColor = vehicle.powertrain.secondaryFuel?.accentColor(c) ?: c.petrol
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(c.border),
            ) {
                if (s.primaryFuelCost > 0) {
                    Box(Modifier.weight(s.primaryFuelCost.toFloat()).fillMaxHeight().background(primaryColor))
                }
                if (s.secondaryFuelCost > 0) {
                    Box(Modifier.weight(s.secondaryFuelCost.toFloat()).fillMaxHeight().background(secondaryColor))
                }
                if (s.maintenanceCost > 0) {
                    Box(Modifier.weight(s.maintenanceCost.toFloat()).fillMaxHeight().background(c.service))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(stringResource(R.string.fuel_cost_label), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    Text(Fmt.money(s.fuelCost, vehicle.currencySymbol), fontWeight = FontWeight.Bold, color = primaryColor)
                }
                if (vehicle.powertrain.isDualFuel && s.secondaryFuelCost > 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(vehicle.powertrain.secondaryFuel!!.label(), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        Text(Fmt.money(s.secondaryFuelCost, vehicle.currencySymbol), fontWeight = FontWeight.Bold, color = secondaryColor)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.service_cost_label), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    Text(Fmt.money(s.maintenanceCost, vehicle.currencySymbol), fontWeight = FontWeight.Bold, color = c.service)
                }
            }
        }
    }
}

@Composable
private fun CostPerDistanceCard(s: TcoSummary, vehicle: Vehicle) {
    val c = PulseTheme.colors
    PulseCard(highlight = true) {
        Text(
            text = stringResource(R.string.real_cost_per_unit, Fmt.distanceSuffix(vehicle.distanceUnit)),
            style = MaterialTheme.typography.labelMedium,
            color = c.textSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.fuel_only_cost), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                Text(
                    text = s.fuelCostPerKm?.let { Fmt.costPerDistance(it, vehicle) } ?: "—",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = vehicle.powertrain.primaryFuel.accentColor(c),
                )
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.tco_total_cost), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                Text(
                    text = s.totalCostPerKm?.let { Fmt.costPerDistance(it, vehicle) } ?: "—",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun ConsumptionHeroCard(state: DashboardState, vehicle: Vehicle) {
    val c = PulseTheme.colors
    val primaryFuel = vehicle.powertrain.primaryFuel
    val color = primaryFuel.accentColor(c)
    val cur = state.summary.primaryPer100Km ?: return
    val prev = state.previous?.primaryPer100Km

    PulseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).background(color.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Speed, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.consumption_title, primaryFuel.label()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
                Text(
                    text = Fmt.consumption(cur, primaryFuel, vehicle),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
            }
            if (prev != null) {
                val diff = cur - prev
                val up = diff > 0.1
                val down = diff < -0.1
                val trendColor = when {
                    up -> c.warning
                    down -> c.success
                    else -> c.textSecondary
                }
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (up || down) {
                            Icon(
                                imageVector = if (up) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                contentDescription = null,
                                tint = trendColor,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = (if (diff > 0) "+" else if (diff < 0) "−" else "") + Fmt.number1(abs(diff)),
                            color = trendColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(stringResource(R.string.vs_previous), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun AnomalyCard(anomaly: ConsumptionAnomaly, vehicle: Vehicle) {
    val c = PulseTheme.colors
    val fuel = vehicle.powertrain.primaryFuel
    PulseCard(accentBorder = c.warning.copy(alpha = 0.65f)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.warning, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.anomaly_title, anomaly.percentIncrease.roundToInt()),
                    fontWeight = FontWeight.Bold,
                    color = c.warning,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.anomaly_subtitle,
                        Fmt.consumption(anomaly.recentAvgPer100, fuel, vehicle),
                        Fmt.consumption(anomaly.baselineAvgPer100, fuel, vehicle),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun SavingsHeroCard(savings: SavingsReport, vehicle: Vehicle) {
    val c = PulseTheme.colors
    val positive = savings.netSaved >= 0.0
    val color = if (positive) c.success else c.warning
    PulseCard(accentBorder = color.copy(alpha = 0.4f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(color.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Eco, contentDescription = null, tint = color)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.savings_title), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Text(
                    text = stringResource(
                        R.string.savings_subtitle,
                        Fmt.money(savings.netSaved, vehicle.currencySymbol),
                        savings.savingsPercent.roundToInt(),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color,
                )
            }
        }
        savings.paybackProgress?.let { progress ->
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.payback_label, (progress * 100).roundToInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                )
                savings.remainingToPayback?.takeIf { it > 0.0 }?.let { rem ->
                    Text(
                        text = "−${Fmt.money(rem, vehicle.currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress.toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = color,
                trackColor = c.border,
            )
        }
    }
}

@Composable
private fun UpcomingRemindersCard(
    items: List<ReminderStatus>,
    vehicle: Vehicle,
    onOpenService: () -> Unit,
) {
    val c = PulseTheme.colors
    PulseCard(onClick = onOpenService) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = c.warning)
            Spacer(Modifier.width(8.dp))
            SectionHeader(stringResource(R.string.upcoming_service), modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenService) { Text(stringResource(R.string.see_all)) }
        }
        items.take(3).forEachIndexed { idx, st ->
            if (idx > 0) HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(st.reminder.title, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    val detail = buildList {
                        st.kmRemaining?.let { km ->
                            add(
                                if (km <= 0) stringResource(R.string.overdue_km, Fmt.distance(abs(km), vehicle.distanceUnit))
                                else stringResource(R.string.remaining_km, Fmt.distance(km, vehicle.distanceUnit))
                            )
                        }
                        st.daysRemaining?.let { d ->
                            add(
                                if (d <= 0) stringResource(R.string.overdue_days, abs(d))
                                else stringResource(R.string.remaining_days, d)
                            )
                        }
                    }.joinToString(" · ")
                    if (detail.isNotEmpty()) {
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
                StatusPill(
                    text = if (st.urgency == ReminderUrgency.OVERDUE) stringResource(R.string.status_overdue)
                    else stringResource(R.string.status_due_soon),
                    color = if (st.urgency == ReminderUrgency.OVERDUE) c.danger else c.warning,
                )
            }
        }
    }
}

@Composable
private fun ForecastHeroCard(f: Forecast, vehicle: Vehicle, onOpenCalculator: () -> Unit) {
    val c = PulseTheme.colors
    PulseCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Insights, contentDescription = null, tint = c.accent)
            Spacer(Modifier.width(8.dp))
            SectionHeader(stringResource(R.string.forecast_title), modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenCalculator) { Text(stringResource(R.string.trip_calc_short)) }
        }
        f.nextOdometerKm?.let { odo ->
            val v = "≈ ${Fmt.distance(odo, vehicle.distanceUnit)}" +
                (f.nextDate?.let { " · ~${Fmt.dayMonth(it)}" } ?: "")
            ForecastLine(stringResource(R.string.next_refill), v)
        }
        f.kmPerDay?.let {
            ForecastLine(stringResource(R.string.daily_mileage), "≈ ${Fmt.distance(it.roundToInt(), vehicle.distanceUnit)}")
        }
        ForecastLine(stringResource(R.string.avg_refill), Fmt.money(f.avgPrimaryRefillCost, vehicle.currencySymbol))
    }
}

@Composable
private fun ForecastLine(label: String, value: String) {
    val c = PulseTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
    }
}

@Composable
private fun RecentActivityCard(
    state: DashboardState,
    vehicle: Vehicle,
    onOpenRefill: (Long) -> Unit,
    onOpenExpense: (Long) -> Unit,
    onOpenLogbook: () -> Unit,
) {
    val c = PulseTheme.colors
    PulseCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            SectionHeader(stringResource(R.string.recent_activity), modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenLogbook) { Text(stringResource(R.string.see_all)) }
        }
        state.recentRefills.forEachIndexed { idx, r ->
            if (idx > 0) HorizontalDivider(color = c.border)
            RefillRow(refill = r, vehicle = vehicle, delta = state.deltas[r.id], onClick = { onOpenRefill(r.id) })
        }
        if (state.recentExpenses.isNotEmpty()) {
            if (state.recentRefills.isNotEmpty()) HorizontalDivider(color = c.border)
            state.recentExpenses.take(2).forEachIndexed { idx, e ->
                if (idx > 0) HorizontalDivider(color = c.border)
                ExpenseRow(expense = e, vehicle = vehicle, onClick = { onOpenExpense(e.id) })
            }
        }
    }
}

@Composable
private fun QuickActionBottomBar(
    primaryFuelColor: Color,
    onAddRefill: () -> Unit,
    onScanReceipt: () -> Unit,
    onAddExpense: () -> Unit,
) {
    val c = PulseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onAddRefill,
            modifier = Modifier.weight(1.25f).height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryFuelColor,
                contentColor = if (c.isDark) Color(0xFF04140B) else Color.White,
            ),
        ) {
            Icon(Icons.Outlined.LocalGasStation, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.btn_add_refill), fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Button(
            onClick = onScanReceipt,
            modifier = Modifier.weight(0.95f).height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = c.accent.copy(alpha = 0.2f),
                contentColor = c.accent,
            ),
        ) {
            Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(R.string.btn_scan_receipt), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Button(
            onClick = onAddExpense,
            modifier = Modifier.weight(1.05f).height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = c.service.copy(alpha = 0.18f),
                contentColor = c.service,
            ),
        ) {
            Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(R.string.btn_add_expense), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
