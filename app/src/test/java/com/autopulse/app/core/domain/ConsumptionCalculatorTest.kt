package com.autopulse.app.core.domain

import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.Refill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ConsumptionCalculatorTest {

    private val zone = ZoneOffset.UTC

    private fun dayMs(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun refill(
        id: Long,
        odo: Int,
        qty: Double,
        cost: Double = qty * 30.0,
        type: FuelType = FuelType.LPG,
        full: Boolean = true,
        missed: Boolean = false,
        day: Int = id.toInt().coerceIn(1, 28),
        station: String = "OKKO",
        mode: DrivingMode = DrivingMode.MIXED,
    ) = Refill(
        id = id,
        vehicleId = 1L,
        timestamp = dayMs(2026, 3, day),
        fuelType = type,
        quantity = qty,
        totalCost = cost,
        odometer = odo,
        isFullTank = full,
        isMissedPrevious = missed,
        stationName = station,
        drivingMode = mode,
    )

    @Test
    fun `partial refills aggregate accurately until next full tank`() {
        val refills = listOf(
            refill(1, odo = 100_000, qty = 50.0, full = true, day = 1),
            refill(2, odo = 100_200, qty = 20.0, full = false, day = 5), // partial
            refill(3, odo = 100_500, qty = 55.0, full = true, day = 10), // closes 500 km with 75 L -> 15.0 L/100
        )

        val points = ConsumptionCalculator.consumptionPoints(refills, FuelType.LPG)
        assertEquals(1, points.size)
        assertEquals(500, points[0].distanceKm)
        assertEquals(75.0, points[0].quantity, 0.001)
        assertEquals(15.0, points[0].per100Km, 0.01)
    }

    @Test
    fun `warm-up petrol refills do not corrupt LPG full-to-full cycle`() {
        val refills = listOf(
            refill(1, odo = 100_000, qty = 60.0, type = FuelType.LPG, full = true, day = 1),
            refill(2, odo = 100_390, qty = 15.0, type = FuelType.PETROL, full = false, day = 8),
            refill(3, odo = 100_400, qty = 64.0, type = FuelType.LPG, full = true, day = 9),
        )

        val lpgPoints = ConsumptionCalculator.consumptionPoints(refills, FuelType.LPG)
        assertEquals(1, lpgPoints.size)
        assertEquals(400, lpgPoints[0].distanceKm)
        assertEquals(16.0, lpgPoints[0].per100Km, 0.01)
    }

    @Test
    fun `missed previous refill resets cycle cleanly`() {
        val refills = listOf(
            refill(1, odo = 100_000, qty = 50.0, full = true, day = 1),
            refill(2, odo = 101_000, qty = 55.0, full = true, missed = true, day = 10),
            refill(3, odo = 101_400, qty = 60.0, full = true, day = 15),
        )

        val points = ConsumptionCalculator.consumptionPoints(refills, FuelType.LPG)
        assertEquals(1, points.size)
        assertEquals(3L, points[0].refillId)
        assertEquals(15.0, points[0].per100Km, 0.01)
    }

    @Test
    fun `detects sustained consumption anomaly`() {
        val stable = (1..6).map { i ->
            ConsumptionPoint(i.toLong(), dayMs(2026, 1, i), 100_000 + i * 400, 15.0, 400, 60.0, "WOG", DrivingMode.MIXED)
        }
        val elevated = (7..10).map { i ->
            ConsumptionPoint(i.toLong(), dayMs(2026, 2, i), 100_000 + i * 400, 18.0, 400, 72.0, "WOG", DrivingMode.MIXED)
        }

        val anomaly = ConsumptionCalculator.detectAnomaly(stable + elevated)
        assertNotNull(anomaly)
        assertEquals(20.0, anomaly!!.percentIncrease, 0.1)

        val normal = ConsumptionCalculator.detectAnomaly(stable + stable.take(4))
        assertNull(normal)
    }
}
