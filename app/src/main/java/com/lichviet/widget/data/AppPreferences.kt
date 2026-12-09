package com.lichviet.widget.data

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("lichviet_prefs", Context.MODE_PRIVATE)

    var cityName: String
        get() = prefs.getString("city_name", "Đà Nẵng") ?: "Đà Nẵng"
        set(value) = prefs.edit().putString("city_name", value).apply()

    var latitude: Double
        get() = prefs.getFloat("lat", 16.0544f).toDouble()
        set(value) = prefs.edit().putFloat("lat", value.toFloat()).apply()

    var longitude: Double
        get() = prefs.getFloat("lon", 108.2022f).toDouble()
        set(value) = prefs.edit().putFloat("lon", value.toFloat()).apply()

    var showWeather: Boolean
        get() = prefs.getBoolean("show_weather", true)
        set(value) = prefs.edit().putBoolean("show_weather", value).apply()

    var use24Hour: Boolean
        get() = prefs.getBoolean("use_24h", true)
        set(value) = prefs.edit().putBoolean("use_24h", value).apply()

    var showCanChi: Boolean
        get() = prefs.getBoolean("show_can_chi", true)
        set(value) = prefs.edit().putBoolean("show_can_chi", value).apply()

    var transparency: Int // 0-100, higher = more transparent
        get() = prefs.getInt("transparency", 75)
        set(value) = prefs.edit().putInt("transparency", value.coerceIn(0, 100)).apply()

    var useCurrentLocation: Boolean
        get() = prefs.getBoolean("use_location", false)
        set(value) = prefs.edit().putBoolean("use_location", value).apply()

    companion object {
        // Common Vietnamese cities
        val CITIES = listOf(
            Triple("Đà Nẵng", 16.0544, 108.2022),
            Triple("Hà Nội", 21.0285, 105.8542),
            Triple("TP. Hồ Chí Minh", 10.8231, 106.6297),
            Triple("Huế", 16.4637, 107.5909),
            Triple("Hải Phòng", 20.8449, 106.6881),
            Triple("Cần Thơ", 10.0452, 105.7469),
            Triple("Nha Trang", 12.2388, 109.1967),
            Triple("Vũng Tàu", 10.3460, 107.0843)
        )
    }
}
