package com.warbodi.smartalarmcalendar.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.warbodi.smartalarmcalendar.R
import com.warbodi.smartalarmcalendar.SmartAlarmApp

class PreAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        val dateString = intent.getStringExtra(EXTRA_DATE_STRING) ?: ""
        val time = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TIME) ?: ""

        if (alarmId == -1L || dateString.isBlank()) return

        showPreAlarmNotification(context, alarmId, dateString, time)
    }

    companion object {
        const val PRE_ALARM_NOTIFICATION_ID = 2001
        const val EXTRA_DATE_STRING = "extra_date_string"

        fun showPreAlarmNotification(
            context: Context,
            alarmId: Long,
            dateString: String,
            time: String
        ) {
            val prefs = context.getSharedPreferences("smart_alarm_prefs", Context.MODE_PRIVATE)
            val enablePreAlarm = prefs.getBoolean("enable_pre_alarm", true)
            if (!enablePreAlarm) return

            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    SmartAlarmApp.PRE_ALARM_CHANNEL_ID,
                    context.getString(R.string.notif_channel_pre_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notif_channel_pre_desc)
                    setSound(null, null)
                    enableVibration(false)
                    vibrationPattern = longArrayOf(0L)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                notificationManager.createNotificationChannel(channel)
            }

            val dismissIntent = Intent(context, DismissEarlyReceiver::class.java).apply {
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_DATE_STRING, dateString)
                putExtra(AlarmScheduler.EXTRA_ALARM_TIME, time)
            }

            val dismissPendingIntent = PendingIntent.getBroadcast(
                context,
                (dateString.hashCode() * 37 + alarmId.hashCode()),
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val rv = RemoteViews(context.packageName, R.layout.notification_pre_alarm)
            rv.setTextViewText(R.id.tv_notif_title, context.getString(R.string.next_alarm_title, time))
            rv.setTextViewText(R.id.tv_notif_subtitle, context.getString(R.string.alarm_subtitle))
            rv.setTextViewText(R.id.btn_notif_dismiss, context.getString(R.string.dismiss_action))
            rv.setOnClickPendingIntent(R.id.btn_notif_dismiss, dismissPendingIntent)

            val notification = NotificationCompat.Builder(context, SmartAlarmApp.PRE_ALARM_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setCustomContentView(rv)
                .setCustomHeadsUpContentView(rv)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setSound(null)
                .setVibrate(longArrayOf(0L))
                .setOngoing(true)
                .setAutoCancel(false)
                .build()

            notificationManager.notify(PRE_ALARM_NOTIFICATION_ID, notification)
        }
    }
}
