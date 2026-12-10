package com.barisdincer.circlekeep.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Reschedules the local daily check-in reminder after device reboot, time change, or app update. */
class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                runCatching { NotificationUtils.scheduleDailyReminder(context.applicationContext) }
            }
        }
    }
}
