package com.autopulse.app.core.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.autopulse.app.core.database.AppDatabase
import com.autopulse.app.core.database.FullBackupData
import com.autopulse.app.core.prefs.UserPreferences
import java.util.concurrent.TimeUnit

/**
 * Periodically writes an up-to-date AutoPulse JSON backup into a user-selected SAF directory
 * (such as a synced Google Drive folder or local Documents folder).
 */
class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferences(applicationContext)
        val settings = prefs.current()
        if (!settings.autoBackupEnabled || settings.autoBackupTreeUri.isNullOrBlank()) {
            return Result.success()
        }

        val treeUri = runCatching { Uri.parse(settings.autoBackupTreeUri) }.getOrNull()
            ?: return Result.failure()

        val dir = DocumentFile.fromTreeUri(applicationContext, treeUri)
        if (dir == null || !dir.canWrite()) return Result.retry()

        val db = AppDatabase.get(applicationContext)
        val data = FullBackupData(
            vehicles = db.vehicleDao().getAll(),
            refills = db.refillDao().getAll(),
            expenses = db.expenseDao().getAll(),
            reminders = db.reminderDao().getAll(),
        )
        if (data.vehicles.isEmpty() && data.refills.isEmpty()) return Result.success()

        val json = BackupFormat.toJson(data)
        val fileName = "autopulse_auto_backup.json"
        val existing = dir.findFile(fileName)
        val target = existing ?: dir.createFile("application/json", fileName) ?: return Result.retry()

        return try {
            applicationContext.contentResolver.openOutputStream(target.uri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: return Result.retry()
            prefs.recordBackupNow()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "autopulse_auto_backup"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
