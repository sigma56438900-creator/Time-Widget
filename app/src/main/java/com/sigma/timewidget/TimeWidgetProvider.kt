package com.sigma.timewidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class TimeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { updateWidget(context, manager, it) }
        scheduleNextUpdate(context)
    }

    override fun onEnabled(context: Context) {
        scheduleNextUpdate(context)
    }

    override fun onDisabled(context: Context) {
        val intent = Intent(context, TimeWidgetProvider::class.java).setAction(ACTION_TICK)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TICK) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, TimeWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
            if (ids.isNotEmpty()) scheduleNextUpdate(context)
        }
    }

    private fun scheduleNextUpdate(context: Context) {
        val intent = Intent(context, TimeWidgetProvider::class.java).setAction(ACTION_TICK)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setRepeating(
            AlarmManager.RTC,
            System.currentTimeMillis() + 60_000L,
            60_000L,
            pending
        )
    }

    companion object {
        private const val ACTION_TICK = "com.sigma.timewidget.ACTION_TICK"

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val now = ZonedDateTime.now(ZoneId.of("Europe/Minsk"))
            val time = now.format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale("ru")))
            val date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("ru")))
            val views = RemoteViews(context.packageName, R.layout.time_widget).apply {
                setTextViewText(R.id.widget_time, time)
                setTextViewText(R.id.widget_date, date.replaceFirstChar { it.uppercase(Locale("ru")) } + " · Беларусь")
            }
            manager.updateAppWidget(id, views)
        }
    }
}
