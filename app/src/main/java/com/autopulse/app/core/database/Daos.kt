package com.autopulse.app.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.Reminder
import com.autopulse.app.core.model.Vehicle
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles WHERE isArchived = 0 ORDER BY createdAt ASC, id ASC")
    fun observeActive(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC, id ASC")
    suspend fun getAll(): List<Vehicle>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun getById(id: Long): Vehicle?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(vehicle: Vehicle): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vehicles: List<Vehicle>): List<Long>

    @Update
    suspend fun update(vehicle: Vehicle)

    @Delete
    suspend fun delete(vehicle: Vehicle)

    @Query("DELETE FROM vehicles")
    suspend fun clearAll()
}

@Dao
interface RefillDao {
    @Query("SELECT * FROM refills WHERE vehicleId = :vehicleId ORDER BY odometer DESC, timestamp DESC, id DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<Refill>>

    @Query("SELECT * FROM refills ORDER BY odometer DESC, timestamp DESC, id DESC")
    suspend fun getAll(): List<Refill>

    @Query("SELECT * FROM refills WHERE vehicleId = :vehicleId ORDER BY odometer DESC, timestamp DESC, id DESC")
    suspend fun getForVehicle(vehicleId: Long): List<Refill>

    @Query("SELECT * FROM refills WHERE id = :id")
    suspend fun getById(id: Long): Refill?

    @Query("SELECT DISTINCT stationName FROM refills WHERE stationName != '' ORDER BY stationName ASC")
    fun observeStations(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(refill: Refill): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(refills: List<Refill>)

    @Update
    suspend fun update(refill: Refill)

    @Delete
    suspend fun delete(refill: Refill)

    @Query("DELETE FROM refills")
    suspend fun clearAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE vehicleId = :vehicleId ORDER BY timestamp DESC, id DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<Expense>>

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC, id DESC")
    suspend fun getAll(): List<Expense>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): Expense?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<Expense>)

    @Update
    suspend fun update(expense: Expense)

    @Delete
    suspend fun delete(expense: Expense)

    @Query("DELETE FROM expenses")
    suspend fun clearAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE vehicleId = :vehicleId ORDER BY isEnabled DESC, id ASC")
    fun observeForVehicle(vehicleId: Long): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE isEnabled = 1")
    suspend fun getAllEnabled(): List<Reminder>

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<Reminder>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): Reminder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: Reminder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<Reminder>)

    @Update
    suspend fun update(reminder: Reminder)

    @Delete
    suspend fun delete(reminder: Reminder)

    @Query("DELETE FROM reminders")
    suspend fun clearAll()
}

data class FullBackupData(
    val vehicles: List<Vehicle>,
    val refills: List<Refill>,
    val expenses: List<Expense>,
    val reminders: List<Reminder>,
)
