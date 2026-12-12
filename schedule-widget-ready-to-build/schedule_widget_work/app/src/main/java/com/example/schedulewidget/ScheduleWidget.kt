package com.example.schedulewidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        val state = Schedule.widgetState(Calendar.getInstance())

        val rowIds = intArrayOf(
            R.id.upcoming_1,
            R.id.upcoming_2,
            R.id.upcoming_3,
            R.id.upcoming_4,
            R.id.upcoming_5,
            R.id.upcoming_6,
            R.id.upcoming_7
        )

        for (widgetId in ids) {
            val views = RemoteViews(
                context.packageName,
                R.layout.widget_schedule
            )

            views.setTextViewText(R.id.day_title, state.dayTitle)
            views.setTextViewText(R.id.status, state.status)
            views.setTextViewText(R.id.mood, state.mood)
            views.setTextViewText(R.id.subject, state.subject)
            views.setTextViewText(R.id.room, state.room)
            views.setTextViewText(R.id.time, state.time)

            views.setProgressBar(
                R.id.progress,
                100,
                state.progress,
                false
            )

            views.setTextViewText(
                R.id.progress_label,
                state.progressLabel
            )

            views.setTextViewText(
                R.id.upcoming_header,
                state.upcomingHeader
            )

            val displayRows = if (state.upcomingRows.isEmpty()) {
                listOf(
                    if (state.status == "ВЫХОДНОЙ") {
                        "Можно отдыхать 🌙"
                    } else {
                        "На сегодня всё"
                    }
                )
            } else {
                state.upcomingRows
            }

            for (index in rowIds.indices) {
                if (index < displayRows.size) {
                    views.setViewVisibility(
                        rowIds[index],
                        View.VISIBLE
                    )
                    views.setTextViewText(
                        rowIds[index],
                        displayRows[index]
                    )
                } else {
                    views.setViewVisibility(
                        rowIds[index],
                        View.GONE
                    )
                }
            }

            val updateIntent = Intent(
                context,
                ScheduleWidget::class.java
            ).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_IDS,
                    intArrayOf(widgetId)
                )
            }

            val click = PendingIntent.getBroadcast(
                context,
                widgetId,
                updateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.root, click)

            manager.updateAppWidget(widgetId, views)
        }

        val allIds = manager.getAppWidgetIds(
            ComponentName(context, ScheduleWidget::class.java)
        )

        if (allIds.isNotEmpty()) {
            val intent = Intent(
                context,
                ScheduleWidget::class.java
            ).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_IDS,
                    allIds
                )
            }

            val pending = PendingIntent.getBroadcast(
                context,
                999,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )

            val alarm = context.getSystemService(
                Context.ALARM_SERVICE
            ) as AlarmManager

            alarm.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                state.nextUpdate,
                pending
            )
        }
    }
}
