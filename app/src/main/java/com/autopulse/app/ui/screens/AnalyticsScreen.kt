package com.autopulse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.domain.ConsumptionCalculator
import com.autopulse.app.core.domain.SeasonalityAnalyzer
import com.autopulse.app.core.domain.TcoCalculator
import com.autopulse.app.core.domain.TcoSummary
import com.autopulse.app.core.domain.TimeRange
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.StatsPeriod
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.model.pricePerUnit
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.BarSegment
import com.autopulse.app.ui.components.ChartLegend
import com.autopulse.app.ui.components.ChartSeries
import com.autopulse.app.ui.components.InteractiveMonthBarChart
import com.autopulse.app.ui.components.InteractiveTimeSeriesChart
import com.autopulse.app.ui.components.MetricTile
import com.autopulse.app.ui.components.PeriodSegmentedRow
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.components.ScreenTitle
import com.autopulse.app.ui.components.SectionHeader
import com.autopulse.app.ui.label
import com.autopulse.app.ui.theme.PulseTheme
import com.autopulse.app.ui.theme.accentColor
import java.time.LocalDate
import java.time.ZoneId

private enum class ChartWindow(val months: Int?) { M6(6), M12(12), ALL(null) }

@Composable
fun AnalyticsScreen(vm: AutoPulseViewModel) {
    val vehicle by vm.activeVehicle.collectAsStateWithLifecycle()
    val refills by vm.refills.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val c = PulseTheme.colors

    var period by rememberSaveable { mutableStateOf(StatsPeriod.YEAR) }
    var chartWindow by rememberSaveable { mutableStateOf(ChartWindow.M12) }
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }

    val v = vehicle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.analytics_title))

        if (v == null || (refills.isEmpty() && expenses.isEmpty())) {
            Text(stringResource(R.string.no_data), color = c.textSecondary)
            return@Column
        }

        PeriodSegmentedRow(selected = period, onSelect = { period = it })

        val primaryFuel = v.powertrain.primaryFuel
        val primaryColor = primaryFuel.accentColor(c)
        val secondaryFuel = v.powertrain.secondaryFuel
        val secondaryColor = secondaryFuel?.accentColor(c) ?: c.petrol

        val summary = remember(v, refills, expenses, period) {
            TcoCalculator.summarize(v, refills, expenses, TimeRange.forPeriod(period, today, zone))
        }
        val monthlyAll = remember(v, refills, expenses) {
            TcoCalculator.monthly(v, refills, expenses, zone, today)
        }
        val primaryPointsAll = remember(refills, primaryFuel) {
            ConsumptionCalculator.consumptionPoints(refills, primaryFuel)
        }

        val monthly = remember(monthlyAll, chartWindow) {
            chartWindow.months?.let { monthlyAll.takeLast(it) } ?: monthlyAll
        }
        val fromMs = remember(monthly, chartWindow) {
            if (chartWindow.months == null) null
            else monthly.firstOrNull()?.month?.atDay(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()
        }
        val filteredRefills = remember(refills, fromMs) {
            if (fromMs == null) refills else refills.filter { it.timestamp >= fromMs }
        }
        val filteredPoints = remember(primaryPointsAll, fromMs) {
            if (fromMs == null) primaryPointsAll else primaryPointsAll.filter { it.timestamp >= fromMs }
        }

        SummaryMetricsCard(summary, v)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = chartWindow == ChartWindow.M6,
                onClick = { chartWindow = ChartWindow.M6 },
                label = { Text(stringResource(R.string.range_6m)) },
            )
            FilterChip(
                selected = chartWindow == ChartWindow.M12,
                onClick = { chartWindow = ChartWindow.M12 },
                label = { Text(stringResource(R.string.range_12m)) },
            )
            FilterChip(
                selected = chartWindow == ChartWindow.ALL,
                onClick = { chartWindow = ChartWindow.ALL },
                label = { Text(stringResource(R.string.range_all)) },
            )
        }
        Text(stringResource(R.string.chart_tap_hint), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)

        // 1. Monthly Spending Stacked Bar Chart (Fuel + Service)
        PulseCard {
            SectionHeader(stringResource(R.string.chart_monthly_tco))
            Spacer(Modifier.height(6.dp))
            ChartLegend(
                buildList {
                    add(primaryFuel.label() to primaryColor)
                    if (secondaryFuel != null) add(secondaryFuel.label() to secondaryColor)
                    add(stringResource(R.string.service_cost_label) to c.service)
                }
            )
            Spacer(Modifier.height(8.dp))
            val fuelLbl = stringResource(R.string.fuel_cost_label)
            val srvLbl = stringResource(R.string.service_cost_label)
            InteractiveMonthBarChart(
                months = monthly.map { it.month },
                segments = monthly.map { m ->
                    listOf(
                        BarSegment(m.summary.primaryFuelCost, primaryColor),
                        BarSegment(m.summary.secondaryFuelCost, secondaryColor),
                        BarSegment(m.summary.maintenanceCost, c.service),
                    )
                },
                valueLabels = monthly.map { m ->
                    if (m.summary.totalCost > 0) Fmt.compactMoney(m.summary.totalCost) else null
                },
                tooltipFormatter = { idx ->
                    val m = monthly[idx]
                    "${Fmt.monthYear(m.month)} · $fuelLbl: ${Fmt.money(m.summary.fuelCost, v.currencySymbol)} · " +
                        "$srvLbl: ${Fmt.money(m.summary.maintenanceCost, v.currencySymbol)}"
                },
            )
        }

        // 2. Tank-to-Tank Consumption Trend
        if (filteredPoints.size >= 2) {
            PulseCard {
                SectionHeader(stringResource(R.string.chart_consumption_trend))
                Spacer(Modifier.height(6.dp))
                val trend = remember(filteredPoints) {
                    ConsumptionCalculator.movingAverage(filteredPoints.map { it.per100Km })
                }
                val series = remember(filteredPoints, trend, primaryColor, c.accent) {
                    listOf(
                        ChartSeries(
                            name = primaryFuel.name,
                            points = filteredPoints.map { it.timestamp to it.per100Km },
                            color = primaryColor.copy(alpha = 0.6f),
                            strokeWidth = 1.5.dp,
                            showDots = true,
                        ),
                        ChartSeries(
                            name = "Trend",
                            points = filteredPoints.mapIndexed { i, p -> p.timestamp to trend[i] },
                            color = c.accent,
                            strokeWidth = 3.dp,
                            showDots = false,
                            fillArea = true,
                        ),
                    )
                }
                InteractiveTimeSeriesChart(
                    series = series,
                    valueFormatter = { Fmt.consumption(it, primaryFuel, v) },
                )
            }
        }

        // 3. Cost per distance by month
        PulseCard {
            SectionHeader(stringResource(R.string.chart_cost_per_km, Fmt.distanceSuffix(v.distanceUnit)))
            Spacer(Modifier.height(8.dp))
            InteractiveMonthBarChart(
                months = monthly.map { it.month },
                segments = monthly.map { m ->
                    val fuelPart = (m.summary.fuelCostPerKm ?: 0.0) * v.distanceUnit.toKmFactor
                    val maintPart = (m.summary.maintenanceCostPerKm ?: 0.0) * v.distanceUnit.toKmFactor
                    listOf(
                        BarSegment(fuelPart, primaryColor),
                        BarSegment(maintPart, c.service),
                    )
                },
                valueLabels = monthly.map { m ->
                    m.summary.totalCostPerKm?.let { Fmt.number2(it * v.distanceUnit.toKmFactor) }
                },
                tooltipFormatter = { idx ->
                    val m = monthly[idx]
                    val fTxt = m.summary.fuelCostPerKm?.let { Fmt.costPerDistance(it, v) } ?: "—"
                    val tTxt = m.summary.totalCostPerKm?.let { Fmt.costPerDistance(it, v) } ?: "—"
                    "${Fmt.monthYear(m.month)} · Fuel: $fTxt · TCO: $tTxt"
                },
                chartHeight = 175.dp,
            )
        }

        // 4. Fuel Price History
        val priceSeries = remember(filteredRefills, c) {
            FuelType.entries.mapNotNull { ft ->
                val pts = filteredRefills
                    .filter { it.fuelType == ft }
                    .sortedBy { it.timestamp }
                    .map { it.timestamp to it.pricePerUnit }
                if (pts.size < 2) null
                else ChartSeries(name = ft.name, points = pts, color = ft.accentColor(c))
            }
        }
        if (priceSeries.isNotEmpty()) {
            PulseCard {
                SectionHeader(stringResource(R.string.chart_price_history))
                Spacer(Modifier.height(6.dp))
                ChartLegend(priceSeries.map { it.name to it.color })
                Spacer(Modifier.height(8.dp))
                InteractiveTimeSeriesChart(
                    series = priceSeries,
                    valueFormatter = { Fmt.moneyExact(it, v.currencySymbol) },
                )
            }
        }

        // 5. Seasonality Comparison (Winter vs Summer)
        val seasons = remember(primaryPointsAll) { SeasonalityAnalyzer.bySeason(primaryPointsAll, zone) }
        if (seasons.isNotEmpty()) {
            PulseCard {
                SectionHeader(stringResource(R.string.seasonality_title))
                Spacer(Modifier.height(10.dp))
                val maxPer100 = seasons.maxOf { it.avgPer100Km }.coerceAtLeast(1.0)
                seasons.forEach { st ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = st.season.label(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary,
                            modifier = Modifier.width(84.dp),
                        )
                        LinearProgressIndicator(
                            progress = { (st.avgPer100Km / maxPer100).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = primaryColor,
                            trackColor = c.border,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = Fmt.consumption(st.avgPer100Km, primaryFuel, v),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary,
                        )
                    }
                }
            }
        }

        // 6. Gas Station Rating
        val stations = remember(refills, primaryPointsAll, primaryFuel) {
            SeasonalityAnalyzer.byStation(refills, primaryPointsAll, primaryFuel)
        }
        if (stations.isNotEmpty()) {
            PulseCard {
                SectionHeader(stringResource(R.string.stations_title))
                Spacer(Modifier.height(8.dp))
                stations.take(6).forEachIndexed { idx, st ->
                    if (idx > 0) HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(st.stationName, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                            Text(
                                text = "${st.refillCount}× · ${Fmt.money(st.totalSpent, v.currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Fmt.pricePerUnit(st.avgPricePerUnit, primaryFuel, v),
                                fontWeight = FontWeight.Bold,
                                color = c.accent,
                            )
                            st.avgPer100Km?.let { p100 ->
                                Text(
                                    text = Fmt.consumption(p100, primaryFuel, v),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryColor,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Driving Modes
        val modes = remember(primaryPointsAll) { SeasonalityAnalyzer.byDrivingMode(primaryPointsAll) }
        if (modes.size > 1) {
            PulseCard {
                SectionHeader(stringResource(R.string.driving_modes_title))
                Spacer(Modifier.height(8.dp))
                modes.forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text("${m.mode.label()} (${m.cycleCount})", color = c.textSecondary, modifier = Modifier.weight(1f))
                        Text(Fmt.consumption(m.avgPer100Km, primaryFuel, v), fontWeight = FontWeight.Bold, color = c.textPrimary)
                    }
                }
            }
        }

        // 8. Expense Category Breakdown
        if (summary.expensesByCategory.isNotEmpty()) {
            PulseCard {
                SectionHeader(stringResource(R.string.expense_breakdown_title))
                Spacer(Modifier.height(8.dp))
                val totalExp = summary.maintenanceCost.coerceAtLeast(1.0)
                summary.expensesByCategory.entries.sortedByDescending { it.value }.forEach { (cat, sum) ->
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(cat.label(), color = c.textPrimary, modifier = Modifier.weight(1f))
                            Text(Fmt.money(sum, v.currencySymbol), fontWeight = FontWeight.SemiBold, color = cat.accentColor(c))
                        }
                        Spacer(Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { (sum / totalExp).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = cat.accentColor(c),
                            trackColor = c.border,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SummaryMetricsCard(s: TcoSummary, v: Vehicle) {
    val c = PulseTheme.colors
    val primaryFuel = v.powertrain.primaryFuel
    val primaryColor = primaryFuel.accentColor(c)
    val tiles: List<Triple<String, String, Color>> = listOf(
        Triple(stringResource(R.string.total_ownership_cost), Fmt.money(s.totalCost, v.currencySymbol), c.textPrimary),
        Triple(stringResource(R.string.distance_label), if (s.distanceKm > 0) Fmt.distance(s.distanceKm, v.distanceUnit) else "—", c.textPrimary),
        Triple(stringResource(R.string.fuel_cost_label), Fmt.money(s.fuelCost, v.currencySymbol), primaryColor),
        Triple(stringResource(R.string.service_cost_label), Fmt.money(s.maintenanceCost, v.currencySymbol), c.service),
        Triple(stringResource(R.string.fuel_only_cost), s.fuelCostPerKm?.let { Fmt.costPerDistance(it, v) } ?: "—", primaryColor),
        Triple(stringResource(R.string.tco_total_cost), s.totalCostPerKm?.let { Fmt.costPerDistance(it, v) } ?: "—", c.accent),
        Triple(primaryFuel.label(), s.primaryPer100Km?.let { Fmt.consumption(it, primaryFuel, v) } ?: "—", primaryColor),
        Triple(
            stringResource(R.string.unit_price_label, Fmt.volumeSuffix(primaryFuel, v.volumeUnit)),
            s.avgPrimaryPrice?.let { Fmt.pricePerUnit(it, primaryFuel, v) } ?: "—",
            c.textPrimary,
        ),
    )
    PulseCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, value, color) ->
                        MetricTile(label = label, value = value, valueColor = color, modifier = Modifier.weight(1f))
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
