package com.bareeq.glasswidgets.core

import android.content.Context
import android.content.SharedPreferences

enum class GlassStyle(val id: Int, val labelAr: String) {
    CLEAR(0, "شفاف"),
    FROSTED(1, "ضبابي"),
    LIQUID(2, "زجاج سائل"),
    OBSIDIAN(3, "داكن فاخر");

    companion object {
        fun fromId(id: Int): GlassStyle = entries.firstOrNull { it.id == id } ?: LIQUID
    }
}

enum class FontStyle(val id: Int, val labelAr: String) {
    TAJAWAL(0, "عصري"),
    AMIRI(1, "خط عربي"),
    REEM_KUFI(2, "كوفي فاخر");

    companion object {
        fun fromId(id: Int): FontStyle = entries.firstOrNull { it.id == id } ?: TAJAWAL
    }
}

enum class PrayerMethod(
    val id: Int,
    val labelAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaFixedMinutes: Int? = null
) {
    EGYPT(0, "الهيئة المصرية للمساحة", 19.5, 17.5),
    UMM_AL_QURA(1, "أم القرى (مكة)", 18.5, 0.0, 90),
    MWL(2, "رابطة العالم الإسلامي", 18.0, 17.0),
    ISNA(3, "ISNA", 15.0, 15.0);

    companion object {
        fun fromId(id: Int): PrayerMethod = entries.firstOrNull { it.id == id } ?: EGYPT
    }
}

object AppPrefs {
    private const val PREF_NAME = "bareeq_glass_prefs"

    private const val KEY_GLASS_STYLE = "glass_style"
    private const val KEY_OPACITY = "glass_opacity"
    private const val KEY_CORNER_RADIUS = "corner_radius"
    private const val KEY_ACCENT_COLOR = "accent_color"
    private const val KEY_FONT_STYLE = "font_style"
    private const val KEY_ARABIC_DIGITS = "arabic_digits"
    private const val KEY_HOUR_24 = "hour_24"
    private const val KEY_CITY_ID = "city_id"
    private const val KEY_PRAYER_METHOD = "prayer_method"
    private const val KEY_WALLPAPER_ID = "wallpaper_id"
    private const val KEY_AZKAR_INDEX = "azkar_index"
    private const val KEY_TASBEEH_COUNT = "tasbeeh_count"
    private const val KEY_TASBEEH_DHIKR_INDEX = "tasbeeh_dhikr_index"
    private const val KEY_TASBEEH_TARGET = "tasbeeh_target"
    private const val KEY_TASBEEH_TOTAL = "tasbeeh_total"
    private const val KEY_PINNED_MATCH_ID = "pinned_match_id"
    private const val KEY_MATCHES_JSON = "matches_json"
    private const val KEY_MATCHES_TS = "matches_ts"
    private const val KEY_WEATHER_TEMP = "weather_temp"
    private const val KEY_WEATHER_HIGH = "weather_high"
    private const val KEY_WEATHER_LOW = "weather_low"
    private const val KEY_WEATHER_HUMIDITY = "weather_humidity"
    private const val KEY_WEATHER_CODE = "weather_code"
    private const val KEY_WEATHER_WIND = "weather_wind"
    private const val KEY_WEATHER_TS = "weather_ts"
    private const val KEY_ONBOARDED = "onboarded"

    val ACCENT_SWATCHES = intArrayOf(
        0xFF34D399.toInt(), // Emerald
        0xFFF5C86B.toInt(), // Royal Gold
        0xFF38BDF8.toInt(), // Sky Cyan
        0xFFA78BFA.toInt(), // Amethyst Violet
        0xFFFB7185.toInt(), // Rose Quartz
        0xFFFBBF24.toInt(), // Amber
        0xFF2DD4BF.toInt(), // Turquoise
        0xFFF8FAFC.toInt()  // Pure Frost White
    )

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    var glassStyle: GlassStyle
        get() = error("Use context overloads")
        set(_) = error("Use context overloads")

    fun getGlassStyle(ctx: Context) = GlassStyle.fromId(prefs(ctx).getInt(KEY_GLASS_STYLE, GlassStyle.LIQUID.id))
    fun setGlassStyle(ctx: Context, v: GlassStyle) = prefs(ctx).edit().putInt(KEY_GLASS_STYLE, v.id).apply()

    fun getOpacity(ctx: Context) = prefs(ctx).getInt(KEY_OPACITY, 44).coerceIn(10, 92)
    fun setOpacity(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_OPACITY, v.coerceIn(10, 92)).apply()

    fun getCornerRadiusDp(ctx: Context) = prefs(ctx).getInt(KEY_CORNER_RADIUS, 24).coerceIn(8, 36)
    fun setCornerRadiusDp(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_CORNER_RADIUS, v.coerceIn(8, 36)).apply()

    fun getAccentColor(ctx: Context) = prefs(ctx).getInt(KEY_ACCENT_COLOR, ACCENT_SWATCHES[1]) // Gold default
    fun setAccentColor(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_ACCENT_COLOR, v).apply()

    fun getFontStyle(ctx: Context) = FontStyle.fromId(prefs(ctx).getInt(KEY_FONT_STYLE, FontStyle.TAJAWAL.id))
    fun setFontStyle(ctx: Context, v: FontStyle) = prefs(ctx).edit().putInt(KEY_FONT_STYLE, v.id).apply()

    fun isArabicDigits(ctx: Context) = prefs(ctx).getBoolean(KEY_ARABIC_DIGITS, false)
    fun setArabicDigits(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_ARABIC_DIGITS, v).apply()

    fun isHour24(ctx: Context) = prefs(ctx).getBoolean(KEY_HOUR_24, false)
    fun setHour24(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_HOUR_24, v).apply()

    fun getCityId(ctx: Context) = prefs(ctx).getString(KEY_CITY_ID, "cairo") ?: "cairo"
    fun setCityId(ctx: Context, v: String) = prefs(ctx).edit().putString(KEY_CITY_ID, v).apply()

    fun getPrayerMethod(ctx: Context) = PrayerMethod.fromId(prefs(ctx).getInt(KEY_PRAYER_METHOD, PrayerMethod.EGYPT.id))
    fun setPrayerMethod(ctx: Context, v: PrayerMethod) = prefs(ctx).edit().putInt(KEY_PRAYER_METHOD, v.id).apply()

    fun getWallpaperId(ctx: Context) = prefs(ctx).getString(KEY_WALLPAPER_ID, "emerald_aurora") ?: "emerald_aurora"
    fun setWallpaperId(ctx: Context, v: String) = prefs(ctx).edit().putString(KEY_WALLPAPER_ID, v).apply()

    fun getAzkarIndex(ctx: Context) = prefs(ctx).getInt(KEY_AZKAR_INDEX, 0)
    fun setAzkarIndex(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_AZKAR_INDEX, v).apply()

    fun getTasbeehCount(ctx: Context) = prefs(ctx).getInt(KEY_TASBEEH_COUNT, 0)
    fun setTasbeehCount(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_TASBEEH_COUNT, v).apply()

    fun getTasbeehDhikrIndex(ctx: Context) = prefs(ctx).getInt(KEY_TASBEEH_DHIKR_INDEX, 0)
    fun setTasbeehDhikrIndex(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_TASBEEH_DHIKR_INDEX, v).apply()

    fun getTasbeehTarget(ctx: Context) = prefs(ctx).getInt(KEY_TASBEEH_TARGET, 33)
    fun setTasbeehTarget(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_TASBEEH_TARGET, v).apply()

    fun getTasbeehTotal(ctx: Context) = prefs(ctx).getInt(KEY_TASBEEH_TOTAL, 0)
    fun setTasbeehTotal(ctx: Context, v: Int) = prefs(ctx).edit().putInt(KEY_TASBEEH_TOTAL, v).apply()

    fun getPinnedMatchId(ctx: Context) = prefs(ctx).getString(KEY_PINNED_MATCH_ID, null)
    fun setPinnedMatchId(ctx: Context, v: String?) = prefs(ctx).edit().putString(KEY_PINNED_MATCH_ID, v).apply()

    fun getMatchesJson(ctx: Context) = prefs(ctx).getString(KEY_MATCHES_JSON, null)
    fun getMatchesTimestamp(ctx: Context) = prefs(ctx).getLong(KEY_MATCHES_TS, 0L)
    fun saveMatchesJson(ctx: Context, json: String) = prefs(ctx).edit()
        .putString(KEY_MATCHES_JSON, json)
        .putLong(KEY_MATCHES_TS, System.currentTimeMillis())
        .apply()

    fun saveWeather(ctx: Context, temp: Int, high: Int, low: Int, humidity: Int, wind: Int, code: Int) {
        prefs(ctx).edit()
            .putInt(KEY_WEATHER_TEMP, temp)
            .putInt(KEY_WEATHER_HIGH, high)
            .putInt(KEY_WEATHER_LOW, low)
            .putInt(KEY_WEATHER_HUMIDITY, humidity)
            .putInt(KEY_WEATHER_WIND, wind)
            .putInt(KEY_WEATHER_CODE, code)
            .putLong(KEY_WEATHER_TS, System.currentTimeMillis())
            .apply()
    }

    fun hasWeatherCache(ctx: Context): Boolean = prefs(ctx).getLong(KEY_WEATHER_TS, 0L) > 0L
    fun getWeatherTemp(ctx: Context) = prefs(ctx).getInt(KEY_WEATHER_TEMP, 21)
    fun getWeatherHigh(ctx: Context) = prefs(ctx).getInt(KEY_WEATHER_HIGH, 24)
    fun getWeatherLow(ctx: Context) = prefs(ctx).getInt(KEY_WEATHER_LOW, 14)
    fun getWeatherHumidity(ctx: Context) = prefs(ctx).getInt(KEY_WEATHER_HUMIDITY, 48)
    fun getWeatherWind(ctx: Context) = prefs(ctx).getInt(KEY_WEATHER_WIND, 12)
    fun getWeatherCode(ctx: Context) = prefs(ctx).getInt(KEY_WEATHER_CODE, 1)

    fun isOnboarded(ctx: Context) = prefs(ctx).getBoolean(KEY_ONBOARDED, false)
    fun setOnboarded(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_ONBOARDED, v).apply()
}
