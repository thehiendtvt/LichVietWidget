package com.lichviet.widget.lunar

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Thuật toán chuyển đổi Dương lịch ↔ Âm lịch Việt Nam
 * dựa trên công thức thiên văn của Hồ Ngọc Đức (UTC+7).
 * Phạm vi chính xác: ~1800–2199.
 */
object VietnameseLunarCalendar {

    data class LunarDate(
        val day: Int,
        val month: Int,
        val year: Int,
        val isLeapMonth: Boolean = false
    ) {
                fun toDisplayString(showCanChi: Boolean = false): String {
            val leap = if (isLeapMonth) " nhuận" else ""
            return "$day/${month}$leap ÂL"
        }

        fun toDisplayStringWithCanChi(solarDay: Int, solarMonth: Int, solarYear: Int): String {
            val leap = if (isLeapMonth) " nhuận" else ""
            val canChi = VietnameseLunarCalendar.getCanChiDayFromSolar(solarDay, solarMonth, solarYear)
            return "$day/${month}$leap ÂL · $canChi"
        }
    }

    private const val PI_VAL = PI
    private const val TZ = 7.0 // Vietnam

    fun solarToLunar(day: Int, month: Int, year: Int, timeZone: Double = TZ): LunarDate {
        val dayNumber = jdFromDate(day, month, year)
        val k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt()
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, timeZone)
        }

        var a11 = getLunarMonth11(year, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = year
            a11 = getLunarMonth11(year - 1, timeZone)
        } else {
            lunarYear = year + 1
            b11 = getLunarMonth11(year + 1, timeZone)
        }

        val lunarDay = (dayNumber - monthStart + 1).toInt()
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) lunarLeap = true
            }
        }
        if (lunarMonth > 12) {
            lunarMonth -= 12
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1
        }

        return LunarDate(lunarDay, lunarMonth, lunarYear, lunarLeap)
    }

    // Can Chi
    private val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    private val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")

    fun getCanChiYear(lunarYear: Int): String {
        // Năm 1984 = Giáp Tý (index 0)
        val canIndex = (lunarYear + 6) % 10
        val chiIndex = (lunarYear + 8) % 12
        return "${CAN[canIndex]} ${CHI[chiIndex]}"
    }

    fun getCanChiDay(jd: Int): String {
        val canIndex = (jd + 9) % 10
        val chiIndex = (jd + 1) % 12
        return "${CAN[canIndex]} ${CHI[chiIndex]}"
    }

    fun getCanChiDayFromSolar(day: Int, month: Int, year: Int): String {
        val jd = jdFromDate(day, month, year)
        return getCanChiDay(jd)
    }

    fun isMungMot(lunar: LunarDate): Boolean = lunar.day == 1
    fun isRam(lunar: LunarDate): Boolean = lunar.day == 15

    fun getSpecialDayLabel(lunar: LunarDate, solarDay: Int, solarMonth: Int): String? {
        if (lunar.day == 1 && lunar.month == 1) return "Tết Nguyên Đán"
        if (lunar.day == 15 && lunar.month == 1) return "Rằm tháng Giêng"
        if (lunar.day == 10 && lunar.month == 3) return "Giỗ Tổ Hùng Vương"
        if (lunar.day == 15 && lunar.month == 8) return "Tết Trung Thu"
        if (solarDay == 30 && solarMonth == 4) return "Giải phóng miền Nam"
        if (solarDay == 1 && solarMonth == 5) return "Quốc tế Lao động"
        if (solarDay == 2 && solarMonth == 9) return "Quốc khánh"
        if (isMungMot(lunar)) return "Mùng 1"
        if (isRam(lunar)) return "Rằm"
        return null
    }

    // ===== Astronomical helpers (Ho Ngoc Duc) =====

    private fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = floor((14 - mm) / 12.0).toInt()
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + floor((153 * m + 2) / 5.0).toInt() + 365 * y +
                floor(y / 4.0).toInt() - floor(y / 100.0).toInt() + floor(y / 400.0).toInt() - 32045
        if (jd < 2299161) {
            jd = dd + floor((153 * m + 2) / 5.0).toInt() + 365 * y + floor(y / 4.0).toInt() - 32083
        }
        return jd
    }

    private fun getNewMoonDay(k: Int, timeZone: Double): Int {
        return floor(newMoon(k) + 0.5 + timeZone / 24.0).toInt()
    }

    private fun newMoon(k: Int): Double {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI_VAL / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        val c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        val c2 = -0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        val c3 = -0.0004 * sin(dr * 3 * mpr) + 0.0104 * sin(dr * 2 * f)
        val c4 = -0.0051 * sin(dr * (m + mpr)) - 0.0074 * sin(dr * (m - mpr))
        val c5 = 0.0004 * sin(dr * (2 * f + m)) - 0.0004 * sin(dr * (2 * f - m))
        val c6 = -0.0006 * sin(dr * (2 * f + mpr)) + 0.0010 * sin(dr * (2 * f - mpr))
        val c7 = 0.0005 * sin(dr * (2 * mpr + m))
        val deltaT = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        return jd1 + c1 + c2 + c3 + c4 + c5 + c6 + c7 - deltaT
    }

    private fun sunLongitude(jdn: Double): Double {
        val t = (jdn - 2451545.0) / 36525.0
        val t2 = t * t
        val dr = PI_VAL / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = l0 + dl
        l *= dr
        l -= PI_VAL * 2 * floor(l / (PI_VAL * 2))
        return l
    }

    private fun getSunLongitude(dayNumber: Int, timeZone: Double): Int {
        return floor(sunLongitude(dayNumber - 0.5 - timeZone / 24.0) / PI_VAL * 6).toInt()
    }

    private fun getLunarMonth11(year: Int, timeZone: Double): Int {
        val off = jdFromDate(31, 12, year) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Double): Int {
        val k = floor(0.5 + (a11 - 2415021.076998695) / 29.530588853).toInt()
        var last = 0
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }
}
