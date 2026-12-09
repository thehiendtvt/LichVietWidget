package com.lichviet.widget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.lichviet.widget.R
import com.lichviet.widget.data.AppPreferences
import com.lichviet.widget.lunar.VietnameseLunarCalendar
import com.lichviet.widget.ui.MainActivity
import com.lichviet.widget.weather.WeatherRepository
import com.lichviet.widget.weather.WeatherUpdateWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class LichVietWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, id)
        }
        // Schedule periodic weather update
        WeatherUpdateWorker.enqueue(context)
    }

    override fun onEnabled(context: Context) {
        WeatherUpdateWorker.enqueue(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE
        ) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, LichVietWidgetProvider::class.java))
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

            // --- Clock format ---
            if (prefs.use24Hour) {
                views.setCharSequence(R.id.tv_clock, "setFormat24Hour", "HH:mm")
                views.setCharSequence(R.id.tv_clock, "setFormat12Hour", "HH:mm")
            } else {
                views.setCharSequence(R.id.tv_clock, "setFormat12Hour", "hh:mm a")
                views.setCharSequence(R.id.tv_clock, "setFormat24Hour", "hh:mm a")
            }

            // --- Solar date ---
            val dayOfWeek = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale("vi"))
            val solarStr = "$dayOfWeek, ${String.format("%02d/%02d/%d", day, month, year)}"
            views.setTextViewText(R.id.tv_solar_date, solarStr)

            // --- Lunar date (offline accurate) ---
            val lunar = VietnameseLunarCalendar.solarToLunar(day, month, year)
            val canChi = VietnameseLunarCalendar.getCanChiDayFromSolar(day, month, year)
            val lunarText = if (prefs.showCanChi) {
                val leap = if (lunar.isLeapMonth) " nhuận" else ""
                "${lunar.day}/${lunar.month}$leap ÂL · $canChi"
            } else {
                val leap = if (lunar.isLeapMonth) " nhuận" else ""
                "${lunar.day}/${lunar.month}$leap ÂL"
            }
            views.setTextViewText(R.id.tv_lunar_date, lunarText)

            // --- Special day ---
            val special = VietnameseLunarCalendar.getSpecialDayLabel(lunar, day, month)
            if (special != null) {
                views.setViewVisibility(R.id.tv_special_day, View.VISIBLE)
                views.setTextViewText(R.id.tv_special_day, special)
            } else {
                views.setViewVisibility(R.id.tv_special_day, View.GONE)
            }

            // --- Transparency of background ---
            val alpha = ((100 - prefs.transparency) * 255 / 100).coerceIn(0, 255)
            // We use a solid color with alpha via setInt on background if needed
            // For shape drawable we keep fixed; advanced alpha can be set via ImageView overlay

            // --- Weather ---
            if (prefs.showWeather) {
                views.setViewVisibility(R.id.right_panel, View.VISIBLE)
                val repo = WeatherRepository(context)
                val cached = repo.getCachedWeather()
                if (cached != null) {
                    bindWeather(views, cached)
                } else {
                    views.setTextViewText(R.id.tv_temperature, "--°")
                    views.setTextViewText(R.id.tv_weather_desc, "Đang tải…")
                    views.setTextViewText(R.id.tv_temp_range, "")
                    views.setTextViewText(R.id.tv_weather_details, prefs.cityName)
                }
                // Trigger async refresh
                CoroutineScope(Dispatchers.IO).launch {
                    val result = repo.fetchWeather(prefs.latitude, prefs.longitude, prefs.cityName)
                    result.onSuccess { model ->
                        val updatedViews = RemoteViews(context.packageName, R.layout.widget_lich_viet_4x2)
                        // Re-apply all static data + new weather
                        updateAppWidget(context, appWidgetManager, appWidgetId) // safe recursive update via cache
                    }
                }
            } else {
                views.setViewVisibility(R.id.right_panel, View.GONE)
            }

            // Click → open MainActivity
            val intent = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun bindWeather(views: RemoteViews, model: com.lichviet.widget.weather.WeatherUiModel) {
            views.setTextViewText(R.id.tv_temperature, "${model.temperature}°")
            views.setTextViewText(R.id.tv_weather_desc, model.description)
            views.setTextViewText(R.id.tv_temp_range, "↑${model.tempMax}°  ↓${model.tempMin}°")
            val details = "Độ ẩm ${model.humidity}% · Gió ${model.windSpeed} km/h\n${model.cityName}"
            views.setTextViewText(R.id.tv_weather_details, details)
            views.setImageViewResource(R.id.iv_weather_icon, model.iconRes)
        }
    }
}
