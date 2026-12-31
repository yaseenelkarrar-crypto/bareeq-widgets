package com.bareeq.glasswidgets.data

import android.content.Context
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.core.ArabicUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class MatchItem(
    val id: String,
    val leagueCode: String,
    val leagueNameAr: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: String,
    val awayScore: String,
    val status: String, // LIVE, HT, FT, SCHEDULED
    val statusLabelAr: String,
    val kickoffMillis: Long
) {
    val isLive: Boolean get() = status == "LIVE" || status == "HT"

    fun kickoffLabel(arabicDigits: Boolean): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US)
        sdf.timeZone = TimeZone.getDefault()
        val raw = sdf.format(Date(kickoffMillis))
            .replace("AM", "ص")
            .replace("PM", "م")
        return ArabicUtils.digits(raw, arabicDigits)
    }

    fun dateShortLabel(arabicDigits: Boolean): String {
        val sdf = SimpleDateFormat("d/M", Locale.US)
        return ArabicUtils.digits(sdf.format(Date(kickoffMillis)), arabicDigits)
    }
}

data class WeatherData(
    val temp: Int,
    val high: Int,
    val low: Int,
    val humidity: Int,
    val windKmh: Int,
    val code: Int,
    val fromCache: Boolean = false
)

object LiveApis {

    data class LeagueDef(val code: String, val nameAr: String)

    val LEAGUES = listOf(
        LeagueDef("all", "الكل"),
        LeagueDef("uefa.champions", "أبطال أوروبا"),
        LeagueDef("eng.1", "الإنجليزي"),
        LeagueDef("esp.1", "الإسباني"),
        LeagueDef("ita.1", "الإيطالي"),
        LeagueDef("ger.1", "الألماني"),
        LeagueDef("fra.1", "الفرنسي"),
        LeagueDef("ksa.1", "السعودي"),
        LeagueDef("caf.champions", "أبطال إفريقيا")
    )

    private fun httpGet(urlStr: String, timeoutMs: Int = 8000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "BareeqWidgets/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchWeather(ctx: Context, force: Boolean = false): WeatherData = withContext(Dispatchers.IO) {
        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        try {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${city.lat}&longitude=${city.lon}" +
                "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
            val root = JSONObject(httpGet(url))
            val cur = root.getJSONObject("current")
            val daily = root.getJSONObject("daily")
            val temp = cur.optDouble("temperature_2m", 21.0).roundToInt()
            val humidity = cur.optDouble("relative_humidity_2m", 48.0).roundToInt()
            val wind = cur.optDouble("wind_speed_10m", 12.0).roundToInt()
            val code = cur.optInt("weather_code", 1)
            val high = daily.getJSONArray("temperature_2m_max").optDouble(0, temp + 3.0).roundToInt()
            val low = daily.getJSONArray("temperature_2m_min").optDouble(0, temp - 6.0).roundToInt()
            AppPrefs.saveWeather(ctx, temp, high, low, humidity, wind, code)
            WeatherData(temp, high, low, humidity, wind, code, fromCache = false)
        } catch (_: Exception) {
            cachedWeather(ctx)
        }
    }

    fun cachedWeather(ctx: Context): WeatherData = WeatherData(
        temp = AppPrefs.getWeatherTemp(ctx),
        high = AppPrefs.getWeatherHigh(ctx),
        low = AppPrefs.getWeatherLow(ctx),
        humidity = AppPrefs.getWeatherHumidity(ctx),
        windKmh = AppPrefs.getWeatherWind(ctx),
        code = AppPrefs.getWeatherCode(ctx),
        fromCache = true
    )

    suspend fun fetchMatches(ctx: Context): List<MatchItem> = withContext(Dispatchers.IO) {
        val activeLeagues = LEAGUES.filter { it.code != "all" }
        val results = coroutineScope {
            activeLeagues.map { league ->
                async {
                    try {
                        val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/${league.code}/scoreboard"
                        parseEspnLeague(httpGet(url), league)
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
        }

        val finalMatches = if (results.isNotEmpty()) {
            val sorted = results.sortedWith(
                compareBy<MatchItem>(
                    {
                        when (it.status) {
                            "LIVE", "HT" -> 0
                            "SCHEDULED" -> 1
                            else -> 2
                        }
                    },
                    { it.kickoffMillis }
                )
            )
            saveMatchesCache(ctx, sorted)
            sorted
        } else {
            loadCachedMatches(ctx).ifEmpty { fallbackMatches() }
        }
        finalMatches
    }

    private fun parseEspnLeague(body: String, league: LeagueDef): List<MatchItem> {
        val list = mutableListOf<MatchItem>()
        val root = JSONObject(body)
        val events = root.optJSONArray("events") ?: return list
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val isoFmtSec = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        for (i in 0 until events.length().coerceAtMost(8)) {
            val ev = events.optJSONObject(i) ?: continue
            val id = "${league.code}_${ev.optString("id", i.toString())}"
            val dateStr = ev.optString("date", "")
            val kickoff = try {
                if (dateStr.length <= 17) isoFmt.parse(dateStr)?.time else isoFmtSec.parse(dateStr)?.time
            } catch (_: Exception) {
                null
            } ?: System.currentTimeMillis()

            val comps = ev.optJSONArray("competitions") ?: continue
            val comp = comps.optJSONObject(0) ?: continue
            val competitors = comp.optJSONArray("competitors") ?: continue
            if (competitors.length() < 2) continue

            var homeObj = competitors.getJSONObject(0)
            var awayObj = competitors.getJSONObject(1)
            if (awayObj.optString("homeAway") == "home") {
                val tmp = homeObj
                homeObj = awayObj
                awayObj = tmp
            }

            val homeName = ArabicUtils.translateTeam(homeObj.optJSONObject("team")?.optString("displayName") ?: "فريق")
            val awayName = ArabicUtils.translateTeam(awayObj.optJSONObject("team")?.optString("displayName") ?: "فريق")
            val homeScore = homeObj.optString("score", "0")
            val awayScore = awayObj.optString("score", "0")

            val statusType = ev.optJSONObject("status")?.optJSONObject("type")
            val rawStatus = statusType?.optString("name", "STATUS_SCHEDULED") ?: "STATUS_SCHEDULED"
            val shortDetail = statusType?.optString("shortDetail", "") ?: ""

            val (st, label) = when {
                rawStatus.contains("HALFTIME") -> "HT" to "استراحة"
                rawStatus.contains("IN_PROGRESS") -> "LIVE" to "مباشر $shortDetail"
                rawStatus.contains("FULL_TIME") || rawStatus.contains("FINAL") -> "FT" to "انتهت"
                rawStatus.contains("POSTPONED") -> "FT" to "مؤجلة"
                else -> "SCHEDULED" to "قادمة"
            }

            list.add(
                MatchItem(
                    id = id,
                    leagueCode = league.code,
                    leagueNameAr = league.nameAr,
                    homeTeam = homeName,
                    awayTeam = awayName,
                    homeScore = homeScore,
                    awayScore = awayScore,
                    status = st,
                    statusLabelAr = label,
                    kickoffMillis = kickoff
                )
            )
        }
        return list
    }

    private fun saveMatchesCache(ctx: Context, matches: List<MatchItem>) {
        val arr = JSONArray()
        for (m in matches) {
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("leagueCode", m.leagueCode)
                    put("leagueNameAr", m.leagueNameAr)
                    put("homeTeam", m.homeTeam)
                    put("awayTeam", m.awayTeam)
                    put("homeScore", m.homeScore)
                    put("awayScore", m.awayScore)
                    put("status", m.status)
                    put("statusLabelAr", m.statusLabelAr)
                    put("kickoffMillis", m.kickoffMillis)
                }
            )
        }
        AppPrefs.saveMatchesJson(ctx, arr.toString())
    }

    fun loadCachedMatches(ctx: Context): List<MatchItem> {
        val json = AppPrefs.getMatchesJson(ctx) ?: return fallbackMatches()
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<MatchItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    MatchItem(
                        id = o.getString("id"),
                        leagueCode = o.getString("leagueCode"),
                        leagueNameAr = o.getString("leagueNameAr"),
                        homeTeam = o.getString("homeTeam"),
                        awayTeam = o.getString("awayTeam"),
                        homeScore = o.getString("homeScore"),
                        awayScore = o.getString("awayScore"),
                        status = o.getString("status"),
                        statusLabelAr = o.getString("statusLabelAr"),
                        kickoffMillis = o.getLong("kickoffMillis")
                    )
                )
            }
            if (list.isEmpty()) fallbackMatches() else list
        } catch (_: Exception) {
            fallbackMatches()
        }
    }

    fun fallbackMatches(): List<MatchItem> {
        val now = System.currentTimeMillis()
        return listOf(
            MatchItem("fb_1", "caf.champions", "أبطال إفريقيا", "الأهلي", "صن داونز", "2", "1", "LIVE", "مباشر 74'", now),
            MatchItem("fb_2", "uefa.champions", "أبطال أوروبا", "ريال مدريد", "مانشستر سيتي", "0", "0", "SCHEDULED", "قادمة", now + 2 * 3600_000L),
            MatchItem("fb_3", "eng.1", "الإنجليزي", "ليفربول", "أرسنال", "0", "0", "SCHEDULED", "قادمة", now + 4 * 3600_000L),
            MatchItem("fb_4", "ksa.1", "السعودي", "الهلال", "النصر", "3", "2", "FT", "انتهت", now - 3 * 3600_000L)
        )
    }
}
