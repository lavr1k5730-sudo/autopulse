package com.autopulse.app.core.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.Refill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Imports refill history from legacy «Паливомір» SQLite backups (*.db3).
 */
class LegacyDb3Importer(private val context: Context) {

    suspend fun read(uri: Uri, targetVehicleId: Long): List<Refill> = withContext(Dispatchers.IO) {
        val tmp = File(context.cacheDir, "legacy_import.db3")
        tmp.delete()
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open file")
        input.use { src -> tmp.outputStream().use { dst -> src.copyTo(dst) } }
        try {
            SQLiteDatabase.openDatabase(tmp.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                if (!hasTable(db, "refills")) {
                    throw IllegalStateException("No 'refills' table found in database")
                }
                val fuels = if (hasTable(db, "fuels")) readFuels(db) else emptyMap()
                readRefills(db, fuels, targetVehicleId)
            }
        } finally {
            tmp.delete()
            File(tmp.path + "-journal").delete()
            File(tmp.path + "-wal").delete()
            File(tmp.path + "-shm").delete()
        }
    }

    private fun hasTable(db: SQLiteDatabase, name: String): Boolean =
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(name),
        ).use { it.moveToFirst() }

    private fun readFuels(db: SQLiteDatabase): Map<Long, FuelType> {
        val result = mutableMapOf<Long, FuelType>()
        db.rawQuery("SELECT _id, fuel, type FROM fuels", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val name = (if (c.isNull(1)) "" else c.getString(1)).lowercase()
                val type = if (c.isNull(2)) -1 else c.getInt(2)
                result[id] = when {
                    type == 2 || listOf("газ", "lpg", "пропан", "gas").any { name.contains(it) } -> FuelType.LPG
                    type == 1 || listOf("диз", "дп", "diesel").any { name.contains(it) } -> FuelType.DIESEL
                    else -> FuelType.PETROL
                }
            }
        }
        return result
    }

    private fun readRefills(db: SQLiteDatabase, fuels: Map<Long, FuelType>, vehicleId: Long): List<Refill> {
        val list = mutableListOf<Refill>()
        db.rawQuery(
            "SELECT _id, time, odometer, fuel, amount, price, sum, comment FROM refills",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val legacyId = c.getLong(0)
                val rawTime = if (c.isNull(1)) 0L else c.getLong(1)
                val odometer = parse(c.str(2))
                val fuelId = if (c.isNull(3)) -1L else c.getLong(3)
                val liters = parse(c.str(4)) ?: 0.0
                val price = parse(c.str(5))
                val sum = parse(c.str(6)) ?: price?.let { it * liters }
                val comment = c.str(7)?.trim().orEmpty()

                if (liters <= 0.0 || sum == null || sum <= 0.0 || odometer == null || rawTime <= 0L) continue

                list += Refill(
                    vehicleId = vehicleId,
                    timestamp = normalizeTime(rawTime),
                    fuelType = fuels[fuelId] ?: FuelType.LPG,
                    quantity = liters,
                    totalCost = sum,
                    odometer = odometer.roundToInt(),
                    isFullTank = true,
                    comment = comment,
                    legacyId = legacyId,
                )
            }
        }
        return list
    }

    private fun android.database.Cursor.str(index: Int): String? =
        if (isNull(index)) null else getString(index)

    companion object {
        fun normalizeTime(raw: Long): Long = if (raw < 100_000_000_000L) raw * 1000L else raw

        fun parse(text: String?): Double? =
            text?.trim()
                ?.replace('\u00A0', ' ')
                ?.replace(" ", "")
                ?.replace(',', '.')
                ?.takeIf { it.isNotEmpty() }
                ?.toDoubleOrNull()
    }
}
