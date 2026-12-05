package com.autopulse.app.core.model

enum class FuelType(val isElectric: Boolean = false) {
    PETROL,
    DIESEL,
    LPG,
    CNG,
    ELECTRIC(isElectric = true),
}

enum class PowertrainType(
    val primaryFuel: FuelType,
    val secondaryFuel: FuelType? = null,
) {
    PETROL(FuelType.PETROL),
    DIESEL(FuelType.DIESEL),
    BIFUEL_LPG(FuelType.LPG, FuelType.PETROL),
    BIFUEL_CNG(FuelType.CNG, FuelType.PETROL),
    HYBRID(FuelType.PETROL),
    PHEV(FuelType.ELECTRIC, FuelType.PETROL),
    ELECTRIC(FuelType.ELECTRIC);

    val supportedFuels: List<FuelType>
        get() = listOfNotNull(primaryFuel, secondaryFuel)

    val isDualFuel: Boolean
        get() = secondaryFuel != null

    val supportsSavingsComparison: Boolean
        get() = this == BIFUEL_LPG || this == BIFUEL_CNG || this == ELECTRIC || this == PHEV
}

enum class DistanceUnit(val toKmFactor: Double) {
    KM(1.0),
    MILES(1.609344);

    fun fromKm(km: Double): Double = km / toKmFactor
    fun toKm(value: Double): Double = value * toKmFactor
}

enum class VolumeUnit(val toLitersFactor: Double) {
    LITERS(1.0),
    GALLONS_US(3.785411784),
    GALLONS_UK(4.54609);

    fun fromLiters(liters: Double): Double = liters / toLitersFactor
    fun toLiters(value: Double): Double = value * toLitersFactor
}

enum class ExpenseCategory {
    MAINTENANCE,
    LPG_SERVICE,
    REPAIR,
    TIRES,
    INSURANCE,
    TAX_FINES,
    WASH_CARE,
    PARKING_TOLLS,
    ACCESSORIES,
    OTHER,
}

enum class DrivingMode {
    MIXED,
    CITY,
    HIGHWAY,
    OFFROAD,
}

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
}

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    UK("uk"),
    EN("en"),
}

enum class StatsPeriod {
    MONTH,
    QUARTER,
    YEAR,
    ALL,
}
