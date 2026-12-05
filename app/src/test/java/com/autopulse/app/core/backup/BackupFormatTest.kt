package com.autopulse.app.core.backup

import com.autopulse.app.core.database.FullBackupData
import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.Reminder
import com.autopulse.app.core.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFormatTest {

    @Test
    fun `round-trips AutoPulse v2 full backup JSON cleanly`() {
        val original = FullBackupData(
            vehicles = listOf(
                Vehicle(id = 1L, name = "Prado 150", powertrain = PowertrainType.BIFUEL_LPG, baselinePetrolPer100 = 14.5),
            ),
            refills = listOf(
                Refill(
                    id = 10L,
                    vehicleId = 1L,
                    timestamp = 1_700_000_000_000L,
                    fuelType = FuelType.LPG,
                    quantity = 52.4,
                    totalCost = 1780.0,
                    odometer = 123_456,
                    isFullTank = false,
                    stationName = "OKKO",
                    drivingMode = DrivingMode.HIGHWAY,
                    comment = "Trip to Lviv",
                ),
            ),
            expenses = listOf(
                Expense(
                    id = 20L,
                    vehicleId = 1L,
                    timestamp = 1_700_050_000_000L,
                    category = ExpenseCategory.LPG_SERVICE,
                    title = "LPG Filters",
                    amount = 1400.0,
                    odometer = 123_500,
                ),
            ),
            reminders = listOf(
                Reminder(
                    id = 30L,
                    vehicleId = 1L,
                    title = "Oil Change",
                    intervalKm = 10_000,
                    nextDueOdometer = 133_500,
                ),
            ),
        )

        val json = BackupFormat.toJson(original)
        val restored = BackupFormat.fromJson(json)

        assertEquals(1, restored.vehicles.size)
        assertEquals("Prado 150", restored.vehicles[0].name)
        assertEquals(14.5, restored.vehicles[0].baselinePetrolPer100!!, 0.001)
        assertEquals(1, restored.refills.size)
        assertEquals("OKKO", restored.refills[0].stationName)
        assertEquals(false, restored.refills[0].isFullTank)
        assertEquals(1, restored.expenses.size)
        assertEquals(1400.0, restored.expenses[0].amount, 0.01)
        assertEquals(1, restored.reminders.size)
        assertEquals(133_500, restored.reminders[0].nextDueOdometer)
    }

    @Test
    fun `imports legacy prado-fuel JSON format accurately`() {
        val pradoJson = """
            {
              "app": "prado-fuel",
              "version": 1,
              "exportedAt": 1700000000000,
              "refills": [
                {
                  "timestamp": 1700000000000,
                  "fuelType": "LPG",
                  "liters": 55.2,
                  "totalCost": 1821.6,
                  "odometer": 145000,
                  "comment": "WOG",
                  "legacyId": 42
                },
                {
                  "timestamp": 1700100000000,
                  "fuelType": "PETROL",
                  "liters": 20.0,
                  "totalCost": 1160.0,
                  "odometer": 145350,
                  "comment": "",
                  "legacyId": null
                }
              ]
            }
        """.trimIndent()

        val imported = BackupFormat.fromPradoFuelJson(pradoJson, targetVehicleId = 7L)
        assertEquals(2, imported.size)
        assertEquals(7L, imported[0].vehicleId)
        assertEquals(FuelType.LPG, imported[0].fuelType)
        assertEquals(55.2, imported[0].quantity, 0.01)
        assertEquals(42L, imported[0].legacyId)
        assertEquals(FuelType.PETROL, imported[1].fuelType)
        assertTrue(imported[1].isFullTank)
    }
}
