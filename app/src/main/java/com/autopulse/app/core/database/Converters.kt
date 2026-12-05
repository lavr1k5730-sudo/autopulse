package com.autopulse.app.core.database

import androidx.room.TypeConverter
import com.autopulse.app.core.model.DistanceUnit
import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.VolumeUnit

class Converters {
    @TypeConverter fun fromFuelType(v: FuelType): String = v.name
    @TypeConverter fun toFuelType(v: String): FuelType = runCatching { FuelType.valueOf(v) }.getOrDefault(FuelType.PETROL)

    @TypeConverter fun fromPowertrain(v: PowertrainType): String = v.name
    @TypeConverter fun toPowertrain(v: String): PowertrainType = runCatching { PowertrainType.valueOf(v) }.getOrDefault(PowertrainType.PETROL)

    @TypeConverter fun fromDistanceUnit(v: DistanceUnit): String = v.name
    @TypeConverter fun toDistanceUnit(v: String): DistanceUnit = runCatching { DistanceUnit.valueOf(v) }.getOrDefault(DistanceUnit.KM)

    @TypeConverter fun fromVolumeUnit(v: VolumeUnit): String = v.name
    @TypeConverter fun toVolumeUnit(v: String): VolumeUnit = runCatching { VolumeUnit.valueOf(v) }.getOrDefault(VolumeUnit.LITERS)

    @TypeConverter fun fromExpenseCategory(v: ExpenseCategory): String = v.name
    @TypeConverter fun toExpenseCategory(v: String): ExpenseCategory = runCatching { ExpenseCategory.valueOf(v) }.getOrDefault(ExpenseCategory.OTHER)

    @TypeConverter fun fromDrivingMode(v: DrivingMode): String = v.name
    @TypeConverter fun toDrivingMode(v: String): DrivingMode = runCatching { DrivingMode.valueOf(v) }.getOrDefault(DrivingMode.MIXED)
}
