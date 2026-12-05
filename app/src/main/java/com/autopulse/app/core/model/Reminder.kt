package com.autopulse.app.core.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId")],
)
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val title: String,
    val category: ExpenseCategory = ExpenseCategory.MAINTENANCE,
    /** Recurring mileage interval in km, null if time-only. */
    val intervalKm: Int? = null,
    /** Recurring time interval in months, null if mileage-only. */
    val intervalMonths: Int? = null,
    val lastDoneOdometer: Int? = null,
    val lastDoneDate: Long? = null,
    val nextDueOdometer: Int? = null,
    val nextDueDate: Long? = null,
    val isEnabled: Boolean = true,
    val notes: String = "",
)
