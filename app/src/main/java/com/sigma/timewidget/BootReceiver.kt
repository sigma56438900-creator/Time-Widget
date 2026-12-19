package com.sigma.timewidget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, TimeWidgetProvider::class.java)
        )
        if (ids.isNotEmpty()) {
            TimeWidgetProvider.updateAll(context)
            TimeWidgetProvider.scheduleMinuteUpdate(context)
        }
    }
}
