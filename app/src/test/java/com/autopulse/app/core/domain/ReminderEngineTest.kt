package com.autopulse.app.core.domain

import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.Reminder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ReminderEngineTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 6, 1)

    @Test
    fun `evaluates OK, DUE_SOON, and OVERDUE properly`() {
        val oil = Reminder(
            id = 1,
            vehicleId = 1,
            title = "Engine Oil",
            category = ExpenseCategory.MAINTENANCE,
            intervalKm = 10_000,
            intervalMonths = 12,
            nextDueOdometer = 110_000,
            nextDueDate = today.plusDays(90).atStartOfDay(zone).toInstant().toEpochMilli(),
        )

        val ok = ReminderEngine.evaluate(oil, 105_000, today, zone)
        assertEquals(ReminderUrgency.OK, ok.urgency)
        assertEquals(5_000, ok.kmRemaining)
        // Whichever comes first: 90 days left of 365.25 -> ~75% elapsed (> 50% mileage elapsed)
        assertEquals(0.75f, ok.progress, 0.02f)

        val soon = ReminderEngine.evaluate(oil, 109_600, today, zone)
        assertEquals(ReminderUrgency.DUE_SOON, soon.urgency)
        assertEquals(400, soon.kmRemaining)

        val overdue = ReminderEngine.evaluate(oil, 110_200, today, zone)
        assertEquals(ReminderUrgency.OVERDUE, overdue.urgency)
        assertEquals(-200, overdue.kmRemaining)
    }

    @Test
    fun `markCompleted shifts both nextDueOdometer and nextDueDate`() {
        val lpg = Reminder(
            id = 2,
            vehicleId = 1,
            title = "LPG Filters",
            category = ExpenseCategory.LPG_SERVICE,
            intervalKm = 10_000,
            intervalMonths = 12,
            nextDueOdometer = 110_000,
        )

        val updated = ReminderEngine.markCompleted(lpg, 110_150, today, zone)
        assertEquals(110_150, updated.lastDoneOdometer)
        assertEquals(120_150, updated.nextDueOdometer)
        assertEquals(
            today.plusMonths(12).atStartOfDay(zone).toInstant().toEpochMilli(),
            updated.nextDueDate,
        )
    }
}
