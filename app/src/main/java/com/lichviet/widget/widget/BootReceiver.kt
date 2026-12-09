package com.lichviet.widget.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lichviet.widget.weather.WeatherUpdateWorker

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            WeatherUpdateWorker.enqueue(context)
            LichVietWidgetProvider.updateAll(context)
        }
    }
}
