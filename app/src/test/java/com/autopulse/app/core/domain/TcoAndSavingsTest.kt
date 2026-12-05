package com.autopulse.app.core.domain

import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TcoAndSavingsTest {

    private val zone = ZoneOffset.UTC

    private val prado = Vehicle(
        id = 1L,
        name = "Prado 150",
        powertrain = PowertrainType.BIFUEL_LPG,
        currencySymbol = "₴",
        currencyCode = "UAH",
        baselinePetrolPer100 = 14.0,
        conversionCost = 30_000.0,
    )

    private fun ms(y: Int, m: Int, d: Int): Long =
        LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `tco separates fuel cost per km and total cost per km`() {
        val refills = listOf(
            Refill(1, 1, ms(2026, 3, 1), FuelType.LPG, 60.0, 1800.0, 100_000, isFullTank = true, stationName = "OKKO"),
            Refill(2, 1, ms(2026, 3, 10), FuelType.LPG, 64.0, 1920.0, 100_400, isFullTank = true, stationName = "WOG"),
            Refill(3, 1, ms(2026, 3, 20), FuelType.PETROL, 10.0, 580.0, 100_500, isFullTank = false, stationName = "OKKO"),
            Refill(4, 1, ms(2026, 3, 25), FuelType.LPG, 80.0, 2400.0, 101_000, isFullTank = true, stationName = "OKKO"),
        )
        val expenses = listOf(
            Expense(1, 1, ms(2026, 3, 15), ExpenseCategory.LPG_SERVICE, "ТО ГБО", 1500.0, 100_450),
        )

        val summary = TcoCalculator.summarize(prado, refills, expenses, TimeRange.ALL)
        assertEquals(1000, summary.distanceKm)
        // Consumed after anchor (refills 2+3+4): 1920 + 580 + 2400 = 4900 -> 4.90 UAH/km
        assertEquals(4.90, summary.fuelCostPerKm!!, 0.01)
        // Maintenance: 1500 / 1000 = 1.50 UAH/km
        assertEquals(1.50, summary.maintenanceCostPerKm!!, 0.01)
        // Total TCO: 6.40 UAH/km
        assertEquals(6.40, summary.totalCostPerKm!!, 0.01)
    }

    @Test
    fun `lpg savings calculator computes real net savings and payback`() {
        val refills = listOf(
            Refill(1, 1, ms(2026, 1, 1), FuelType.LPG, 60.0, 1800.0, 100_000, isFullTank = true),
            Refill(2, 1, ms(2026, 1, 15), FuelType.PETROL, 10.0, 580.0, 100_500, isFullTank = false), // 58 UAH/L
            Refill(3, 1, ms(2026, 1, 30), FuelType.LPG, 160.0, 4800.0, 101_000, isFullTank = true),
        )
        val report = SavingsCalculator.calculate(prado, refills, TimeRange.ALL)
        assertNotNull(report)
        // Petrol equivalent: 1000km * 14L/100 * 58 = 8120 UAH. Actual consumed = 580 + 4800 = 5380 UAH.
        assertEquals(8120.0, report!!.estimatedPetrolOnlyCost, 1.0)
        assertEquals(5380.0, report.actualFuelCost, 1.0)
        assertEquals(2740.0, report.netSaved, 1.0)
        assertTrue(report.savingsPercent > 30.0)
        assertEquals(2740.0 / 30_000.0, report.paybackProgress!!, 0.001)
    }

    @Test
    fun `seasonality groups winter vs summer accurately`() {
        val points = listOf(
            ConsumptionPoint(1, ms(2026, 1, 15), 100_400, 18.0, 400, 72.0, "OKKO", DrivingMode.CITY),
            ConsumptionPoint(2, ms(2026, 7, 15), 105_400, 14.0, 500, 70.0, "WOG", DrivingMode.HIGHWAY),
        )
        val seasons = SeasonalityAnalyzer.bySeason(points, zone)
        assertEquals(2, seasons.size)
        assertEquals(Season.WINTER, seasons[0].season)
        assertEquals(18.0, seasons[0].avgPer100Km, 0.01)
        assertEquals(Season.SUMMER, seasons[1].season)
        assertEquals(14.0, seasons[1].avgPer100Km, 0.01)
    }

    @Test
    fun `trip calculator splits round-trip across passengers`() {
        val est = ForecastEngine.estimateTrip(
            distanceKm = 250.0,
            roundTrip = true,
            per100Km = 15.0,
            pricePerUnit = 32.0,
            passengers = 4,
            tcoCostPerKm = 6.5,
        )
        assertNotNull(est)
        assertEquals(500.0, est!!.totalDistanceKm, 0.01)
        assertEquals(75.0, est.estimatedQuantity, 0.01)
        assertEquals(2400.0, est.fuelCost, 0.01)
        assertEquals(600.0, est.fuelCostPerPassenger, 0.01)
        assertEquals(3250.0, est.tcoCost!!, 0.01)
        assertEquals(812.5, est.tcoCostPerPassenger!!, 0.01)
    }
}
