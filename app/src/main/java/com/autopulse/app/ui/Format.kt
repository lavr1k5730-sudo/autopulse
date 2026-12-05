package com.autopulse.app.ui

import com.autopulse.app.core.model.DistanceUnit
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.model.VolumeUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object Fmt {

    private fun locale(): Locale = Locale.getDefault()

    private fun symbols(): DecimalFormatSymbols = DecimalFormatSymbols(locale()).apply {
        groupingSeparator = ' '
    }

    fun money(amount: Double, currencySymbol: String): String {
        val pattern = if (abs(amount) >= 1000.0) "#,##0" else "#,##0.00"
        val formatted = DecimalFormat(pattern, symbols()).format(amount)
        return "$formatted $currencySymbol"
    }

    fun moneyExact(amount: Double, currencySymbol: String): String {
        val formatted = DecimalFormat("#,##0.00", symbols()).format(amount)
        return "$formatted $currencySymbol"
    }

    fun compactMoney(amount: Double): String = when {
        abs(amount) >= 1_000_000.0 -> String.format(locale(), "%.1fM", amount / 1_000_000.0)
        abs(amount) >= 1_000.0 -> String.format(locale(), "%.1fk", amount / 1_000.0)
        else -> amount.roundToInt().toString()
    }

    fun distance(km: Int, unit: DistanceUnit): String {
        val v = unit.fromKm(km.toDouble()).roundToInt()
        val formatted = DecimalFormat("#,##0", symbols()).format(v)
        return "$formatted ${distanceSuffix(unit)}"
    }

    fun distanceSuffix(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.KM -> if (isUk()) "км" else "km"
        DistanceUnit.MILES -> if (isUk()) "миль" else "mi"
    }

    fun volumeSuffix(fuelType: FuelType, volumeUnit: VolumeUnit): String = when {
        fuelType.isElectric -> if (isUk()) "кВт·год" else "kWh"
        volumeUnit == VolumeUnit.LITERS -> if (isUk()) "л" else "L"
        else -> "gal"
    }

    fun quantity(baseQty: Double, fuelType: FuelType, volumeUnit: VolumeUnit): String {
        val display = if (fuelType.isElectric) baseQty else volumeUnit.fromLiters(baseQty)
        val formatted = DecimalFormat("#,##0.##", symbols()).format(display)
        return "$formatted ${volumeSuffix(fuelType, volumeUnit)}"
    }

    fun pricePerUnit(pricePerBaseUnit: Double, fuelType: FuelType, vehicle: Vehicle): String {
        val displayPrice = if (fuelType.isElectric) {
            pricePerBaseUnit
        } else {
            pricePerBaseUnit * vehicle.volumeUnit.toLitersFactor
        }
        val formatted = DecimalFormat("#,##0.00", symbols()).format(displayPrice)
        return "$formatted ${vehicle.currencySymbol}/${volumeSuffix(fuelType, vehicle.volumeUnit)}"
    }

    fun costPerDistance(costPerKm: Double, vehicle: Vehicle): String {
        val display = costPerKm * vehicle.distanceUnit.toKmFactor
        val formatted = DecimalFormat("#,##0.00", symbols()).format(display)
        return "$formatted ${vehicle.currencySymbol}/${distanceSuffix(vehicle.distanceUnit)}"
    }

    /** Formats consumption in L/100km, kWh/100km, or MPG when distance is MILES. */
    fun consumption(per100Km: Double, fuelType: FuelType, vehicle: Vehicle): String {
        return when {
            fuelType.isElectric && vehicle.distanceUnit == DistanceUnit.KM -> {
                "${number1(per100Km)} ${if (isUk()) "кВт·год/100" else "kWh/100km"}"
            }
            fuelType.isElectric && vehicle.distanceUnit == DistanceUnit.MILES -> {
                val miPerKwh = if (per100Km > 0) (100.0 / DistanceUnit.MILES.toKmFactor) / per100Km else 0.0
                "${number1(miPerKwh)} mi/kWh"
            }
            vehicle.distanceUnit == DistanceUnit.MILES -> {
                val galPer100Mi = vehicle.volumeUnit.fromLiters(per100Km * DistanceUnit.MILES.toKmFactor)
                val mpg = if (galPer100Mi > 0) 100.0 / galPer100Mi else 0.0
                "${number1(mpg)} MPG"
            }
            else -> {
                "${number1(per100Km)} ${if (isUk()) "л/100 км" else "L/100km"}"
            }
        }
    }

    fun number1(v: Double): String = DecimalFormat("0.0", symbols()).format(v)
    fun number2(v: Double): String = DecimalFormat("0.00", symbols()).format(v)

    fun percent(fraction: Double): String = "${(fraction * 100.0).roundToInt()}%"

    fun input(v: Double): String = String.format(Locale.ROOT, "%.2f", v).trimEnd('0').trimEnd('.')

    fun parse(text: String): Double? =
        text.trim()
            .replace('\u00A0', ' ')
            .replace(" ", "")
            .replace(',', '.')
            .takeIf { it.isNotEmpty() }
            ?.toDoubleOrNull()

    fun date(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("dd.MM.yyyy", locale())
            .format(Instant.ofEpochMilli(ms).atZone(zone))

    fun time(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("HH:mm", locale())
            .format(Instant.ofEpochMilli(ms).atZone(zone))

    fun dateTime(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", locale())
            .format(Instant.ofEpochMilli(ms).atZone(zone))

    fun dayMonth(date: LocalDate): String =
        DateTimeFormatter.ofPattern("d MMM", locale()).format(date)

    fun monthYear(month: YearMonth): String =
        DateTimeFormatter.ofPattern("LLLL yyyy", locale())
            .format(month)
            .replaceFirstChar { it.titlecase(locale()) }

    fun monthShort(month: YearMonth): String =
        DateTimeFormatter.ofPattern("LLL", locale())
            .format(month)
            .trimEnd('.')
            .replaceFirstChar { it.titlecase(locale()) }

    private fun isUk(): Boolean = locale().language.equals("uk", ignoreCase = true)
}
