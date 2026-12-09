package com.lichviet.widget

import android.app.Application
import com.lichviet.widget.weather.WeatherUpdateWorker

class LichVietApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WeatherUpdateWorker.enqueue(this)
    }
}
