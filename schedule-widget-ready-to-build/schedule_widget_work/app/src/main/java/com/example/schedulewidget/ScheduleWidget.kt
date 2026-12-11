package com.example.schedulewidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = Schedule.state(Calendar.getInstance())

        // Этот же интент: и будильник на следующее обновление, и обновление по нажатию на виджет
        val refresh = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, ScheduleWidget::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_schedule)
            v.setTextViewText(R.id.status, s.status)
            v.setTextViewText(R.id.subject, s.subject)
            v.setTextViewText(R.id.room, s.room)
            v.setTextViewText(R.id.footer, s.footer)
            if (s.countdownTo != null) {
                v.setViewVisibility(R.id.cd, View.VISIBLE)
                v.setChronometerCountDown(R.id.cd, true)
                val base = SystemClock.elapsedRealtime() + (s.countdownTo - System.currentTimeMillis())
                v.setChronometer(R.id.cd, base, null, true) // тикает сам, обновлять каждую секунду не нужно
            } else {
                v.setViewVisibility(R.id.cd, View.GONE)
            }
            v.setOnClickPendingIntent(R.id.root, refresh)
            manager.updateAppWidget(id, v)
        }

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, s.nextUpdate, refresh)
    }
}
