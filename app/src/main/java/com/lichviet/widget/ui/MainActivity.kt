package com.lichviet.widget.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.lichviet.widget.BuildConfig
import com.lichviet.widget.R
import com.lichviet.widget.data.AppPreferences
import com.lichviet.widget.lunar.VietnameseLunarCalendar
import com.lichviet.widget.weather.WeatherRepository
import com.lichviet.widget.widget.LichVietWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = AppPreferences(this)
        val tvGuide = findViewById<TextView>(R.id.tv_guide)
        val tvLunar = findViewById<TextView>(R.id.tv_today_lunar)
        val tvVersion = findViewById<TextView>(R.id.tv_version)
        val btnSettings = findViewById<Button>(R.id.btn_settings)
        val btnRefresh = findViewById<Button>(R.id.btn_refresh)

        tvGuide.text = getString(R.string.add_widget_steps)

        val cal = Calendar.getInstance()
        val lunar = VietnameseLunarCalendar.solarToLunar(
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
        val canChi = VietnameseLunarCalendar.getCanChiDayFromSolar(
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
        tvLunar.text = "Hôm nay: ${lunar.day}/${lunar.month} ÂL · $canChi (${VietnameseLunarCalendar.getCanChiYear(lunar.year)})"

        tvVersion.text = getString(R.string.version, BuildConfig.VERSION_NAME)

        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        btnRefresh.setOnClickListener {
            CoroutineScope(Dispatchers.IO).launch {
                val repo = WeatherRepository(this@MainActivity)
                repo.fetchWeather(prefs.latitude, prefs.longitude, prefs.cityName)
                LichVietWidgetProvider.updateAll(this@MainActivity)
            }
        }
    }
}
