package com.barisdincer.circlekeep.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.barisdincer.circlekeep.MainActivity
import com.barisdincer.circlekeep.NetworkApplication
import com.barisdincer.circlekeep.data.ContactReminderCalculator
import com.barisdincer.circlekeep.data.ContactTypeLabelResolver
import com.barisdincer.circlekeep.device.CallLogSyncManager
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DailyNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as NetworkApplication
                runCatching { CallLogSyncManager.sync(context, app.repository) }

                val now = System.currentTimeMillis()
                val utcOffsetMillis = TimeZone.getDefault().getOffset(now).toLong()
                val contactTypes = app.repository.getContactTypeSnapshot()
                val activeKeys = contactTypes
                    .takeIf { it.isNotEmpty() }
                    ?.filter { it.isActive }
                    ?.map { it.key }
                    ?.toSet()

                val dueContacts = ContactReminderCalculator.dueContacts(
                    people = app.repository.getPeopleSnapshot(),
                    waves = app.repository.getWaveSnapshot(),
                    rhythms = app.repository.getPersonContactRhythmSnapshot(),
                    activeContactTypeKeys = activeKeys,
                    currentTimeMillis = now,
                    utcOffsetMillis = utcOffsetMillis,
                )

                if (dueContacts.isNotEmpty()) {
                    val primaryContact = dueContacts.first()
                    val primaryTypeLabel = ContactTypeLabelResolver.labelFor(
                        primaryContact.contactTypeKey,
                        contactTypes,
                    )
                    val message = if (dueContacts.size == 1) {
                        "${primaryContact.person.name} ile $primaryTypeLabel zamanı."
                    } else {
                        val names = dueContacts.take(3).joinToString(", ") {
                            val typeLabel = ContactTypeLabelResolver.labelFor(it.contactTypeKey, contactTypes)
                            "${it.person.name} ($typeLabel)"
                        }
                        val remaining = dueContacts.size - 3
                        val suffix = if (remaining > 0) " ve +$remaining kişi" else ""
                        "Bugün ${dueContacts.size} ritim seni bekliyor: $names$suffix"
                    }
                    showNotification(
                        context = context,
                        title = "Hal hatır zamanı",
                        message = message,
                        primaryPersonId = primaryContact.person.id,
                        primaryPersonName = primaryContact.person.name,
                        contactTypeKey = primaryContact.contactTypeKey,
                        showQuickActions = dueContacts.size == 1,
                    )
                }
            } catch (_: Throwable) {
                // Guard broadcast receiver against unhandled background exceptions.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(
        context: Context,
        title: String,
        message: String,
        primaryPersonId: Int,
        primaryPersonName: String,
        contactTypeKey: String,
        showQuickActions: Boolean,
    ) {
        val channelId = "circlekeep_daily_reminders"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Hal hatır hatırlatmaları",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Yakın çevrenle temas kurmayı hatırlatır"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val shortName = primaryPersonName.substringBefore(" ").take(12)
        val calledIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActions.ACTION_LOG_CALL
            putExtra(ReminderActions.EXTRA_PERSON_ID, primaryPersonId)
            putExtra(ReminderActions.EXTRA_CONTACT_TYPE_KEY, contactTypeKey)
        }
        val calledPendingIntent = PendingIntent.getBroadcast(
            context,
            primaryPersonId * 10 + 1,
            calledIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActions.ACTION_SNOOZE_TOMORROW
            putExtra(ReminderActions.EXTRA_PERSON_ID, primaryPersonId)
            putExtra(ReminderActions.EXTRA_CONTACT_TYPE_KEY, contactTypeKey)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            primaryPersonId * 10 + 2,
            snoozeIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val logActionLabel = if (showQuickActions) "Temas kaydet" else "$shortName: Kaydet"
        val snoozeActionLabel = if (showQuickActions) "Yarın" else "$shortName: Yarın"
        builder
            .addAction(android.R.drawable.ic_menu_call, logActionLabel, calledPendingIntent)
            .addAction(android.R.drawable.ic_menu_recent_history, snoozeActionLabel, snoozePendingIntent)

        notificationManager.notify(ReminderActions.NOTIFICATION_ID, builder.build())
    }
}
