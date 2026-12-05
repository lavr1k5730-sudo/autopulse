package com.autopulse.app.core.domain

import com.autopulse.app.core.model.Reminder
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class ReminderUrgency {
    OVERDUE,
    DUE_SOON,
    OK,
    DISABLED,
}

data class ReminderStatus(
    val reminder: Reminder,
    val urgency: ReminderUrgency,
    val kmRemaining: Int?,
    val daysRemaining: Int?,
    /** 0.0 = just done, 1.0+ = due or overdue. */
    val progress: Float,
)

object ReminderEngine {

    private const val SOON_THRESHOLD_KM = 500
    private const val SOON_THRESHOLD_DAYS = 14

    fun evaluate(
        reminder: Reminder,
        currentOdometerKm: Int?,
        today: LocalDate,
        zone: ZoneId,
    ): ReminderStatus {
        if (!reminder.isEnabled) {
            return ReminderStatus(reminder, ReminderUrgency.DISABLED, null, null, 0f)
        }

        val kmRemaining = if (reminder.nextDueOdometer != null && currentOdometerKm != null) {
            reminder.nextDueOdometer - currentOdometerKm
        } else {
            null
        }

        val daysRemaining = reminder.nextDueDate?.let { dueMs ->
            val dueDate = TimeRange.localDateOf(dueMs, zone)
            ChronoUnit.DAYS.between(today, dueDate).toInt()
        }

        val kmProgress = if (
            kmRemaining != null &&
            reminder.intervalKm != null &&
            reminder.intervalKm > 0
        ) {
            1f - (kmRemaining.toFloat() / reminder.intervalKm.toFloat())
        } else {
            null
        }

        val dayProgress = if (
            daysRemaining != null &&
            reminder.intervalMonths != null &&
            reminder.intervalMonths > 0
        ) {
            val totalDays = reminder.intervalMonths * 30.4375f
            1f - (daysRemaining.toFloat() / totalDays)
        } else {
            null
        }

        val progress = listOfNotNull(kmProgress, dayProgress).maxOrNull()?.coerceIn(0f, 1.2f) ?: 0f

        val urgency = when {
            (kmRemaining != null && kmRemaining <= 0) || (daysRemaining != null && daysRemaining <= 0) ->
                ReminderUrgency.OVERDUE
            (kmRemaining != null && kmRemaining <= SOON_THRESHOLD_KM) ||
                (daysRemaining != null && daysRemaining <= SOON_THRESHOLD_DAYS) ->
                ReminderUrgency.DUE_SOON
            else -> ReminderUrgency.OK
        }

        return ReminderStatus(
            reminder = reminder,
            urgency = urgency,
            kmRemaining = kmRemaining,
            daysRemaining = daysRemaining,
            progress = progress,
        )
    }

    /** Advances a reminder after completing service, setting new next-due mileage & date. */
    fun markCompleted(
        reminder: Reminder,
        doneOdometerKm: Int?,
        doneDate: LocalDate,
        zone: ZoneId,
    ): Reminder {
        val doneMs = doneDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val nextOdo = if (reminder.intervalKm != null && doneOdometerKm != null) {
            doneOdometerKm + reminder.intervalKm
        } else {
            reminder.nextDueOdometer
        }
        val nextDate = reminder.intervalMonths?.let { months ->
            doneDate.plusMonths(months.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        } ?: reminder.nextDueDate

        return reminder.copy(
            lastDoneOdometer = doneOdometerKm ?: reminder.lastDoneOdometer,
            lastDoneDate = doneMs,
            nextDueOdometer = nextOdo,
            nextDueDate = nextDate,
        )
    }
}
