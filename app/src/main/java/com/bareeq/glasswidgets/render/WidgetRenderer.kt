package com.bareeq.glasswidgets.render

import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.core.ArabicUtils
import com.bareeq.glasswidgets.core.FontStyle
import com.bareeq.glasswidgets.core.GlassStyle
import com.bareeq.glasswidgets.data.CitiesAndContent
import com.bareeq.glasswidgets.data.LiveApis
import com.bareeq.glasswidgets.data.MatchItem
import com.bareeq.glasswidgets.data.PrayerCalculator
import com.bareeq.glasswidgets.data.WeatherData
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object WidgetRenderer {

    data class StyleConfig(
        val glassStyle: GlassStyle,
        val opacity: Int,
        val cornerRadiusDp: Int,
        val accent: Int,
        val fontStyle: FontStyle,
        val arabicDigits: Boolean,
        val hour24: Boolean
    ) {
        companion object {
            fun fromPrefs(ctx: Context) = StyleConfig(
                glassStyle = AppPrefs.getGlassStyle(ctx),
                opacity = AppPrefs.getOpacity(ctx),
                cornerRadiusDp = AppPrefs.getCornerRadiusDp(ctx),
                accent = AppPrefs.getAccentColor(ctx),
                fontStyle = AppPrefs.getFontStyle(ctx),
                arabicDigits = AppPrefs.isArabicDigits(ctx),
                hour24 = AppPrefs.isHour24(ctx)
            )
        }
    }

    private fun typefaceRegular(ctx: Context, style: FontStyle): Typeface = when (style) {
        FontStyle.TAJAWAL -> ResourcesCompat.getFont(ctx, R.font.tajawal_medium) ?: Typeface.DEFAULT
        FontStyle.AMIRI -> ResourcesCompat.getFont(ctx, R.font.amiri_regular) ?: Typeface.SERIF
        FontStyle.REEM_KUFI -> ResourcesCompat.getFont(ctx, R.font.reemkufi) ?: Typeface.DEFAULT
    }

    private fun typefaceBold(ctx: Context, style: FontStyle): Typeface = when (style) {
        FontStyle.TAJAWAL -> ResourcesCompat.getFont(ctx, R.font.tajawal_extrabold) ?: Typeface.DEFAULT_BOLD
        FontStyle.AMIRI -> ResourcesCompat.getFont(ctx, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD
        FontStyle.REEM_KUFI -> ResourcesCompat.getFont(ctx, R.font.reemkufi) ?: Typeface.DEFAULT_BOLD
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun drawGlassCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        cfg: StyleConfig,
        pad: Float = 8f
    ): RectF {
        val rect = RectF(pad, pad, w - pad, h - pad)
        val scale = min(w, h) / 220f
        val radius = (cfg.cornerRadiusDp * scale * 2.1f).coerceAtMost(min(rect.width(), rect.height()) * 0.42f)
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val alphaFactor = cfg.opacity / 100f

        // 1. Glass base fill depending on GlassStyle
        val (topCol, botCol, borderAlpha) = when (cfg.glassStyle) {
            GlassStyle.CLEAR -> Triple(
                Color.argb((22 + alphaFactor * 68).toInt(), 255, 255, 255),
                Color.argb((12 + alphaFactor * 42).toInt(), 210, 230, 255),
                (110 + alphaFactor * 95).toInt()
            )
            GlassStyle.FROSTED -> Triple(
                Color.argb((68 + alphaFactor * 125).toInt(), 24, 34, 52),
                Color.argb((84 + alphaFactor * 125).toInt(), 12, 18, 30),
                (90 + alphaFactor * 90).toInt()
            )
            GlassStyle.LIQUID -> Triple(
                Color.argb((88 + alphaFactor * 115).toInt(), 16, 26, 44),
                Color.argb((110 + alphaFactor * 120).toInt(), 9, 14, 26),
                (125 + alphaFactor * 90).toInt()
            )
            GlassStyle.OBSIDIAN -> Triple(
                Color.argb((148 + alphaFactor * 95).toInt(), 10, 14, 24),
                Color.argb((178 + alphaFactor * 72).toInt(), 5, 7, 13),
                (85 + alphaFactor * 90).toInt()
            )
        }

        canvas.save()
        canvas.clipPath(path)

        p.shader = LinearGradient(
            rect.left, rect.top, rect.right * 0.85f, rect.bottom,
            intArrayOf(topCol, botCol),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, p)
        p.shader = null

        // 2. Liquid refraction accent glow inside corner
        val glowAlpha = if (cfg.glassStyle == GlassStyle.LIQUID) 82 else if (cfg.glassStyle == GlassStyle.CLEAR) 52 else 44
        p.shader = RadialGradient(
            rect.right - rect.width() * 0.14f,
            rect.top + rect.height() * 0.18f,
            rect.width() * 0.62f,
            intArrayOf(withAlpha(cfg.accent, glowAlpha), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, p)

        p.shader = RadialGradient(
            rect.left + rect.width() * 0.15f,
            rect.bottom - rect.height() * 0.1f,
            rect.width() * 0.55f,
            intArrayOf(withAlpha(Color.WHITE, if (cfg.glassStyle == GlassStyle.CLEAR) 40 else 20), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, p)
        p.shader = null

        // 3. Top specular glass sheen
        p.shader = LinearGradient(
            0f, rect.top, 0f, rect.top + rect.height() * 0.42f,
            intArrayOf(withAlpha(Color.WHITE, if (cfg.glassStyle == GlassStyle.OBSIDIAN) 24 else 48), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.42f, p)
        p.shader = null

        // 4. Subtle watermark 8-point geometric star
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.8f * scale
        p.color = withAlpha(cfg.accent, 22)
        val starR = min(rect.width(), rect.height()) * 0.28f
        drawMiniStar(canvas, rect.left + starR * 0.85f, rect.bottom - starR * 0.65f, starR, p)
        p.style = Paint.Style.FILL

        canvas.restore()

        // 5. Specular outer rim border (gradient bright top-left to soft bottom-right)
        p.style = Paint.Style.STROKE
        p.strokeWidth = (2.1f * scale).coerceAtLeast(1.8f)
        p.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(
                withAlpha(Color.WHITE, borderAlpha.coerceAtMost(215)),
                withAlpha(cfg.accent, (borderAlpha * 0.58f).toInt()),
                withAlpha(Color.WHITE, (borderAlpha * 0.35f).toInt())
            ),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, p)
        p.shader = null
        p.style = Paint.Style.FILL

        return rect
    }

    private fun drawMiniStar(canvas: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val path = Path()
        for (off in listOf(0f, 45f)) {
            path.reset()
            for (i in 0 until 4) {
                val a = Math.toRadians((off + i * 90f).toDouble())
                val x = cx + r * cos(a).toFloat()
                val y = cy + r * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            canvas.drawPath(path, p)
        }
    }

    /** Renders the glass card background ONLY (for Clock widget paired with native TextClock). */
    fun renderClockCard(ctx: Context, w: Int = 920, h: Int = 390, drawTime: Boolean = true): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cfg = StyleConfig.fromPrefs(ctx)
        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val cal = Calendar.getInstance(tz)
        val rect = drawGlassCard(canvas, w.toFloat(), h.toFloat(), cfg)
        val wf = rect.width()
        val hf = rect.height()

        val bold = typefaceBold(ctx, cfg.fontStyle)
        val reg = typefaceRegular(ctx, cfg.fontStyle)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Pill badge: City + Day name (right side RTL)
        val badgeText = "${city.nameAr} • ${ArabicUtils.dayName(cal)}"
        p.typeface = bold
        p.textSize = hf * 0.10f
        p.textAlign = Paint.Align.RIGHT
        val bw = p.measureText(badgeText) + hf * 0.18f
        val bh = hf * 0.17f
        val pill = RectF(rect.right - wf * 0.06f - bw, rect.top + hf * 0.11f, rect.right - wf * 0.06f, rect.top + hf * 0.11f + bh)
        p.color = withAlpha(cfg.accent, 42)
        canvas.drawRoundRect(pill, bh / 2f, bh / 2f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        p.color = withAlpha(cfg.accent, 110)
        canvas.drawRoundRect(pill, bh / 2f, bh / 2f, p)
        p.style = Paint.Style.FILL
        p.color = cfg.accent
        canvas.drawText(badgeText, pill.right - hf * 0.09f, pill.centerY() + p.textSize * 0.34f, p)

        // Hijri & Gregorian on left column
        p.textAlign = Paint.Align.LEFT
        p.typeface = bold
        p.color = Color.WHITE
        p.textSize = hf * 0.115f
        val hijri = ArabicUtils.hijriDate(cal, cfg.arabicDigits)
        canvas.drawText(hijri, rect.left + wf * 0.06f, rect.bottom - hf * 0.25f, p)

        p.typeface = reg
        p.color = Color.argb(200, 220, 232, 248)
        p.textSize = hf * 0.088f
        val greg = ArabicUtils.gregorianDate(cal, cfg.arabicDigits)
        canvas.drawText(greg, rect.left + wf * 0.06f, rect.bottom - hf * 0.12f, p)

        // Next prayer mini pill on bottom-right
        val schedule = PrayerCalculator.getSchedule(city, AppPrefs.getPrayerMethod(ctx))
        val (npTime, npSuffix) = ArabicUtils.formatTime(schedule.nextPrayer.hour24, schedule.nextPrayer.minute, cfg.hour24, cfg.arabicDigits)
        val npLabel = "القادم: ${schedule.nextPrayer.nameAr} $npTime $npSuffix".trim()
        p.textAlign = Paint.Align.RIGHT
        p.typeface = reg
        p.textSize = hf * 0.095f
        p.color = Color.argb(235, 245, 248, 255)
        canvas.drawText(npLabel, rect.right - wf * 0.06f, rect.bottom - hf * 0.13f, p)

        // Big crisp time for in-app preview (home widget uses live TextClock overlay when drawTime=false)
        if (drawTime) {
            val (timeStr, suffix) = ArabicUtils.formatTime(
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                cfg.hour24,
                cfg.arabicDigits
            )
            p.typeface = bold
            p.textSize = hf * 0.37f
            p.color = Color.WHITE
            p.textAlign = Paint.Align.RIGHT
            val timeX = rect.right - wf * 0.06f
            val timeY = rect.centerY() + hf * 0.11f
            canvas.drawText(timeStr, timeX, timeY, p)
            if (suffix.isNotEmpty()) {
                val tw = p.measureText(timeStr)
                p.textSize = hf * 0.13f
                p.color = cfg.accent
                canvas.drawText(suffix, timeX - tw - wf * 0.018f, timeY - hf * 0.03f, p)
            }
        }
        return bmp
    }

    /** 2. Prayer Times & Countdown Liquid Glass Widget */
    fun renderPrayerWidget(ctx: Context, w: Int = 920, h: Int = 400): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cfg = StyleConfig.fromPrefs(ctx)
        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        val schedule = PrayerCalculator.getSchedule(city, AppPrefs.getPrayerMethod(ctx))
        val rect = drawGlassCard(canvas, w.toFloat(), h.toFloat(), cfg)
        val wf = rect.width()
        val hf = rect.height()
        val bold = typefaceBold(ctx, cfg.fontStyle)
        val reg = typefaceRegular(ctx, cfg.fontStyle)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header RTL: Title + City
        p.textAlign = Paint.Align.RIGHT
        p.typeface = reg
        p.textSize = hf * 0.095f
        p.color = cfg.accent
        canvas.drawText("مواقيت الصلاة • ${city.nameAr}", rect.right - wf * 0.055f, rect.top + hf * 0.16f, p)

        // Countdown pill on left
        val cd = "متبقي ${schedule.countdownFormatted(cfg.arabicDigits)}"
        p.typeface = bold
        p.textSize = hf * 0.095f
        val cdW = p.measureText(cd) + hf * 0.16f
        val cdH = hf * 0.165f
        val cdRect = RectF(rect.left + wf * 0.055f, rect.top + hf * 0.075f, rect.left + wf * 0.055f + cdW, rect.top + hf * 0.075f + cdH)
        p.color = withAlpha(cfg.accent, 42)
        canvas.drawRoundRect(cdRect, cdH / 2f, cdH / 2f, p)
        p.color = Color.WHITE
        p.textAlign = Paint.Align.CENTER
        canvas.drawText(cd, cdRect.centerX(), cdRect.centerY() + p.textSize * 0.34f, p)

        // Big Next Prayer Name + Time
        val (nt, ns) = ArabicUtils.formatTime(schedule.nextPrayer.hour24, schedule.nextPrayer.minute, cfg.hour24, cfg.arabicDigits)
        p.textAlign = Paint.Align.RIGHT
        p.typeface = bold
        p.textSize = hf * 0.21f
        p.color = Color.WHITE
        canvas.drawText("الصلاة القادمة: ${schedule.nextPrayer.nameAr}", rect.right - wf * 0.055f, rect.top + hf * 0.43f, p)

        p.textAlign = Paint.Align.LEFT
        p.textSize = hf * 0.23f
        p.color = cfg.accent
        canvas.drawText("$nt $ns".trim(), rect.left + wf * 0.055f, rect.top + hf * 0.44f, p)

        // Divider
        p.color = Color.argb(46, 255, 255, 255)
        canvas.drawRect(rect.left + wf * 0.05f, rect.top + hf * 0.54f, rect.right - wf * 0.05f, rect.top + hf * 0.548f, p)

        // 5 Fard Prayer Pills in RTL order
        val fard = schedule.entries.filter { it.key != "sunrise" }
        val innerW = wf * 0.90f
        val gap = wf * 0.015f
        val slotW = (innerW - gap * (fard.size - 1)) / fard.size
        val topY = rect.top + hf * 0.60f
        val botY = rect.bottom - hf * 0.085f

        fard.forEachIndexed { idx, entry ->
            // RTL right-to-left
            val rightX = rect.right - wf * 0.05f - idx * (slotW + gap)
            val leftX = rightX - slotW
            val box = RectF(leftX, topY, rightX, botY)
            val isNext = entry.key == schedule.nextPrayer.key

            if (isNext) {
                p.color = withAlpha(cfg.accent, 62)
                canvas.drawRoundRect(box, hf * 0.06f, hf * 0.06f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.4f
                p.color = cfg.accent
                canvas.drawRoundRect(box, hf * 0.06f, hf * 0.06f, p)
                p.style = Paint.Style.FILL
            } else {
                p.color = Color.argb(24, 255, 255, 255)
                canvas.drawRoundRect(box, hf * 0.06f, hf * 0.06f, p)
            }

            p.textAlign = Paint.Align.CENTER
            p.typeface = bold
            p.textSize = hf * 0.088f
            p.color = if (isNext) cfg.accent else Color.argb(215, 225, 235, 250)
            canvas.drawText(entry.nameAr, box.centerX(), box.top + box.height() * 0.40f, p)

            val (et, _) = ArabicUtils.formatTime(entry.hour24, entry.minute, cfg.hour24, cfg.arabicDigits)
            p.typeface = bold
            p.textSize = hf * 0.10f
            p.color = Color.WHITE
            canvas.drawText(et, box.centerX(), box.top + box.height() * 0.78f, p)
        }

        return bmp
    }

    /** 3. Live Football Matches Liquid Glass Widget */
    fun renderMatchesWidget(
        ctx: Context,
        matchesOverride: List<MatchItem>? = null,
        w: Int = 920,
        h: Int = 410
    ): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cfg = StyleConfig.fromPrefs(ctx)
        val rect = drawGlassCard(canvas, w.toFloat(), h.toFloat(), cfg)
        val wf = rect.width()
        val hf = rect.height()
        val bold = typefaceBold(ctx, cfg.fontStyle)
        val reg = typefaceRegular(ctx, cfg.fontStyle)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header
        p.textAlign = Paint.Align.RIGHT
        p.typeface = bold
        p.textSize = hf * 0.10f
        p.color = cfg.accent
        canvas.drawText("ماتشات اليوم المباشرة", rect.right - wf * 0.055f, rect.top + hf * 0.145f, p)

        p.textAlign = Paint.Align.LEFT
        p.typeface = reg
        p.textSize = hf * 0.078f
        p.color = Color.argb(185, 220, 230, 245)
        canvas.drawText("اضغط للتحديث ↻", rect.left + wf * 0.055f, rect.top + hf * 0.14f, p)

        val all = matchesOverride ?: LiveApis.loadCachedMatches(ctx)
        val pinnedId = AppPrefs.getPinnedMatchId(ctx)
        val chosen = buildList<MatchItem> {
            if (pinnedId != null) all.firstOrNull { it.id == pinnedId }?.let { add(it) }
            for (m in all) {
                if (size >= 2) break
                if (none { it.id == m.id }) add(m)
            }
        }

        val rowH = hf * 0.34f
        var yTop = rect.top + hf * 0.21f
        chosen.forEach { m ->
            val card = RectF(rect.left + wf * 0.045f, yTop, rect.right - wf * 0.045f, yTop + rowH)
            p.color = Color.argb(30, 255, 255, 255)
            canvas.drawRoundRect(card, hf * 0.065f, hf * 0.065f, p)
            if (m.isLive) {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = Color.argb(140, 255, 77, 106)
                canvas.drawRoundRect(card, hf * 0.065f, hf * 0.065f, p)
                p.style = Paint.Style.FILL
            }

            // League + status row
            p.textAlign = Paint.Align.RIGHT
            p.typeface = reg
            p.textSize = hf * 0.068f
            p.color = Color.argb(190, 210, 225, 245)
            canvas.drawText(m.leagueNameAr, card.right - wf * 0.03f, card.top + card.height() * 0.29f, p)

            p.textAlign = Paint.Align.LEFT
            p.typeface = bold
            p.color = when (m.status) {
                "LIVE", "HT" -> Color.parseColor("#FF5C77")
                "FT" -> Color.argb(170, 200, 210, 230)
                else -> cfg.accent
            }
            val stText = if (m.isLive) "● ${m.statusLabelAr}" else if (m.status == "SCHEDULED") m.kickoffLabel(cfg.arabicDigits) else m.statusLabelAr
            canvas.drawText(stText, card.left + wf * 0.03f, card.top + card.height() * 0.29f, p)

            // Teams + Score centered
            val scoreText = if (m.status == "SCHEDULED") "VS" else ArabicUtils.digits("${m.homeScore} - ${m.awayScore}", cfg.arabicDigits)
            val centerY = card.top + card.height() * 0.72f
            p.textAlign = Paint.Align.CENTER
            p.typeface = bold
            p.textSize = if (m.status == "SCHEDULED") hf * 0.092f else hf * 0.135f
            p.color = if (m.isLive) Color.parseColor("#34D399") else Color.WHITE
            canvas.drawText(scoreText, card.centerX(), centerY, p)

            p.textSize = hf * 0.092f
            p.color = Color.WHITE
            p.textAlign = Paint.Align.RIGHT
            canvas.drawText(ellipsize(m.homeTeam, 13), card.right - wf * 0.03f, centerY, p)

            p.textAlign = Paint.Align.LEFT
            canvas.drawText(ellipsize(m.awayTeam, 13), card.left + wf * 0.03f, centerY, p)

            yTop += rowH + hf * 0.055f
        }
        return bmp
    }

    /** 4. Weather Glass Widget (2x2 or compact) */
    fun renderWeatherWidget(
        ctx: Context,
        weatherOverride: WeatherData? = null,
        w: Int = 460,
        h: Int = 400
    ): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cfg = StyleConfig.fromPrefs(ctx)
        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        val wd = weatherOverride ?: LiveApis.cachedWeather(ctx)
        val (desc, emoji) = ArabicUtils.weatherConditionAr(wd.code)
        val rect = drawGlassCard(canvas, w.toFloat(), h.toFloat(), cfg)
        val wf = rect.width()
        val hf = rect.height()
        val bold = typefaceBold(ctx, cfg.fontStyle)
        val reg = typefaceRegular(ctx, cfg.fontStyle)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // City header
        p.textAlign = Paint.Align.RIGHT
        p.typeface = bold
        p.textSize = hf * 0.105f
        p.color = cfg.accent
        canvas.drawText(city.nameAr, rect.right - wf * 0.09f, rect.top + hf * 0.17f, p)

        // Emoji icon top left
        p.textAlign = Paint.Align.LEFT
        p.textSize = hf * 0.22f
        canvas.drawText(emoji, rect.left + wf * 0.08f, rect.top + hf * 0.29f, p)

        // Huge temp
        val tempStr = ArabicUtils.digits("${wd.temp}°", cfg.arabicDigits)
        p.textAlign = Paint.Align.CENTER
        p.typeface = bold
        p.textSize = hf * 0.34f
        p.color = Color.WHITE
        canvas.drawText(tempStr, rect.centerX(), rect.centerY() + hf * 0.14f, p)

        // Condition
        p.typeface = reg
        p.textSize = hf * 0.10f
        p.color = Color.argb(225, 232, 240, 255)
        canvas.drawText(desc, rect.centerX(), rect.bottom - hf * 0.23f, p)

        // High/Low + Humidity pill
        val info = ArabicUtils.digits("↑${wd.high}° ↓${wd.low}°  •  💧${wd.humidity}%", cfg.arabicDigits)
        p.textSize = hf * 0.078f
        p.color = cfg.accent
        canvas.drawText(info, rect.centerX(), rect.bottom - hf * 0.095f, p)

        return bmp
    }

    /** 5. Azkar & Daily Quran Verse Glass Widget */
    fun renderAzkarWidget(ctx: Context, w: Int = 920, h: Int = 390): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cfg = StyleConfig.fromPrefs(ctx)
        val idx = AppPrefs.getAzkarIndex(ctx) % CitiesAndContent.AZKAR_LIST.size
        val item = CitiesAndContent.AZKAR_LIST[idx]
        val rect = drawGlassCard(canvas, w.toFloat(), h.toFloat(), cfg)
        val wf = rect.width()
        val hf = rect.height()
        val amiri = ResourcesCompat.getFont(ctx, R.font.amiri_bold) ?: Typeface.SERIF
        val reg = typefaceRegular(ctx, cfg.fontStyle)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Category pill top-right
        p.textAlign = Paint.Align.RIGHT
        p.typeface = reg
        p.textSize = hf * 0.088f
        p.color = cfg.accent
        canvas.drawText("✦ ${item.category}", rect.right - wf * 0.06f, rect.top + hf * 0.17f, p)

        p.textAlign = Paint.Align.LEFT
        p.textSize = hf * 0.072f
        p.color = Color.argb(180, 220, 232, 248)
        canvas.drawText("اضغط للتالي ↻", rect.left + wf * 0.06f, rect.top + hf * 0.165f, p)

        // Center calligraphic verse/dhikr using StaticLayout
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiri
            textSize = if (item.text.length > 90) hf * 0.105f else hf * 0.132f
            color = Color.WHITE
        }
        val boxW = (wf * 0.86f).toInt()
        val layout = StaticLayout.Builder.obtain(item.text, 0, item.text.length, tp, boxW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.15f)
            .setMaxLines(4)
            .build()
        canvas.save()
        val topOffset = rect.centerY() - layout.height / 2f + hf * 0.02f
        canvas.translate(rect.left + wf * 0.07f, topOffset)
        layout.draw(canvas)
        canvas.restore()

        // Reference footer
        p.textAlign = Paint.Align.CENTER
        p.typeface = reg
        p.textSize = hf * 0.078f
        p.color = cfg.accent
        canvas.drawText(ArabicUtils.digits(item.reference, cfg.arabicDigits), rect.centerX(), rect.bottom - hf * 0.085f, p)

        return bmp
    }

    /** 6. Interactive Tasbeeh Liquid Glass Widget */
    fun renderTasbeehWidget(ctx: Context, w: Int = 460, h: Int = 400): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cfg = StyleConfig.fromPrefs(ctx)
        val count = AppPrefs.getTasbeehCount(ctx)
        val target = AppPrefs.getTasbeehTarget(ctx).coerceAtLeast(1)
        val phrase = CitiesAndContent.TASBEEH_PHRASES[AppPrefs.getTasbeehDhikrIndex(ctx) % CitiesAndContent.TASBEEH_PHRASES.size]
        val rect = drawGlassCard(canvas, w.toFloat(), h.toFloat(), cfg)
        val wf = rect.width()
        val hf = rect.height()
        val bold = typefaceBold(ctx, cfg.fontStyle)
        val reg = typefaceRegular(ctx, cfg.fontStyle)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Phrase title
        p.textAlign = Paint.Align.CENTER
        p.typeface = bold
        p.textSize = hf * 0.095f
        p.color = cfg.accent
        canvas.drawText(phrase, rect.centerX(), rect.top + hf * 0.165f, p)

        // Glass progress ring
        val cx = rect.centerX()
        val cy = rect.centerY() + hf * 0.03f
        val r = min(wf, hf) * 0.285f
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = hf * 0.045f
        p.color = Color.argb(46, 255, 255, 255)
        canvas.drawArc(oval, 0f, 360f, false, p)

        val sweep = ((count % target).let { if (it == 0 && count > 0) target else it }.toFloat() / target) * 360f
        p.color = cfg.accent
        canvas.drawArc(oval, -90f, sweep, false, p)
        p.style = Paint.Style.FILL

        // Count inside ring
        p.textAlign = Paint.Align.CENTER
        p.typeface = bold
        p.textSize = hf * 0.23f
        p.color = Color.WHITE
        canvas.drawText(ArabicUtils.digits(count.toString(), cfg.arabicDigits), cx, cy + p.textSize * 0.34f, p)

        // Footer controls label
        p.typeface = reg
        p.textSize = hf * 0.072f
        p.color = Color.argb(200, 220, 232, 248)
        canvas.drawText("اضغط للتسبيح • / ${ArabicUtils.digits(target.toString(), cfg.arabicDigits)}", cx, rect.bottom - hf * 0.08f, p)

        return bmp
    }

    private fun ellipsize(s: String, maxLen: Int): String =
        if (s.length <= maxLen) s else s.take(maxLen - 1) + "…"
}
