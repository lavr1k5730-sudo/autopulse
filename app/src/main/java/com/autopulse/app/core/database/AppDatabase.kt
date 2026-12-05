package com.autopulse.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.withTransaction
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.Reminder
import com.autopulse.app.core.model.Vehicle

@Database(
    entities = [
        Vehicle::class,
        Refill::class,
        Expense::class,
        Reminder::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun refillDao(): RefillDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun reminderDao(): ReminderDao

    suspend fun replaceAllData(data: FullBackupData) {
        withTransaction {
            reminderDao().clearAll()
            expenseDao().clearAll()
            refillDao().clearAll()
            vehicleDao().clearAll()
            vehicleDao().insertAll(data.vehicles)
            refillDao().insertAll(data.refills)
            expenseDao().insertAll(data.expenses)
            reminderDao().insertAll(data.reminders)
        }
    }

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "autopulse.db",
                ).build().also { instance = it }
            }
    }
}
