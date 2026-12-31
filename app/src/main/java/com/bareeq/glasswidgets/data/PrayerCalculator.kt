package com.bareeq.glasswidgets.data

import com.bareeq.glasswidgets.core.ArabicUtils
import com.bareeq.glasswidgets.core.PrayerMethod
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

data class PrayerEntry(
    val key: String,
    val nameAr: String,
    val minutesFromMidnight: Int,
    val hour24: Int,
    val minute: Int
)

data class PrayerSchedule(
    val entries: List<PrayerEntry>,
    val nextPrayer: PrayerEntry,
    val nextIsTomorrow: Boolean,
    val remainingSeconds: Long
) {
    fun countdownFormatted(arabicDigits: Boolean): String {
        val s = remainingSeconds.coerceAtLeast(0L)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return ArabicUtils.digits(String.format("%02d:%02d:%02d", h, m, sec), arabicDigits)
    }
}

object PrayerCalculator {

    private fun fixAngle(a: Double): Double = (a - 360.0 * floor(a / 360.0))
    private fun fixHour(h: Double): Double = (h - 24.0 * floor(h / 24.0))
    private fun dtr(d: Double) = Math.toRadians(d)
    private fun rtd(r: Double) = Math.toDegrees(r)

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(dtr(g)) + 0.020 * sin(dtr(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = rtd(atan2(cos(dtr(e)) * sin(dtr(l)), cos(dtr(l)))) / 15.0
        val decl = rtd(asin(sin(dtr(e)) * sin(dtr(l))))
        val eqt = q / 15.0 - fixHour(ra)
        return decl to eqt
    }

    private fun midDay(jd: Double, t: Double): Double {
        val eqt = sunPosition(jd + t).second
        return fixHour(12.0 - eqt)
    }

    private fun sunAngleTime(jd: Double, lat: Double, angle: Double, t: Double, ccw: Boolean): Double {
        val decl = sunPosition(jd + t).first
        val noon = midDay(jd, t)
        val cosH = (-sin(dtr(angle)) - sin(dtr(decl)) * sin(dtr(lat))) / (cos(dtr(decl)) * cos(dtr(lat)))
        if (cosH < -1.0 || cosH > 1.0) return noon
        val ha = rtd(acos(cosH)) / 15.0
        return noon + if (ccw) -ha else ha
    }

    private fun asrTime(jd: Double, lat: Double, t: Double, factor: Double = 1.0): Double {
        val decl = sunPosition(jd + t).first
        val angle = -rtd(atan(1.0 / (factor + tan(abs(dtr(lat - decl))))))
        return sunAngleTime(jd, lat, angle, t, false)
    }

    private fun toEntry(key: String, nameAr: String, hours: Double): PrayerEntry {
        val roundedMin = ((fixHour(hours) * 60.0).roundToInt()) % 1440
        val safeMin = if (roundedMin < 0) roundedMin + 1440 else roundedMin
        return PrayerEntry(key, nameAr, safeMin, safeMin / 60, safeMin % 60)
    }

    fun computeForDate(city: CityInfo, method: PrayerMethod, cal: Calendar): List<PrayerEntry> {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val offsetHours = tz.getOffset(cal.timeInMillis) / 3600000.0
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val jd = julianDate(y, m, d) - city.lon / (15.0 * 24.0)

        val dhuhr = midDay(jd, 0.5)
        val sunrise = sunAngleTime(jd, city.lat, 0.833, 0.25, true)
        val sunset = sunAngleTime(jd, city.lat, 0.833, 0.75, false)
        val fajr = sunAngleTime(jd, city.lat, method.fajrAngle, 0.20, true)
        val asr = asrTime(jd, city.lat, 0.62, 1.0)
        val isha = if (method.ishaFixedMinutes != null) {
            sunset + method.ishaFixedMinutes / 60.0
        } else {
            sunAngleTime(jd, city.lat, method.ishaAngle, 0.82, false)
        }

        val shift = offsetHours - city.lon / 15.0
        return listOf(
            toEntry("fajr", "الفجر", fajr + shift),
            toEntry("sunrise", "الشروق", sunrise + shift),
            toEntry("dhuhr", "الظهر", dhuhr + shift),
            toEntry("asr", "العصر", asr + shift),
            toEntry("maghrib", "المغرب", sunset + shift),
            toEntry("isha", "العشاء", isha + shift)
        )
    }

    fun getSchedule(city: CityInfo, method: PrayerMethod, nowMillis: Long = System.currentTimeMillis()): PrayerSchedule {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val entries = computeForDate(city, method, nowCal)
        val nowSec = nowCal.get(Calendar.HOUR_OF_DAY) * 3600L +
            nowCal.get(Calendar.MINUTE) * 60L + nowCal.get(Calendar.SECOND)

        val fard = entries.filter { it.key != "sunrise" }
        val nextToday = fard.firstOrNull { it.minutesFromMidnight * 60L > nowSec }

        return if (nextToday != null) {
            PrayerSchedule(entries, nextToday, false, nextToday.minutesFromMidnight * 60L - nowSec)
        } else {
            val tmrCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val fajrTmr = computeForDate(city, method, tmrCal).first()
            val remain = (86400L - nowSec) + fajrTmr.minutesFromMidnight * 60L
            PrayerSchedule(entries, fajrTmr, true, remain)
        }
    }
}
