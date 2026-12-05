package com.autopulse.app.core.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "refills",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("vehicleId"),
        Index("odometer"),
        Index("timestamp"),
    ],
)
data class Refill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val timestamp: Long,
    val fuelType: FuelType,
    /** Quantity in vehicle's base liquid unit (liters) or kWh for EV. */
    val quantity: Double,
    val totalCost: Double,
    /** Odometer reading in km (canonical storage). */
    val odometer: Int,
    /** True if tank/battery was filled to full, enabling accurate tank-to-tank consumption. */
    val isFullTank: Boolean = true,
    /** True if the driver missed logging one or more previous refills (resets consumption cycle). */
    val isMissedPrevious: Boolean = false,
    val stationName: String = "",
    val drivingMode: DrivingMode = DrivingMode.MIXED,
    val comment: String = "",
    val receiptImagePath: String? = null,
    /** Legacy identifier for idempotent imports from Паливомір / prado-fuel. */
    val legacyId: Long? = null,
)

val Refill.pricePerUnit: Double
    get() = if (quantity > 0.0) totalCost / quantity else 0.0

/** Canonical chronological ordering by odometer, then timestamp, then id. */
val RefillOrder: Comparator<Refill> = compareBy<Refill>({ it.odometer }, { it.timestamp }, { it.id })
