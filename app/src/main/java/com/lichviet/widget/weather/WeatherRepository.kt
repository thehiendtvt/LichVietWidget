package com.lichviet.widget.weather

import android.content.Context
import com.google.gson.Gson
import com.lichviet.widget.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class WeatherRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val prefs = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)

    suspend fun fetchWeather(lat: Double, lon: Double, cityName: String): Result<WeatherUiModel> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.open-meteo.com/v1/forecast" +
                        "?latitude=$lat&longitude=$lon" +
                        "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,precipitation,is_day" +
                        "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code" +
                        "&timezone=Asia%2FHo_Chi_Minh&forecast_days=1"

                val request = Request.Builder().url(url).get().build()
                val response = client.newCall(request).execute()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("HTTP ${response.code}"))
                }
                val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
                val parsed = gson.fromJson(body, WeatherResponse::class.java)

                val current = parsed.current ?: return@withContext Result.failure(Exception("No current"))
                val daily = parsed.daily

                val ui = WeatherUiModel(
                    temperature = current.temperature_2m?.toInt() ?: 0,
                    tempMax = daily?.temperature_2m_max?.firstOrNull()?.toInt() ?: 0,
                    tempMin = daily?.temperature_2m_min?.firstOrNull()?.toInt() ?: 0,
                    humidity = current.relative_humidity_2m ?: 0,
                    windSpeed = current.wind_speed_10m?.toInt() ?: 0,
                    precipitation = current.precipitation ?: 0.0,
                    description = weatherCodeToVietnamese(current.weather_code ?: 0),
                    iconRes = weatherCodeToIcon(current.weather_code ?: 0, current.is_day == 1),
                    cityName = cityName,
                    updatedAt = System.currentTimeMillis()
                )
                cacheWeather(ui)
                Result.success(ui)
            } catch (e: Exception) {
                // Fallback to cache
                getCachedWeather()?.let { Result.success(it) }
                    ?: Result.failure(e)
            }
        }

    fun cacheWeather(model: WeatherUiModel) {
        prefs.edit()
            .putInt("temp", model.temperature)
            .putInt("tempMax", model.tempMax)
            .putInt("tempMin", model.tempMin)
            .putInt("humidity", model.humidity)
            .putInt("wind", model.windSpeed)
            .putFloat("precip", model.precipitation.toFloat())
            .putString("desc", model.description)
            .putInt("icon", model.iconRes)
            .putString("city", model.cityName)
            .putLong("updated", model.updatedAt)
            .apply()
    }

    fun getCachedWeather(): WeatherUiModel? {
        if (!prefs.contains("temp")) return null
        return WeatherUiModel(
            temperature = prefs.getInt("temp", 0),
            tempMax = prefs.getInt("tempMax", 0),
            tempMin = prefs.getInt("tempMin", 0),
            humidity = prefs.getInt("humidity", 0),
            windSpeed = prefs.getInt("wind", 0),
            precipitation = prefs.getFloat("precip", 0f).toDouble(),
            description = prefs.getString("desc", "") ?: "",
            iconRes = prefs.getInt("icon", R.drawable.ic_weather_cloudy),
            cityName = prefs.getString("city", "Đà Nẵng") ?: "Đà Nẵng",
            updatedAt = prefs.getLong("updated", 0L)
        )
    }

    companion object {
        fun weatherCodeToVietnamese(code: Int): String = when (code) {
            0 -> "Trời quang"
            1 -> "Ít mây"
            2 -> "Mây rải rác"
            3 -> "Nhiều mây"
            45, 48 -> "Sương mù"
            51, 53, 55 -> "Mưa phùn"
            56, 57 -> "Mưa phùn đóng băng"
            61 -> "Mưa nhẹ"
            63 -> "Mưa vừa"
            65 -> "Mưa lớn"
            66, 67 -> "Mưa đóng băng"
            71, 73, 75 -> "Tuyết"
            77 -> "Hạt tuyết"
            80, 81, 82 -> "Mưa rào"
            85, 86 -> "Mưa tuyết"
            95 -> "Dông"
            96, 99 -> "Dông kèm mưa đá"
            else -> "Không xác định"
        }

        fun weatherCodeToIcon(code: Int, isDay: Boolean): Int {
            return when (code) {
                0 -> if (isDay) R.drawable.ic_weather_sunny else R.drawable.ic_weather_clear_night
                1, 2 -> R.drawable.ic_weather_partly_cloudy
                3 -> R.drawable.ic_weather_cloudy
                45, 48 -> R.drawable.ic_weather_fog
                51, 53, 55, 61, 63, 65, 80, 81, 82 -> R.drawable.ic_weather_rain
                95, 96, 99 -> R.drawable.ic_weather_thunder
                else -> R.drawable.ic_weather_cloudy
            }
        }
    }
}
