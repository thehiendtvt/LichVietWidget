package com.lichviet.widget.weather

data class WeatherResponse(
    val current: CurrentWeather?,
    val daily: DailyWeather?,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class CurrentWeather(
    val temperature_2m: Double? = null,
    val relative_humidity_2m: Int? = null,
    val weather_code: Int? = null,
    val wind_speed_10m: Double? = null,
    val precipitation: Double? = null,
    val is_day: Int? = null
)

data class DailyWeather(
    val temperature_2m_max: List<Double>? = null,
    val temperature_2m_min: List<Double>? = null,
    val precipitation_sum: List<Double>? = null,
    val weather_code: List<Int>? = null
)

data class WeatherUiModel(
    val temperature: Int,
    val tempMax: Int,
    val tempMin: Int,
    val humidity: Int,
    val windSpeed: Int,
    val precipitation: Double,
    val description: String,
    val iconRes: Int,
    val cityName: String,
    val updatedAt: Long
)
