package com.lichviet.widget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.lichviet.widget.R
import com.lichviet.widget.data.AppPreferences
import com.lichviet.widget.lunar.VietnameseLunarCalendar
import com.lichviet.widget.ui.MainActivity
import com.lichviet.widget.weather.WeatherRepository
import com.lichviet.widget.weather.WeatherUpdateWorker
import java.util.Calendar
import java.util.Locale

/**
 * Tối ưu cho HyperOS 4 (Rust HyperCore):
 * - Process riêng :widgetProvider (theo chuẩn Xiaomi)
 * - Không gọi mạng trong onUpdate
 * - Chỉ đọc cache SharedPreferences
 * - Locale hệ thống (tiếng máy người dùng)
 */
class LichVietWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, id)
        }
        WeatherUpdateWorker.enqueue(context)
    }

    override fun onEnabled(context: Context) {
        WeatherUpdateWorker.enqueue(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_REFRESH ||
            action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            action == "miui.appwidget.action.APPWIDGET_UPDATE"
        ) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                ?: mgr.getAppWidgetIds(ComponentName(context, LichVietWidgetProvider::class.java))
            onUpdate(context, mgr, ids)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.lichviet.widget.ACTION_REFRESH"

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, LichVietWidgetProvider::class.java))
            for (id in ids) {
                updateAppWidget(context, mgr, id)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_lich_viet_4x2)
            val prefs = AppPreferences(context)
            val calendar = Calendar.getInstance()
            val day = calendar.get(Calendar.DAY_OF_MONTH)
            val month = calendar.get(Calendar.MONTH) + 1
            val year = calendar.get(Calendar.YEAR)

            // Locale hệ thống (HyperOS / máy người dùng)
            val locale = Locale.getDefault()

            if (prefs.use24Hour) {
                views.setCharSequence(R.id.tv_clock, "setFormat24Hour", "HH:mm")
                views.setCharSequence(R.id.tv_clock, "setFormat12Hour", "HH:mm")
            } else {
                views.setCharSequence(R.id.tv_clock, "setFormat12Hour", "h:mm")
                views.setCharSequence(R.id.tv_clock, "setFormat24Hour", "h:mm")
            }

            val dayOfWeek = calendar.getDisplayName(
                Calendar.DAY_OF_WEEK, Calendar.SHORT, locale
            ) ?: ""
            val solarStr = "$dayOfWeek, ${"%02d/%02d/%d".format(day, month, year)}"
            views.setTextViewText(R.id.tv_solar_date, solarStr)

            val lunar = VietnameseLunarCalendar.solarToLunar(day, month, year)
            val canChi = VietnameseLunarCalendar.getCanChiDayFromSolar(day, month, year)
            val leap = if (lunar.isLeapMonth) " +" else ""
            val lunarText = if (prefs.showCanChi) {
                "${lunar.day}/${lunar.month}$leap · $canChi"
            } else {
                "${lunar.day}/${lunar.month}$leap ÂL"
            }
            views.setTextViewText(R.id.tv_lunar_date, lunarText)

            val special = VietnameseLunarCalendar.getSpecialDayLabel(lunar, day, month)
            if (special != null) {
                views.setViewVisibility(R.id.tv_special_day, View.VISIBLE)
                views.setTextViewText(R.id.tv_special_day, special)
            } else {
                views.setViewVisibility(R.id.tv_special_day, View.GONE)
            }

            if (prefs.showWeather) {
                views.setViewVisibility(R.id.right_panel, View.VISIBLE)
                val cached = WeatherRepository(context).getCachedWeather()
                if (cached != null) {
                    views.setTextViewText(R.id.tv_temperature, "${cached.temperature}°")
                    views.setTextViewText(R.id.tv_weather_desc, cached.description)
                    views.setTextViewText(R.id.tv_temp_range, "↑${cached.tempMax}° ↓${cached.tempMin}°")
                    views.setTextViewText(
                        R.id.tv_weather_details,
                        "${cached.humidity}% · ${cached.windSpeed} km/h"
                    )
                    views.setImageViewResource(R.id.iv_weather_icon, cached.iconRes)
                } else {
                    views.setTextViewText(R.id.tv_temperature, "--°")
                    views.setTextViewText(R.id.tv_weather_desc, "…")
                    views.setTextViewText(R.id.tv_temp_range, "")
                    views.setTextViewText(R.id.tv_weather_details, "")
                    views.setImageViewResource(R.id.iv_weather_icon, R.drawable.ic_weather_partly_cloudy)
                }
            } else {
                views.setViewVisibility(R.id.right_panel, View.GONE)
            }

            val click = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 0, click,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
