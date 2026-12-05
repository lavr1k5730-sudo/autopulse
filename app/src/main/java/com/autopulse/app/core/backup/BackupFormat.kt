package com.autopulse.app.core.backup

import com.autopulse.app.core.database.FullBackupData
import com.autopulse.app.core.model.DistanceUnit
import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.RefillOrder
import com.autopulse.app.core.model.Reminder
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.model.VolumeUnit
import com.autopulse.app.core.model.pricePerUnit
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object BackupFormat {

    private const val APP_ID = "autopulse"
    private const val PRADO_FUEL_APP_ID = "prado-fuel"
    private const val VERSION = 2

    fun toJson(data: FullBackupData): String {
        val vehiclesArr = JSONArray().apply {
            data.vehicles.forEach { v ->
                put(
                    JSONObject()
                        .put("id", v.id)
                        .put("name", v.name)
                        .put("make", v.make)
                        .put("model", v.model)
                        .put("year", v.year ?: JSONObject.NULL)
                        .put("licensePlate", v.licensePlate)
                        .put("powertrain", v.powertrain.name)
                        .put("primaryTankCapacity", v.primaryTankCapacity ?: JSONObject.NULL)
                        .put("secondaryTankCapacity", v.secondaryTankCapacity ?: JSONObject.NULL)
                        .put("currencySymbol", v.currencySymbol)
                        .put("currencyCode", v.currencyCode)
                        .put("distanceUnit", v.distanceUnit.name)
                        .put("volumeUnit", v.volumeUnit.name)
                        .put("baselinePetrolPer100", v.baselinePetrolPer100 ?: JSONObject.NULL)
                        .put("referencePetrolPrice", v.referencePetrolPrice ?: JSONObject.NULL)
                        .put("conversionCost", v.conversionCost ?: JSONObject.NULL)
                        .put("accentHex", v.accentHex)
                        .put("isArchived", v.isArchived)
                        .put("createdAt", v.createdAt)
                )
            }
        }

        val refillsArr = JSONArray().apply {
            data.refills.sortedWith(RefillOrder).forEach { r ->
                put(
                    JSONObject()
                        .put("id", r.id)
                        .put("vehicleId", r.vehicleId)
                        .put("timestamp", r.timestamp)
                        .put("fuelType", r.fuelType.name)
                        .put("quantity", r.quantity)
                        .put("totalCost", r.totalCost)
                        .put("odometer", r.odometer)
                        .put("isFullTank", r.isFullTank)
                        .put("isMissedPrevious", r.isMissedPrevious)
                        .put("stationName", r.stationName)
                        .put("drivingMode", r.drivingMode.name)
                        .put("comment", r.comment)
                        .put("legacyId", r.legacyId ?: JSONObject.NULL)
                )
            }
        }

        val expensesArr = JSONArray().apply {
            data.expenses.forEach { e ->
                put(
                    JSONObject()
                        .put("id", e.id)
                        .put("vehicleId", e.vehicleId)
                        .put("timestamp", e.timestamp)
                        .put("category", e.category.name)
                        .put("title", e.title)
                        .put("amount", e.amount)
                        .put("odometer", e.odometer ?: JSONObject.NULL)
                        .put("serviceProvider", e.serviceProvider)
                        .put("comment", e.comment)
                )
            }
        }

        val remindersArr = JSONArray().apply {
            data.reminders.forEach { m ->
                put(
                    JSONObject()
                        .put("id", m.id)
                        .put("vehicleId", m.vehicleId)
                        .put("title", m.title)
                        .put("category", m.category.name)
                        .put("intervalKm", m.intervalKm ?: JSONObject.NULL)
                        .put("intervalMonths", m.intervalMonths ?: JSONObject.NULL)
                        .put("lastDoneOdometer", m.lastDoneOdometer ?: JSONObject.NULL)
                        .put("lastDoneDate", m.lastDoneDate ?: JSONObject.NULL)
                        .put("nextDueOdometer", m.nextDueOdometer ?: JSONObject.NULL)
                        .put("nextDueDate", m.nextDueDate ?: JSONObject.NULL)
                        .put("isEnabled", m.isEnabled)
                        .put("notes", m.notes)
                )
            }
        }

        return JSONObject()
            .put("app", APP_ID)
            .put("version", VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("vehicles", vehiclesArr)
            .put("refills", refillsArr)
            .put("expenses", expensesArr)
            .put("reminders", remindersArr)
            .toString(2)
    }

    fun fromJson(text: String): FullBackupData {
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            throw IllegalArgumentException("Invalid JSON backup file")
        }
        if (root.optString("app") != APP_ID) {
            throw IllegalArgumentException("File is not an AutoPulse backup")
        }

        val vehicles = mutableListOf<Vehicle>()
        val vArr = root.optJSONArray("vehicles") ?: JSONArray()
        for (i in 0 until vArr.length()) {
            val o = vArr.getJSONObject(i)
            vehicles += Vehicle(
                id = o.optLong("id", (i + 1).toLong()),
                name = o.optString("name", "My Car"),
                make = o.optString("make", ""),
                model = o.optString("model", ""),
                year = o.optNullableInt("year"),
                licensePlate = o.optString("licensePlate", ""),
                powertrain = enumOrDefault(o.optString("powertrain"), PowertrainType.PETROL),
                primaryTankCapacity = o.optNullableDouble("primaryTankCapacity"),
                secondaryTankCapacity = o.optNullableDouble("secondaryTankCapacity"),
                currencySymbol = o.optString("currencySymbol", "₴"),
                currencyCode = o.optString("currencyCode", "UAH"),
                distanceUnit = enumOrDefault(o.optString("distanceUnit"), DistanceUnit.KM),
                volumeUnit = enumOrDefault(o.optString("volumeUnit"), VolumeUnit.LITERS),
                baselinePetrolPer100 = o.optNullableDouble("baselinePetrolPer100"),
                referencePetrolPrice = o.optNullableDouble("referencePetrolPrice"),
                conversionCost = o.optNullableDouble("conversionCost"),
                accentHex = o.optLong("accentHex", 0xFF38BDF8),
                isArchived = o.optBoolean("isArchived", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }

        val refills = mutableListOf<Refill>()
        val rArr = root.optJSONArray("refills") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val o = rArr.getJSONObject(i)
            refills += Refill(
                id = o.optLong("id", 0L),
                vehicleId = o.getLong("vehicleId"),
                timestamp = o.getLong("timestamp"),
                fuelType = enumOrDefault(o.optString("fuelType"), FuelType.PETROL),
                quantity = o.getDouble("quantity"),
                totalCost = o.getDouble("totalCost"),
                odometer = o.getInt("odometer"),
                isFullTank = o.optBoolean("isFullTank", true),
                isMissedPrevious = o.optBoolean("isMissedPrevious", false),
                stationName = o.optString("stationName", ""),
                drivingMode = enumOrDefault(o.optString("drivingMode"), DrivingMode.MIXED),
                comment = o.optString("comment", ""),
                legacyId = o.optNullableLong("legacyId"),
            )
        }

        val expenses = mutableListOf<Expense>()
        val eArr = root.optJSONArray("expenses") ?: JSONArray()
        for (i in 0 until eArr.length()) {
            val o = eArr.getJSONObject(i)
            expenses += Expense(
                id = o.optLong("id", 0L),
                vehicleId = o.getLong("vehicleId"),
                timestamp = o.getLong("timestamp"),
                category = enumOrDefault(o.optString("category"), ExpenseCategory.OTHER),
                title = o.optString("title", ""),
                amount = o.getDouble("amount"),
                odometer = o.optNullableInt("odometer"),
                serviceProvider = o.optString("serviceProvider", ""),
                comment = o.optString("comment", ""),
            )
        }

        val reminders = mutableListOf<Reminder>()
        val mArr = root.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until mArr.length()) {
            val o = mArr.getJSONObject(i)
            reminders += Reminder(
                id = o.optLong("id", 0L),
                vehicleId = o.getLong("vehicleId"),
                title = o.optString("title", ""),
                category = enumOrDefault(o.optString("category"), ExpenseCategory.MAINTENANCE),
                intervalKm = o.optNullableInt("intervalKm"),
                intervalMonths = o.optNullableInt("intervalMonths"),
                lastDoneOdometer = o.optNullableInt("lastDoneOdometer"),
                lastDoneDate = o.optNullableLong("lastDoneDate"),
                nextDueOdometer = o.optNullableInt("nextDueOdometer"),
                nextDueDate = o.optNullableLong("nextDueDate"),
                isEnabled = o.optBoolean("isEnabled", true),
                notes = o.optString("notes", ""),
            )
        }

        return FullBackupData(vehicles, refills, expenses, reminders)
    }

    /** Imports legacy JSON backups exported from `prado-fuel` into [targetVehicleId]. */
    fun fromPradoFuelJson(text: String, targetVehicleId: Long): List<Refill> {
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            throw IllegalArgumentException("Invalid JSON file")
        }
        if (root.optString("app") != PRADO_FUEL_APP_ID) {
            throw IllegalArgumentException("File is not a prado-fuel backup")
        }
        val arr = root.optJSONArray("refills") ?: JSONArray()
        val list = ArrayList<Refill>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val fuel = when (o.optString("fuelType")) {
                "LPG" -> FuelType.LPG
                "PETROL" -> FuelType.PETROL
                else -> FuelType.LPG
            }
            list += Refill(
                vehicleId = targetVehicleId,
                timestamp = o.getLong("timestamp"),
                fuelType = fuel,
                quantity = o.getDouble("liters"),
                totalCost = o.getDouble("totalCost"),
                odometer = o.getInt("odometer"),
                isFullTank = true,
                comment = o.optString("comment", ""),
                legacyId = o.optNullableLong("legacyId"),
            )
        }
        return list
    }

    fun toCsv(
        vehicle: Vehicle,
        refills: List<Refill>,
        expenses: List<Expense>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val dateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel
        sb.append("Type;Date;Time;Category/Fuel;Quantity;Price/Unit;Total (${vehicle.currencyCode});Odometer (km);Full Tank;Station/Provider;Notes\r\n")

        refills.sortedWith(RefillOrder).forEach { r ->
            val dt = Instant.ofEpochMilli(r.timestamp).atZone(zone)
            sb.append("REFILL;")
                .append(dateFmt.format(dt)).append(';')
                .append(timeFmt.format(dt)).append(';')
                .append(r.fuelType.name).append(';')
                .append(dec(r.quantity)).append(';')
                .append(dec(r.pricePerUnit)).append(';')
                .append(dec(r.totalCost)).append(';')
                .append(r.odometer).append(';')
                .append(if (r.isFullTank) "YES" else "NO").append(';')
                .append(csvText(r.stationName)).append(';')
                .append(csvText(r.comment))
                .append("\r\n")
        }

        expenses.sortedBy { it.timestamp }.forEach { e ->
            val dt = Instant.ofEpochMilli(e.timestamp).atZone(zone)
            sb.append("EXPENSE;")
                .append(dateFmt.format(dt)).append(';')
                .append(timeFmt.format(dt)).append(';')
                .append(e.category.name).append(';')
                .append(";;")
                .append(dec(e.amount)).append(';')
                .append(e.odometer?.toString().orEmpty()).append(';')
                .append(';')
                .append(csvText(e.serviceProvider)).append(';')
                .append(csvText(listOf(e.title, e.comment).filter { it.isNotBlank() }.joinToString(" — ")))
                .append("\r\n")
        }
        return sb.toString()
    }

    private fun dec(v: Double): String = String.format(Locale.ROOT, "%.2f", v).replace('.', ',')

    private fun csvText(s: String): String =
        if (s.isEmpty()) "" else "\"" + s.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key)

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T =
        runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
}
