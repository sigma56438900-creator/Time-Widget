package com.sigma.timewidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }
        val title = TextView(this).apply {
            text = "Time Widget"
            textSize = 30f
            gravity = Gravity.CENTER
        }
        val clock = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
            text = currentTime()
        }
        val addButton = Button(this).apply {
            text = "Добавить виджет"
            setOnClickListener {
                val manager = AppWidgetManager.getInstance(this@MainActivity)
                val provider = ComponentName(this@MainActivity, TimeWidgetProvider::class.java)
                if (android.os.Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(provider, null, null)
                } else {
                    clock.text = "Откройте список виджетов и выберите Time Widget"
                }
            }
        }
        layout.addView(title)
        layout.addView(clock)
        layout.addView(addButton)
        setContentView(layout)
    }

    private fun currentTime(): String {
        val now = ZonedDateTime.now(ZoneId.of("Europe/Minsk"))
        return now.format(DateTimeFormatter.ofPattern("HH:mm:ss\ndd MMMM yyyy", Locale("ru")))
    }
}
