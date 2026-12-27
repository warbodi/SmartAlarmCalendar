package com.warbodi.smartalarmcalendar.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.warbodi.smartalarmcalendar.R
import com.warbodi.smartalarmcalendar.SmartAlarmApp
import com.warbodi.smartalarmcalendar.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val defaultLabel = context.getString(R.string.alarm_subtitle)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: defaultLabel
        val time = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TIME) ?: ""
        val initialColorHex = intent.getStringExtra(AlarmScheduler.EXTRA_PRESET_COLOR) ?: ""
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        val dateString = intent.getStringExtra(PreAlarmReceiver.EXTRA_DATE_STRING) ?: ""
        val isTempAlarm = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEMP_ALARM, false)

        if (isTempAlarm) {
            AlarmScheduler.clearTestAlarmState()
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        @Suppress("DEPRECATION")
        val wakeLock = powerManager.newWakeLock(
            PowerManager.FULL_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE,
            "SmartAlarmCalendar:AlarmReceiverWakeLock"
        )
        wakeLock.acquire(15000L)

        // Fire immediately on receiver thread when color is already known (e.g. test/snooze alarms)
        // so background activity launch stays within the broadcast's active window.
        if (isTempAlarm || (initialColorHex.isNotBlank() && alarmId == -1L)) {
            triggerAlarmUi(context, alarmId, dateString, label, time, initialColorHex, defaultLabel, isTempAlarm)
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            var resolvedColorHex = initialColorHex
            try {
                if (alarmId != -1L) {
                    try {
                        val database = AppDatabase.getInstance(context)
                        if (dateString.isNotBlank()) {
                            val assignments = database.calendarDao().getAssignmentsForDateSync(dateString)
                            for (ass in assignments) {
                                val p = database.presetDao().getPresetWithAlarmsByIdSync(ass.presetId)
                                if (p != null && p.alarms.any { it.id == alarmId }) {
                                    resolvedColorHex = p.preset.colorHex
                                    break
                                }
                            }
                        }
                        if (resolvedColorHex.isBlank()) {
                            val presets = database.presetDao().getAllPresetsWithAlarmsSync()
                            for (presetWithAlarms in presets) {
                                if (presetWithAlarms.alarms.any { it.id == alarmId }) {
                                    resolvedColorHex = presetWithAlarms.preset.colorHex
                                    break
                                }
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                triggerAlarmUi(context, alarmId, dateString, label, time, resolvedColorHex, defaultLabel, false)
                AlarmScheduler.scheduleNextUpcomingPreAlarm(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun triggerAlarmUi(
        context: Context,
        alarmId: Long,
        dateString: String,
        label: String,
        time: String,
        colorHex: String,
        defaultLabel: String,
        isTempAlarm: Boolean
    ) {
        val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = "alarm_color://${System.currentTimeMillis()}/$colorHex".toUri()
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(PreAlarmReceiver.EXTRA_DATE_STRING, dateString)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_ALARM_TIME, time)
            putExtra(AlarmScheduler.EXTRA_PRESET_COLOR, colorHex)
            putExtra(AlarmScheduler.EXTRA_IS_TEMP_ALARM, isTempAlarm)
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        notificationManager.cancel(NOTIFICATION_ID)

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val requestCode = (System.currentTimeMillis() % 1000000).toInt()
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, SmartAlarmApp.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.alarm_ring_title, time))
            .setContentText(
                if (label.isNotBlank() && label != defaultLabel) {
                    label
                } else {
                    context.getString(R.string.default_alarm_msg)
                }
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 500, 500, 500))
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)

        try {
            context.startActivity(ringIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        const val NOTIFICATION_ID = 1001
    }
}
