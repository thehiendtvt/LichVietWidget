package com.lichviet.widget.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.lichviet.widget.R
import com.lichviet.widget.data.AppPreferences
import com.lichviet.widget.widget.LichVietWidgetProvider

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val prefs = AppPreferences(this)

        val spinnerCity = findViewById<Spinner>(R.id.spinner_city)
        val cbWeather = findViewById<CheckBox>(R.id.cb_show_weather)
        val cb24h = findViewById<CheckBox>(R.id.cb_24h)
        val cbCanChi = findViewById<CheckBox>(R.id.cb_can_chi)
        val seekTransparency = findViewById<SeekBar>(R.id.seek_transparency)
        val tvTransparency = findViewById<TextView>(R.id.tv_transparency_value)
        val btnSave = findViewById<Button>(R.id.btn_save)

        val cities = AppPreferences.CITIES.map { it.first }
        spinnerCity.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, cities)
        val currentIndex = cities.indexOf(prefs.cityName).coerceAtLeast(0)
        spinnerCity.setSelection(currentIndex)

        cbWeather.isChecked = prefs.showWeather
        cb24h.isChecked = prefs.use24Hour
        cbCanChi.isChecked = prefs.showCanChi
        seekTransparency.progress = prefs.transparency
        tvTransparency.text = "${prefs.transparency}%"

        seekTransparency.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvTransparency.text = "$progress%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnSave.setOnClickListener {
            val selected = spinnerCity.selectedItemPosition
            val city = AppPreferences.CITIES[selected]
            prefs.cityName = city.first
            prefs.latitude = city.second
            prefs.longitude = city.third
            prefs.showWeather = cbWeather.isChecked
            prefs.use24Hour = cb24h.isChecked
            prefs.showCanChi = cbCanChi.isChecked
            prefs.transparency = seekTransparency.progress

            LichVietWidgetProvider.updateAll(this)
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
