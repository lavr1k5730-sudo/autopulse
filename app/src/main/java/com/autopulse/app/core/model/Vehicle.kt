package com.autopulse.app.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val make: String = "",
    val model: String = "",
    val year: Int? = null,
    val licensePlate: String = "",
    val powertrain: PowertrainType = PowertrainType.PETROL,
    val primaryTankCapacity: Double? = null,
    val secondaryTankCapacity: Double? = null,
    val currencySymbol: String = "₴",
    val currencyCode: String = "UAH",
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val volumeUnit: VolumeUnit = VolumeUnit.LITERS,
    /** Baseline petrol consumption (L/100km) for LPG/EV savings calculation; null = auto-estimate. */
    val baselinePetrolPer100: Double? = null,
    /** Fallback reference petrol price per liter if no recent petrol refills exist. */
    val referencePetrolPrice: Double? = null,
    /** Optional LPG/EV conversion or kit cost for payback tracking. */
    val conversionCost: Double? = null,
    val accentHex: Long = 0xFF38BDF8,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
