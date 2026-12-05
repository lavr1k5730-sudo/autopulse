package com.autopulse.app

import android.app.Application
import com.autopulse.app.core.notifications.ReminderCheckWorker

class AutoPulseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderCheckWorker.ensureChannel(this)
        ReminderCheckWorker.schedule(this)
    }
}
