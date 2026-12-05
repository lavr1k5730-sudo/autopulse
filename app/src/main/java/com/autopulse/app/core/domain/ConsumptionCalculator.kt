package com.autopulse.app.core.domain

import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.RefillOrder
import com.autopulse.app.core.model.pricePerUnit
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Verified tank-to-tank consumption measurement (L/100km or kWh/100km). */
data class ConsumptionPoint(
    val refillId: Long,
    val timestamp: Long,
    val odometer: Int,
    val per100Km: Double,
    val distanceKm: Int,
    val quantity: Double,
    val stationName: String,
    val drivingMode: DrivingMode,
)

/** Per-refill metadata relative to previous entries. */
data class RefillDelta(
    val kmSincePrevious: Int?,
    val daysSincePrevious: Int?,
    val priceChange: Double?,
    val cyclePer100Km: Double?,
)

/** Detected sustained increase in fuel consumption (e.g. LPG filters or maintenance needed). */
data class ConsumptionAnomaly(
    val percentIncrease: Double,
    val recentAvgPer100: Double,
    val baselineAvgPer100: Double,
)

object ConsumptionCalculator {

    private const val MIN_CYCLE_KM = 20
    private const val MIN_VALID_PER_100 = 0.5
    private const val MAX_VALID_PER_100 = 80.0

    /**
     * Exact full-to-full tank consumption calculator for a specific [fuelType].
     *
     * Rules:
     * - Only considers refills of [fuelType], so warm-up petrol fills in a bi-fuel LPG car
     *   never corrupt the LPG full-to-full cycle.
     * - Partial fills (`isFullTank == false`) accumulate into the pending cycle until the next
     *   `isFullTank == true` refill closes the cycle.
     * - Missed refills (`isMissedPrevious == true`) cleanly break the previous cycle and start a
     *   fresh anchor if full.
     */
    fun consumptionPoints(allRefills: List<Refill>, fuelType: FuelType): List<ConsumptionPoint> {
        val sorted = allRefills
            .filter { it.fuelType == fuelType }
            .sortedWith(RefillOrder)
        if (sorted.size < 2) return emptyList()

        val points = mutableListOf<ConsumptionPoint>()
        var anchorOdo: Int? = null
        var accumulatedQty = 0.0

        for (r in sorted) {
            if (r.isMissedPrevious) {
                anchorOdo = if (r.isFullTank) r.odometer else null
                accumulatedQty = 0.0
                continue
            }
            if (anchorOdo == null) {
                if (r.isFullTank) {
                    anchorOdo = r.odometer
                    accumulatedQty = 0.0
                }
                continue
            }

            accumulatedQty += r.quantity
            if (r.isFullTank) {
                val dist = r.odometer - anchorOdo
                if (dist >= MIN_CYCLE_KM && accumulatedQty > 0.0) {
                    val per100 = accumulatedQty / dist * 100.0
                    if (per100 in MIN_VALID_PER_100..MAX_VALID_PER_100) {
                        points += ConsumptionPoint(
                            refillId = r.id,
                            timestamp = r.timestamp,
                            odometer = r.odometer,
                            per100Km = per100,
                            distanceKm = dist,
                            quantity = accumulatedQty,
                            stationName = r.stationName.trim(),
                            drivingMode = r.drivingMode,
                        )
                    }
                }
                anchorOdo = r.odometer
                accumulatedQty = 0.0
            }
        }
        return points.sortedBy { it.timestamp }
    }

    /** Centered moving average for smooth trend overlay. */
    fun movingAverage(values: List<Double>, window: Int = 5): List<Double> {
        if (values.isEmpty()) return emptyList()
        val half = (window.coerceAtLeast(1)) / 2
        return values.indices.map { i ->
            val from = (i - half).coerceAtLeast(0)
            val to = (i + half).coerceAtMost(values.lastIndex)
            values.subList(from, to + 1).average()
        }
    }

    /**
     * Detects a sustained consumption spike: compares the last 4 verified full-tank points
     * against the prior baseline (at least 4 earlier points). Flags if >= +12%.
     */
    fun detectAnomaly(points: List<ConsumptionPoint>, thresholdPercent: Double = 12.0): ConsumptionAnomaly? {
        if (points.size < 8) return null
        val recent = points.takeLast(4).map { it.per100Km }.average()
        val baseline = points.dropLast(4).takeLast(12).map { it.per100Km }.average()
        if (baseline <= 0.0) return null
        val pct = (recent - baseline) / baseline * 100.0
        return if (pct >= thresholdPercent) {
            ConsumptionAnomaly(
                percentIncrease = pct,
                recentAvgPer100 = recent,
                baselineAvgPer100 = baseline,
            )
        } else {
            null
        }
    }

    /** Computes per-refill deltas including exact tank-to-tank consumption when available. */
    fun deltas(allRefills: List<Refill>, zone: ZoneId): Map<Long, RefillDelta> {
        val sorted = allRefills.sortedWith(RefillOrder)
        val perRefillConsumption = FuelType.entries
            .flatMap { consumptionPoints(sorted, it) }
            .associate { it.refillId to it.per100Km }

        val lastPriceByType = mutableMapOf<FuelType, Double>()
        val result = HashMap<Long, RefillDelta>(sorted.size)

        sorted.forEachIndexed { index, r ->
            val prev = sorted.getOrNull(index - 1)
            val km = prev?.let { (r.odometer - it.odometer).takeIf { d -> d >= 0 } }
            val days = prev?.let {
                ChronoUnit.DAYS.between(
                    TimeRange.localDateOf(it.timestamp, zone),
                    TimeRange.localDateOf(r.timestamp, zone),
                ).toInt()
            }
            val priceChange = lastPriceByType[r.fuelType]?.let { r.pricePerUnit - it }
            lastPriceByType[r.fuelType] = r.pricePerUnit

            result[r.id] = RefillDelta(
                kmSincePrevious = km,
                daysSincePrevious = days,
                priceChange = priceChange,
                cyclePer100Km = perRefillConsumption[r.id],
            )
        }
        return result
    }
}
