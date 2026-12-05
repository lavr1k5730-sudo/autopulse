package com.autopulse.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.autopulse.app.MainActivity
import com.autopulse.app.R
import com.autopulse.app.core.database.AppDatabase
import com.autopulse.app.core.domain.ReminderEngine
import com.autopulse.app.core.domain.ReminderUrgency
import com.autopulse.app.core.prefs.UserPreferences
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ReminderCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferences(applicationContext)
        if (!prefs.current().reminderNotificationsEnabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ensureChannel(applicationContext)

        val db = AppDatabase.get(applicationContext)
        val vehicles = db.vehicleDao().getAll().associateBy { it.id }
        val reminders = db.reminderDao().getAllEnabled()
        if (reminders.isEmpty()) return Result.success()

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val grouped = reminders.groupBy { it.vehicleId }
        val manager = NotificationManagerCompat.from(applicationContext)

        grouped.forEach { (vehicleId, list) ->
            val vehicle = vehicles[vehicleId] ?: return@forEach
            val latestOdo = db.refillDao().getForVehicle(vehicleId).maxOfOrNull { it.odometer }
            val due = list
                .map { ReminderEngine.evaluate(it, latestOdo, today, zone) }
                .filter { it.urgency == ReminderUrgency.OVERDUE || it.urgency == ReminderUrgency.DUE_SOON }

            if (due.isEmpty()) return@forEach

            val body = due.joinToString(" · ") { it.reminder.title }
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                applicationContext,
                vehicleId.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(applicationContext.getString(R.string.notif_service_title, vehicle.name))
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()

            try {
                manager.notify(1000 + vehicleId.toInt(), notification)
            } catch (_: SecurityException) {
                // Permission revoked between check and notify
            }
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "autopulse_service_reminders"
        private const val WORK_NAME = "autopulse_reminder_check"

        fun ensureChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_service),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_service_desc)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderCheckWorker>(24, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
