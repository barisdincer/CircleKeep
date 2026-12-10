package com.barisdincer.circlekeep.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.barisdincer.circlekeep.NetworkApplication
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.LocalCalendarMath
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val personId = intent.getIntExtra(ReminderActions.EXTRA_PERSON_ID, -1)
        val contactTypeKey = intent.getStringExtra(ReminderActions.EXTRA_CONTACT_TYPE_KEY)
            ?: DefaultContactTypes.CALL
        if (personId <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as NetworkApplication
                when (intent.action) {
                    ReminderActions.ACTION_LOG_CALL -> {
                        app.repository.logInteraction(personId, contactTypeKey)
                    }
                    ReminderActions.ACTION_SNOOZE_TOMORROW -> {
                        val now = System.currentTimeMillis()
                        val offset = TimeZone.getDefault().getOffset(now).toLong()
                        val tomorrowAtNine = LocalCalendarMath.snoozeDaysFromNowAtNine(
                            nowMillis = now,
                            daysFromNow = 1,
                            utcOffsetMillis = offset,
                        )
                        app.repository.snoozePersonContactType(personId, contactTypeKey, tomorrowAtNine)
                    }
                }

                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(ReminderActions.NOTIFICATION_ID)
            } catch (_: Throwable) {
                // Prevent background broadcast failures from crashing the process.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
