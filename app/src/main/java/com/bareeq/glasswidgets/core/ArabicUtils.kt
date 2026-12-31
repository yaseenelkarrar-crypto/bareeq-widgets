package com.bareeq.glasswidgets.core

import android.content.Context
import java.util.Calendar
import kotlin.math.floor

object ArabicUtils {
    private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    val ARABIC_DAYS = arrayOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    val GREGORIAN_MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val HIJRI_MONTHS = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun digits(input: String, arabic: Boolean): String {
        if (!arabic) return input
        val sb = StringBuilder(input.length)
        for (c in input) {
            if (c in '0'..'9') sb.append(ARABIC_DIGITS[c - '0']) else sb.append(c)
        }
        return sb.toString()
    }

    fun fmtInt(ctx: Context, value: Int): String = digits(value.toString(), AppPrefs.isArabicDigits(ctx))

    fun fmtTwo(value: Int, arabic: Boolean): String =
        digits(String.format("%02d", value), arabic)

    fun dayName(cal: Calendar): String = ARABIC_DAYS[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]

    fun gregorianDate(cal: Calendar, arabicDigits: Boolean): String {
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = GREGORIAN_MONTHS[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val y = cal.get(Calendar.YEAR)
        return digits("$d $m $y", arabicDigits)
    }

    /**
     * Accurate tabular/Kuwaiti astronomical conversion from Gregorian to Hijri date
     * (works consistently across all Android API 24+ devices without ICU bugs).
     */
    fun gregorianToHijri(cal: Calendar): Triple<Int, Int, Int> {
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)

        val m = if (month <= 2) month + 12 else month
        val y = if (month <= 2) year - 1 else year

        val a = floor(y / 100.0).toInt()
        val b = 2 - a + floor(a / 4.0).toInt()
        val jd = floor(365.25 * (y + 4716)).toInt() + floor(30.6001 * (m + 1)).toInt() + day + b - 1524

        var l = jd - 1948440 + 10632
        val n = floor((l - 1) / 10631.0).toInt()
        l = l - 10631 * n + 354
        val j = (floor((10985 - l) / 5316.0).toInt()) * (floor((50 * l) / 17719.0).toInt()) +
            (floor(l / 5670.0).toInt()) * (floor((43 * l) / 15238.0).toInt())
        l = l - (floor((30 - j) / 15.0).toInt()) * (floor((17719 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt()) * (floor((15238 * j) / 43.0).toInt()) + 29
        val hMonth = floor((24 * l) / 709.0).toInt()
        val hDay = l - floor((709 * hMonth) / 24.0).toInt()
        val hYear = 30 * n + j - 30
        return Triple(hDay, hMonth.coerceIn(1, 12), hYear)
    }

    fun hijriDate(cal: Calendar, arabicDigits: Boolean): String {
        val (d, m, y) = gregorianToHijri(cal)
        return digits("$d ${HIJRI_MONTHS[m - 1]} $y هـ", arabicDigits)
    }

    fun formatTime(hour24: Int, minute: Int, use24: Boolean, arabicDigits: Boolean): Pair<String, String> {
        return if (use24) {
            digits(String.format("%02d:%02d", hour24, minute), arabicDigits) to ""
        } else {
            val suffix = if (hour24 < 12) "ص" else "م"
            val h12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            digits(String.format("%d:%02d", h12, minute), arabicDigits) to suffix
        }
    }

    private val TEAM_AR = mapOf(
        "Al Ahly" to "الأهلي",
        "Ahly" to "الأهلي",
        "Zamalek" to "الزمالك",
        "Pyramids" to "بيراميدز",
        "Pyramids FC" to "بيراميدز",
        "Al Hilal" to "الهلال",
        "Al Nassr" to "النصر",
        "Al Ittihad" to "الاتحاد",
        "Al Ahli" to "الأهلي السعودي",
        "Al Shabab" to "الشباب",
        "Al Ettifaq" to "الاتفاق",
        "Al Fayha" to "الفيحاء",
        "Al Fateh" to "الفتح",
        "Al Taawoun" to "التعاون",
        "Al Raed" to "الرائد",
        "Al Qadsiah" to "القادسية",
        "Al Khaleej" to "الخليج",
        "Al Riyadh" to "الرياض",
        "Al Okhdood" to "الأخدود",
        "Damac" to "ضمك",
        "Al Kholood" to "الخلود",
        "Al Wehda" to "الوحدة",
        "Neom SC" to "نيوم",
        "Liverpool" to "ليفربول",
        "Arsenal" to "أرسنال",
        "Manchester City" to "مانشستر سيتي",
        "Manchester United" to "مانشستر يونايتد",
        "Chelsea" to "تشيلسي",
        "Tottenham Hotspur" to "توتنهام",
        "Newcastle United" to "نيوكاسل",
        "Aston Villa" to "أستون فيلا",
        "Brighton & Hove Albion" to "برايتون",
        "West Ham United" to "وست هام",
        "Everton" to "إيفرتون",
        "Fulham" to "فولهام",
        "Brentford" to "برينتفورد",
        "Real Madrid" to "ريال مدريد",
        "Barcelona" to "برشلونة",
        "Atletico Madrid" to "أتلتيكو مدريد",
        "Athletic Club" to "أتلتيك بيلباو",
        "Real Sociedad" to "ريال سوسيداد",
        "Villarreal" to "فياريال",
        "Sevilla" to "إشبيلية",
        "Valencia" to "فالنسيا",
        "Real Betis" to "ريال بيتيس",
        "Girona" to "جيرونا",
        "Inter" to "إنتر ميلان",
        "Internazionale" to "إنتر ميلان",
        "AC Milan" to "ميلان",
        "Juventus" to "يوفنتوس",
        "Napoli" to "نابولي",
        "AS Roma" to "روما",
        "Lazio" to "لاتسيو",
        "Atalanta" to "أتالانتا",
        "Fiorentina" to "فيورنتينا",
        "Bayern Munich" to "بايرن ميونخ",
        "Borussia Dortmund" to "دورتموند",
        "Bayer Leverkusen" to "ليفركوزن",
        "RB Leipzig" to "لايبزيج",
        "Eintracht Frankfurt" to "فرانكفورت",
        "Paris Saint-Germain" to "باريس سان جيرمان",
        "PSG" to "باريس سان جيرمان",
        "Marseille" to "مارسيليا",
        "Monaco" to "موناكو",
        "Lyon" to "ليون",
        "Lille" to "ليل",
        "Wydad AC" to "الوداد",
        "Raja Casablanca" to "الرجاء",
        "ES Tunis" to "الترجي",
        "Esperance" to "الترجي",
        "Mamelodi Sundowns" to "صن داونز",
        "RS Berkane" to "نهضة بركان",
        "AS FAR" to "الجيش الملكي",
        "MC Alger" to "مولودية الجزائر",
        "CR Belouizdad" to "شباب بلوزداد",
        "JS Kabylie" to "شبيبة القبائل",
        "Al Hilal Omdurman" to "الهلال السوداني",
        "Young Africans" to "يانج أفريكانز",
        "Simba SC" to "سيمبا",
        "TP Mazembe" to "مازيمبي",
        "Orlando Pirates" to "أورلاندو بايرتس",
        "Benfica" to "بنفيكا",
        "Sporting CP" to "سبورتنج لشبونة",
        "FC Porto" to "بورتو",
        "Ajax" to "أياكس",
        "PSV Eindhoven" to "أيندهوفن",
        "Feyenoord" to "فينورد",
        "Galatasaray" to "جالاتا سراي",
        "Fenerbahce" to "فنربخشة",
        "Inter Miami CF" to "إنتر ميامي"
    )

    fun translateTeam(name: String): String {
        TEAM_AR[name]?.let { return it }
        val cleaned = name.replace(" FC", "").replace(" CF", "").replace(" SC", "").trim()
        TEAM_AR[cleaned]?.let { return it }
        for ((k, v) in TEAM_AR) {
            if (name.equals(k, ignoreCase = true) || name.contains(k, ignoreCase = true) && k.length >= 6) {
                return v
            }
        }
        return name
    }

    fun weatherConditionAr(wmoCode: Int): Pair<String, String> = when (wmoCode) {
        0 -> "صافي" to "☀️"
        1 -> "صافي غالباً" to "🌤️"
        2 -> "غائم جزئياً" to "⛅"
        3 -> "غائم" to "☁️"
        45, 48 -> "ضباب" to "🌫️"
        51, 53, 55, 56, 57 -> "رذاذ خفيف" to "🌦️"
        61, 63, 65, 66, 67 -> "أمطار" to "🌧️"
        71, 73, 75, 77 -> "ثلوج" to "❄️"
        80, 81, 82 -> "زخات مطر" to "🌧️"
        95, 96, 99 -> "عاصفة رعدية" to "⛈️"
        else -> "معتدل" to "🌤️"
    }
}
