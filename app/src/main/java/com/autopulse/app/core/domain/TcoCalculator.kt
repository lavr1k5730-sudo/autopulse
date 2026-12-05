package com.autopulse.app.core.domain

import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.RefillOrder
import com.autopulse.app.core.model.Vehicle
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class TcoSummary(
    val refillCount: Int,
    val expenseCount: Int,
    val primaryFuelCost: Double,
    val secondaryFuelCost: Double,
    val fuelCost: Double,
    val maintenanceCost: Double,
    val totalCost: Double,
    val primaryQuantity: Double,
    val secondaryQuantity: Double,
    val distanceKm: Int,
    val primaryPer100Km: Double?,
    val secondaryPer100Km: Double?,
    val fuelCostPerKm: Double?,
    val maintenanceCostPerKm: Double?,
    val totalCostPerKm: Double?,
    val avgPrimaryPrice: Double?,
    val avgSecondaryPrice: Double?,
    val expensesByCategory: Map<ExpenseCategory, Double>,
) {
    val primaryFuelShare: Double
        get() = if (fuelCost > 0.0) primaryFuelCost / fuelCost else 0.0

    val fuelShareOfTotal: Double
        get() = if (totalCost > 0.0) fuelCost / totalCost else 0.0

    companion object {
        val EMPTY = TcoSummary(
            refillCount = 0,
            expenseCount = 0,
            primaryFuelCost = 0.0,
            secondaryFuelCost = 0.0,
            fuelCost = 0.0,
            maintenanceCost = 0.0,
            totalCost = 0.0,
            primaryQuantity = 0.0,
            secondaryQuantity = 0.0,
            distanceKm = 0,
            primaryPer100Km = null,
            secondaryPer100Km = null,
            fuelCostPerKm = null,
            maintenanceCostPerKm = null,
            totalCostPerKm = null,
            avgPrimaryPrice = null,
            avgSecondaryPrice = null,
            expensesByCategory = emptyMap(),
        )
    }
}

data class MonthTcoStat(val month: YearMonth, val summary: TcoSummary)

object TcoCalculator {

    fun summarize(
        vehicle: Vehicle,
        allRefills: List<Refill>,
        allExpenses: List<Expense>,
        range: TimeRange,
    ): TcoSummary {
        val sortedRefills = allRefills.sortedWith(RefillOrder)
        val periodIndices = sortedRefills.indices.filter { sortedRefills[it].timestamp in range }
        val inPeriodRefills = periodIndices.map { sortedRefills[it] }
        val inPeriodExpenses = allExpenses.filter { it.timestamp in range }

        if (inPeriodRefills.isEmpty() && inPeriodExpenses.isEmpty()) return TcoSummary.EMPTY

        val primaryFuel = vehicle.powertrain.primaryFuel
        val secondaryFuel = vehicle.powertrain.secondaryFuel

        val primaryList = inPeriodRefills.filter { it.fuelType == primaryFuel }
        val secondaryList = if (secondaryFuel != null) {
            inPeriodRefills.filter { it.fuelType == secondaryFuel }
        } else {
            emptyList()
        }

        val primaryCost = primaryList.sumOf { it.totalCost }
        val secondaryCost = secondaryList.sumOf { it.totalCost }
        val otherFuelCost = inPeriodRefills
            .filter { it.fuelType != primaryFuel && it.fuelType != secondaryFuel }
            .sumOf { it.totalCost }
        val fuelCost = primaryCost + secondaryCost + otherFuelCost

        val primaryQty = primaryList.sumOf { it.quantity }
        val secondaryQty = secondaryList.sumOf { it.quantity }

        val maintenanceCost = inPeriodExpenses.sumOf { it.amount }
        val totalCost = fuelCost + maintenanceCost
        val expensesByCat = inPeriodExpenses
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        // Distance and consumed fuel for efficiency calculation
        var distanceKm = 0
        var consumedFuelCost = 0.0
        var consumedPrimaryQty = 0.0
        var consumedSecondaryQty = 0.0

        if (periodIndices.isNotEmpty()) {
            val firstIdx = periodIndices.first()
            val lastIdx = periodIndices.last()
            val baseOdo: Int
            val consumed: List<Refill>
            if (firstIdx > 0) {
                baseOdo = sortedRefills[firstIdx - 1].odometer
                consumed = inPeriodRefills
            } else {
                baseOdo = sortedRefills[0].odometer
                consumed = inPeriodRefills.drop(1)
            }
            distanceKm = (sortedRefills[lastIdx].odometer - baseOdo).coerceAtLeast(0)
            consumedPrimaryQty = consumed.filter { it.fuelType == primaryFuel }.sumOf { it.quantity }
            consumedSecondaryQty = if (secondaryFuel != null) {
                consumed.filter { it.fuelType == secondaryFuel }.sumOf { it.quantity }
            } else {
                0.0
            }
            consumedFuelCost = consumed.sumOf { it.totalCost }
        }

        // Prefer verified tank-to-tank average when available for primary fuel in this range
        val verifiedPrimaryPoints = ConsumptionCalculator
            .consumptionPoints(sortedRefills, primaryFuel)
            .filter { it.timestamp in range }

        val primaryPer100 = when {
            verifiedPrimaryPoints.isNotEmpty() -> {
                val totalDist = verifiedPrimaryPoints.sumOf { it.distanceKm }
                val totalQty = verifiedPrimaryPoints.sumOf { it.quantity }
                if (totalDist > 0) totalQty / totalDist * 100.0 else null
            }
            distanceKm > 0 && consumedPrimaryQty > 0.0 -> consumedPrimaryQty / distanceKm * 100.0
            else -> null
        }

        val secondaryPer100 = if (distanceKm > 0 && consumedSecondaryQty > 0.0) {
            consumedSecondaryQty / distanceKm * 100.0
        } else {
            null
        }

        val fuelCostPerKm = if (distanceKm > 0 && consumedFuelCost > 0.0) {
            consumedFuelCost / distanceKm
        } else {
            null
        }

        val maintenanceCostPerKm = if (distanceKm > 0 && maintenanceCost > 0.0) {
            maintenanceCost / distanceKm
        } else {
            null
        }

        val totalCostPerKm = if (distanceKm > 0 && (consumedFuelCost + maintenanceCost) > 0.0) {
            (consumedFuelCost + maintenanceCost) / distanceKm
        } else {
            null
        }

        return TcoSummary(
            refillCount = inPeriodRefills.size,
            expenseCount = inPeriodExpenses.size,
            primaryFuelCost = primaryCost,
            secondaryFuelCost = secondaryCost,
            fuelCost = fuelCost,
            maintenanceCost = maintenanceCost,
            totalCost = totalCost,
            primaryQuantity = primaryQty,
            secondaryQuantity = secondaryQty,
            distanceKm = distanceKm,
            primaryPer100Km = primaryPer100,
            secondaryPer100Km = secondaryPer100,
            fuelCostPerKm = fuelCostPerKm,
            maintenanceCostPerKm = maintenanceCostPerKm,
            totalCostPerKm = totalCostPerKm,
            avgPrimaryPrice = if (primaryQty > 0.0) primaryCost / primaryQty else null,
            avgSecondaryPrice = if (secondaryQty > 0.0) secondaryCost / secondaryQty else null,
            expensesByCategory = expensesByCat,
        )
    }

    fun monthly(
        vehicle: Vehicle,
        allRefills: List<Refill>,
        allExpenses: List<Expense>,
        zone: ZoneId,
        today: LocalDate,
    ): List<MonthTcoStat> {
        val timestamps = allRefills.map { it.timestamp } + allExpenses.map { it.timestamp }
        if (timestamps.isEmpty()) return emptyList()

        val first = YearMonth.from(TimeRange.localDateOf(timestamps.min(), zone))
        val lastData = YearMonth.from(TimeRange.localDateOf(timestamps.max(), zone))
        val current = YearMonth.from(today)
        val last = if (lastData.isAfter(current)) lastData else current

        val result = mutableListOf<MonthTcoStat>()
        var m = first
        while (!m.isAfter(last)) {
            result += MonthTcoStat(m, summarize(vehicle, allRefills, allExpenses, TimeRange.forMonth(m, zone)))
            m = m.plusMonths(1)
        }
        return result
    }
}
