package com.autopulse.app.core.domain

import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.pricePerUnit
import java.time.Month
import java.time.ZoneId

enum class Season {
    WINTER,
    SPRING,
    SUMMER,
    AUTUMN;

    companion object {
        fun fromMonth(month: Month): Season = when (month) {
            Month.DECEMBER, Month.JANUARY, Month.FEBRUARY -> WINTER
            Month.MARCH, Month.APRIL, Month.MAY -> SPRING
            Month.JUNE, Month.JULY, Month.AUGUST -> SUMMER
            Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER -> AUTUMN
        }
    }
}

data class SeasonStat(
    val season: Season,
    val avgPer100Km: Double,
    val totalDistanceKm: Int,
    val cycleCount: Int,
)

data class StationStat(
    val stationName: String,
    val refillCount: Int,
    val avgPricePerUnit: Double,
    val avgPer100Km: Double?,
    val totalSpent: Double,
    val totalQuantity: Double,
)

data class DrivingModeStat(
    val mode: DrivingMode,
    val avgPer100Km: Double,
    val cycleCount: Int,
)

object SeasonalityAnalyzer {

    fun bySeason(points: List<ConsumptionPoint>, zone: ZoneId): List<SeasonStat> {
        if (points.isEmpty()) return emptyList()
        val grouped = points.groupBy { p ->
            Season.fromMonth(TimeRange.localDateOf(p.timestamp, zone).month)
        }
        return Season.entries.mapNotNull { season ->
            val list = grouped[season] ?: return@mapNotNull null
            val dist = list.sumOf { it.distanceKm }
            val qty = list.sumOf { it.quantity }
            if (dist <= 0) return@mapNotNull null
            SeasonStat(
                season = season,
                avgPer100Km = qty / dist * 100.0,
                totalDistanceKm = dist,
                cycleCount = list.size,
            )
        }
    }

    fun byStation(
        refills: List<Refill>,
        points: List<ConsumptionPoint>,
        fuelType: FuelType,
    ): List<StationStat> {
        val namedRefills = refills.filter { it.fuelType == fuelType && it.stationName.isNotBlank() }
        if (namedRefills.isEmpty()) return emptyList()

        val pointsByStation = points
            .filter { it.stationName.isNotBlank() }
            .groupBy { it.stationName.trim().lowercase() }

        return namedRefills
            .groupBy { it.stationName.trim().lowercase() }
            .map { (key, list) ->
                val displayName = list
                    .groupingBy { it.stationName.trim() }
                    .eachCount()
                    .maxBy { it.value }.key
                val totalQty = list.sumOf { it.quantity }
                val totalSpent = list.sumOf { it.totalCost }
                val stationPoints = pointsByStation[key].orEmpty()
                val avgPer100 = if (stationPoints.isNotEmpty()) {
                    val d = stationPoints.sumOf { it.distanceKm }
                    val q = stationPoints.sumOf { it.quantity }
                    if (d > 0) q / d * 100.0 else null
                } else {
                    null
                }
                StationStat(
                    stationName = displayName,
                    refillCount = list.size,
                    avgPricePerUnit = if (totalQty > 0.0) totalSpent / totalQty else list.map { it.pricePerUnit }.average(),
                    avgPer100Km = avgPer100,
                    totalSpent = totalSpent,
                    totalQuantity = totalQty,
                )
            }
            .sortedWith(compareByDescending<StationStat> { it.refillCount }.thenBy { it.avgPricePerUnit })
    }

    fun byDrivingMode(points: List<ConsumptionPoint>): List<DrivingModeStat> {
        if (points.isEmpty()) return emptyList()
        return points
            .groupBy { it.drivingMode }
            .mapNotNull { (mode, list) ->
                val d = list.sumOf { it.distanceKm }
                val q = list.sumOf { it.quantity }
                if (d <= 0) return@mapNotNull null
                DrivingModeStat(mode = mode, avgPer100Km = q / d * 100.0, cycleCount = list.size)
            }
            .sortedBy { it.mode.ordinal }
    }
}
