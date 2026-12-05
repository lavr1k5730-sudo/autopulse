package com.autopulse.app.core.domain

import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.RefillOrder
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.model.pricePerUnit
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class Forecast(
    val primaryFuelType: FuelType,
    val nextOdometerKm: Int?,
    val nextDate: LocalDate?,
    val kmPerDay: Double?,
    val avgPrimaryRefillCost: Double,
    val recentPrimaryPer100Km: Double?,
    val recentFuelCostPerKm: Double?,
    val recentTotalCostPerKm: Double?,
    val lastPrimaryPrice: Double,
)

data class TripEstimate(
    val totalDistanceKm: Double,
    val estimatedQuantity: Double,
    val fuelCost: Double,
    val tcoCost: Double?,
    val passengers: Int,
    val fuelCostPerPassenger: Double,
    val tcoCostPerPassenger: Double?,
)

object ForecastEngine {

    fun buildForecast(
        vehicle: Vehicle,
        allRefills: List<Refill>,
        allExpenses: List<Expense>,
        zone: ZoneId,
        today: LocalDate,
        recentDays: Long = 90,
    ): Forecast? {
        val sorted = allRefills.sortedWith(RefillOrder)
        val primaryFuel = vehicle.powertrain.primaryFuel
        val lastPrimary = sorted.lastOrNull { it.fuelType == primaryFuel } ?: return null

        val fromMs = today.minusDays(recentDays).atStartOfDay(zone).toInstant().toEpochMilli()
        val recentRange = TimeRange(fromMs, null)
        val recentSummary = TcoCalculator.summarize(vehicle, sorted, allExpenses, recentRange)
        val totalSummary = TcoCalculator.summarize(vehicle, sorted, allExpenses, TimeRange.ALL)

        val per100 = recentSummary.primaryPer100Km ?: totalSummary.primaryPer100Km
        val fuelCostPerKm = recentSummary.fuelCostPerKm ?: totalSummary.fuelCostPerKm
        val totalCostPerKm = recentSummary.totalCostPerKm ?: totalSummary.totalCostPerKm

        val window = sorted.filter { it.timestamp >= fromMs }.let { if (it.size >= 2) it else sorted }
        val kmPerDay = if (window.size >= 2) {
            val km = window.last().odometer - window.first().odometer
            val days = (window.last().timestamp - window.first().timestamp) / 86_400_000.0
            if (days >= 1.0 && km > 0) km / days else null
        } else {
            null
        }

        val rangeKm = per100?.takeIf { it > 0.0 }?.let { (lastPrimary.quantity / it * 100.0).roundToInt() }
        val nextOdometer = rangeKm?.let { lastPrimary.odometer + it }
        val nextDate = if (rangeKm != null && kmPerDay != null && kmPerDay > 0.0) {
            TimeRange.localDateOf(lastPrimary.timestamp, zone).plusDays((rangeKm / kmPerDay).roundToLong())
        } else {
            null
        }

        val recentPrimary = sorted.filter { it.fuelType == primaryFuel && it.timestamp >= fromMs }
            .ifEmpty { sorted.filter { it.fuelType == primaryFuel } }

        return Forecast(
            primaryFuelType = primaryFuel,
            nextOdometerKm = nextOdometer,
            nextDate = nextDate,
            kmPerDay = kmPerDay,
            avgPrimaryRefillCost = recentPrimary.map { it.totalCost }.average(),
            recentPrimaryPer100Km = per100,
            recentFuelCostPerKm = fuelCostPerKm,
            recentTotalCostPerKm = totalCostPerKm,
            lastPrimaryPrice = lastPrimary.pricePerUnit,
        )
    }

    fun estimateTrip(
        distanceKm: Double,
        roundTrip: Boolean,
        per100Km: Double,
        pricePerUnit: Double,
        passengers: Int = 1,
        tcoCostPerKm: Double? = null,
    ): TripEstimate? {
        if (distanceKm <= 0.0 || per100Km <= 0.0 || pricePerUnit <= 0.0) return null
        val totalKm = if (roundTrip) distanceKm * 2.0 else distanceKm
        val qty = totalKm * per100Km / 100.0
        val fuelCost = qty * pricePerUnit
        val tco = tcoCostPerKm?.let { totalKm * it }
        val pax = passengers.coerceAtLeast(1)
        return TripEstimate(
            totalDistanceKm = totalKm,
            estimatedQuantity = qty,
            fuelCost = fuelCost,
            tcoCost = tco,
            passengers = pax,
            fuelCostPerPassenger = fuelCost / pax,
            tcoCostPerPassenger = tco?.let { it / pax },
        )
    }
}
