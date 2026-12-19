package com.sigma.timewidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class TimeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, manager, it) }
        scheduleNextUpdate(context)
    }

    override fun onEnabled(context: Context) {
        updateAll(context)
        scheduleNextUpdate(context)
    }

    override fun onDisabled(context: Context) {
        cancelNextUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TICK || intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            updateAll(context)
            scheduleNextUpdate(context)
        }
    }

    private fun scheduleNextUpdate(context: Context) = scheduleMinuteUpdate(context)

    companion object {
        private const val ACTION_TICK = "com.sigma.timewidget.ACTION_TICK"

        fun scheduleMinuteUpdate(context: Context) {
            val intent = Intent(context, TimeWidgetProvider::class.java).setAction(ACTION_TICK)
            val pending = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            val nextMinute = ((now / 60_000L) + 1L) * 60_000L + 250L
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                !alarm.canScheduleExactAlarms()
            ) {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending)
            } else {
                try {
                    alarm.setExact(AlarmManager.RTC_WAKEUP, nextMinute, pending)
                } catch (_: SecurityException) {
                    alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending)
                }
            }
        }

        fun cancelNextUpdate(context: Context) {
            val intent = Intent(context, TimeWidgetProvider::class.java).setAction(ACTION_TICK)
            val pending = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TimeWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences("widget_settings", Context.MODE_PRIVATE)
            val theme = prefs.getString("theme", "neon") ?: "neon"
            val opacity = prefs.getInt("opacity", 90).coerceIn(45, 100)
            val showDate = prefs.getBoolean("show_date", true)
            val use24 = prefs.getBoolean("24h", true)
            val now = ZonedDateTime.now(ZoneId.of("Europe/Minsk"))
            val timePattern = if (use24) "HH:mm" else "hh:mm a"
            val time = now.format(DateTimeFormatter.ofPattern(timePattern, Locale("ru")))
            val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale("ru")))
                .replaceFirstChar { it.uppercase(Locale("ru")) }

            val textColor: Int
            val locationColor: Int
            val startColor: Int
            val endColor: Int
            val accentColor: Int
            val iconBackgroundRes: Int
            when (theme) {
                "minimal" -> {
                    textColor = Color.rgb(20, 33, 61)
                    locationColor = Color.rgb(74, 91, 125)
                    startColor = Color.rgb(242, 246, 255)
                    endColor = Color.rgb(218, 231, 255)
                    accentColor = Color.rgb(77, 141, 255)
                    iconBackgroundRes = R.drawable.widget_icon_bg_minimal
                }
                "glass" -> {
                    textColor = Color.WHITE
                    locationColor = Color.rgb(216, 238, 255)
                    startColor = Color.rgb(28, 92, 138)
                    endColor = Color.rgb(16, 45, 85)
                    accentColor = Color.rgb(91, 218, 255)
                    iconBackgroundRes = R.drawable.widget_icon_bg_glass
                }
                "retro" -> {
                    textColor = Color.rgb(181, 255, 199)
                    locationColor = Color.rgb(120, 221, 151)
                    startColor = Color.rgb(7, 27, 18)
                    endColor = Color.rgb(12, 57, 34)
                    accentColor = Color.rgb(57, 216, 121)
                    iconBackgroundRes = R.drawable.widget_icon_bg_retro
                }
                else -> {
                    textColor = Color.rgb(245, 242, 255)
                    locationColor = Color.rgb(216, 225, 255)
                    startColor = Color.rgb(17, 27, 85)
                    endColor = Color.rgb(41, 16, 79)
                    accentColor = Color.rgb(112, 90, 255)
                    iconBackgroundRes = R.drawable.widget_icon_bg
                }
            }

            val background = createWidgetBackground(startColor, endColor, accentColor, opacity)
            val views = RemoteViews(context.packageName, R.layout.time_widget).apply {
                setImageViewBitmap(R.id.widget_background, background)
                setTextViewText(R.id.widget_time, time)
                setTextViewText(R.id.widget_date, date)
                setViewVisibility(R.id.widget_date, if (showDate) android.view.View.VISIBLE else android.view.View.GONE)
                setTextViewText(R.id.widget_location, "Беларусь · Europe/Minsk")
                setViewVisibility(R.id.widget_location, android.view.View.VISIBLE)
                setTextColor(R.id.widget_time, textColor)
                setTextColor(R.id.widget_date, textColor)
                setTextColor(R.id.widget_location, locationColor)
                setInt(R.id.widget_accent, "setBackgroundResource", iconBackgroundRes)
                setTextViewText(R.id.widget_accent, "◷")
            }
            manager.updateAppWidget(id, views)
        }

        private fun createWidgetBackground(start: Int, end: Int, accent: Int, opacity: Int): Bitmap {
            val width = 900
            val height = 260
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val alpha = opacity * 255 / 100
            val startWithAlpha = Color.argb(alpha, Color.red(start), Color.green(start), Color.blue(start))
            val endWithAlpha = Color.argb(alpha, Color.red(end), Color.green(end), Color.blue(end))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), startWithAlpha, endWithAlpha, Shader.TileMode.CLAMP)
            }
            val bounds = RectF(2f, 2f, width - 2f, height - 2f)
            canvas.drawRoundRect(bounds, 46f, 46f, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 5f
            paint.color = Color.argb((alpha * 0.72f).toInt(), Color.red(accent), Color.green(accent), Color.blue(accent))
            canvas.drawRoundRect(bounds, 46f, 46f, paint)
            return bitmap
        }
    }
}
