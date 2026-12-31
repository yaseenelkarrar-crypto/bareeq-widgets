package com.bareeq.glasswidgets.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.core.ArabicUtils
import com.bareeq.glasswidgets.core.FontStyle
import com.bareeq.glasswidgets.core.GlassStyle
import com.bareeq.glasswidgets.data.CitiesAndContent
import com.bareeq.glasswidgets.data.MatchItem
import com.bareeq.glasswidgets.data.PrayerCalculator
import com.bareeq.glasswidgets.data.WeatherData
import com.bareeq.glasswidgets.render.WallpaperRenderer
import com.bareeq.glasswidgets.render.WidgetRenderer
import com.bareeq.glasswidgets.widgets.*

class HomeWidgetsTabs(
    private val ctx: Context,
    private val tajBold: Typeface,
    private val tajMed: Typeface,
    private val amiri: Typeface,
    private val onSwitchTab: (Int) -> Unit,
    private val onPickCity: () -> Unit,
    private val onStyleChanged: () -> Unit,
    private val getMatches: () -> List<MatchItem>,
    private val getWeather: () -> WeatherData
) {
    private val dp = ctx.resources.displayMetrics.density
    private fun d(v: Number) = (v.toFloat() * dp).toInt()

    // Live views updated by 1s ticker
    var homeClockImg: ImageView? = null
    var homePrayerImg: ImageView? = null
    var homeMatchesImg: ImageView? = null
    var homeWeatherImg: ImageView? = null
    var homeAzkarImg: ImageView? = null
    var homeCountdownTv: TextView? = null
    var homeCityChipTv: TextView? = null
    var homeBgPreview: ImageView? = null

    private var widgetPreviews = mutableMapOf<String, ImageView>()

    fun buildHomeTab(): View {
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(d(16), d(16), d(16), d(110))
        }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        // Header row
        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, d(26), 0, d(12))
        }
        val brandCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        brandCol.addView(TextView(ctx).apply {
            text = "بَرِيق"
            typeface = amiri
            textSize = 30f
            setTextColor(Color.WHITE)
        })
        brandCol.addView(TextView(ctx).apply {
            text = "استوديو الويدجت العربية الزجاجية"
            typeface = tajMed
            textSize = 12f
            setTextColor(Color.argb(190, 210, 224, 245))
        })
        header.addView(brandCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        val cityChip = TextView(ctx).apply {
            text = "📍 ${city.nameAr}"
            typeface = tajBold
            textSize = 13f
            setTextColor(AppPrefs.getAccentColor(ctx))
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding(d(14), d(8), d(14), d(8))
            setOnClickListener { onPickCity() }
        }
        homeCityChipTv = cityChip
        header.addView(cityChip)
        col.addView(header)

        // Live countdown status banner
        val statusBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding(d(14), d(11), d(14), d(11))
        }
        val cdTv = TextView(ctx).apply {
            text = nextPrayerLine()
            typeface = tajBold
            textSize = 13f
            setTextColor(Color.WHITE)
        }
        homeCountdownTv = cdTv
        statusBar.addView(cdTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        statusBar.addView(TextView(ctx).apply {
            text = "التفاصيل ❮"
            typeface = tajBold
            textSize = 12f
            setTextColor(AppPrefs.getAccentColor(ctx))
            setOnClickListener { onSwitchTab(4) }
        })
        col.addView(statusBar, lpMatch(bottom = 14))

        // Interactive Phone Home-Screen Simulator
        val phoneFrame = FrameLayout(ctx).apply {
            background = GradientDrawable().apply {
                cornerRadius = 28 * dp
                setColor(0xFF0A0F1A.toInt())
                setStroke(d(2), Color.argb(85, 255, 255, 255))
            }
            clipToOutline = true
        }
        val wpBg = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(WallpaperRenderer.renderThumbnail(CitiesAndContent.wallpaperById(AppPrefs.getWallpaperId(ctx)), 540, 960))
        }
        homeBgPreview = wpBg
        phoneFrame.addView(wpBg, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val simContent = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(d(12), d(14), d(12), d(16))
        }
        simContent.addView(TextView(ctx).apply {
            text = "معاينة حية لشاشة تليفونك"
            typeface = tajBold
            textSize = 11.5f
            gravity = Gravity.CENTER
            setTextColor(Color.argb(215, 255, 255, 255))
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding(d(10), d(4), d(10), d(4))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = d(10)
        })

        // Clock Widget
        val cImg = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setImageBitmap(WidgetRenderer.renderClockCard(ctx, drawTime = true))
            setOnClickListener { onSwitchTab(1) }
        }
        homeClockImg = cImg
        simContent.addView(cImg, lpMatch(bottom = 10))

        // Row: Weather + Prayer Mini/Full
        val pImg = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setImageBitmap(WidgetRenderer.renderPrayerWidget(ctx))
            setOnClickListener { onSwitchTab(1) }
        }
        homePrayerImg = pImg
        simContent.addView(pImg, lpMatch(bottom = 10))

        val mImg = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setImageBitmap(WidgetRenderer.renderMatchesWidget(ctx, getMatches()))
            setOnClickListener { onSwitchTab(2) }
        }
        homeMatchesImg = mImg
        simContent.addView(mImg, lpMatch(bottom = 10))

        // Bottom 2-col row: Weather + Azkar
        val pairRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val wImg = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setImageBitmap(WidgetRenderer.renderWeatherWidget(ctx, getWeather()))
            setOnClickListener { onSwitchTab(1) }
        }
        homeWeatherImg = wImg
        pairRow.addView(wImg, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.48f).apply {
            marginEnd = d(6)
        })

        val aImg = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setImageBitmap(WidgetRenderer.renderAzkarWidget(ctx, 640, 400))
            setOnClickListener {
                AppPrefs.setAzkarIndex(ctx, (AppPrefs.getAzkarIndex(ctx) + 1) % CitiesAndContent.AZKAR_LIST.size)
                refreshHomePreviews()
                WidgetUpdater.refreshAll(ctx)
            }
        }
        homeAzkarImg = aImg
        pairRow.addView(aImg, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.72f).apply {
            marginStart = d(6)
        })
        simContent.addView(pairRow)

        phoneFrame.addView(simContent, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        col.addView(phoneFrame, lpMatch(bottom = 16))

        // Quick Action Grid (2x2)
        val gridTitle = TextView(ctx).apply {
            text = "وصول سريع"
            typeface = tajBold
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, d(8))
        }
        col.addView(gridTitle)

        val qr1 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        qr1.addView(quickCard("🧩", "تخصيص وإضافة ويدجت", "عدّل الزجاج والألوان", 0xFF34D399.toInt()) { onSwitchTab(1) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = d(6) })
        qr1.addView(quickCard("⚽", "ماتشات اليوم مباشرة", "دوريات عربية وأوروبية", 0xFF38BDF8.toInt()) { onSwitchTab(2) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = d(6) })
        col.addView(qr1, lpMatch(bottom = 10))

        val qr2 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        qr2.addView(quickCard("🎨", "خلفيات 4K فاخرة", "١٢ تصميم جاهز أوفلاين", 0xFFF5C86B.toInt()) { onSwitchTab(3) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = d(6) })
        qr2.addView(quickCard("📿", "أذكار وسبحة ذكية", "مرتبطة بالويدجت فورًا", 0xFFA78BFA.toInt()) { onSwitchTab(4) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = d(6) })
        col.addView(qr2)

        scroll.addView(col)
        return scroll
    }

    fun buildWidgetsTab(): View {
        widgetPreviews.clear()
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(d(16), d(16), d(16), d(115))
        }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        col.addView(TextView(ctx).apply {
            text = "استوديو الويدجت"
            typeface = tajBold
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, d(26), 0, d(4))
        })
        col.addView(TextView(ctx).apply {
            text = "خصّص شكل الزجاج والخطوط والأرقام ثم أضف أي ويدجت مباشرة لشاشتك الرئيسية."
            typeface = tajMed
            textSize = 13f
            setTextColor(Color.argb(195, 210, 224, 245))
            setPadding(0, 0, 0, d(14))
        })

        // Deep Customizer Glass Panel
        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding(d(16), d(14), d(16), d(16))
        }
        panel.addView(TextView(ctx).apply {
            text = "✦  تخصيص الزجاج السائل (يطبق على الكل)"
            typeface = tajBold
            textSize = 15f
            setTextColor(AppPrefs.getAccentColor(ctx))
            setPadding(0, 0, 0, d(10))
        })

        // Glass Style selector row
        panel.addView(smallLabel("نمط الزجاج:"))
        val styleRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, d(6), 0, d(12))
        }
        val styleChips = mutableListOf<TextView>()
        GlassStyle.entries.forEach { gs ->
            val chip = TextView(ctx).apply {
                text = gs.labelAr
                typeface = tajBold
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(d(8), d(8), d(8), d(8))
                setOnClickListener {
                    AppPrefs.setGlassStyle(ctx, gs)
                    updateChipStates(styleChips, GlassStyle.entries.indexOf(gs))
                    refreshAllPreviewsAndWidgets()
                }
            }
            styleChips.add(chip)
            styleRow.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = d(4); marginStart = d(4)
            })
        }
        updateChipStates(styleChips, GlassStyle.entries.indexOf(AppPrefs.getGlassStyle(ctx)))
        panel.addView(styleRow)

        // Font Style selector row
        panel.addView(smallLabel("نوع الخط العربي:"))
        val fontRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, d(6), 0, d(12))
        }
        val fontChips = mutableListOf<TextView>()
        FontStyle.entries.forEach { fs ->
            val chip = TextView(ctx).apply {
                text = fs.labelAr
                typeface = tajBold
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(d(8), d(8), d(8), d(8))
                setOnClickListener {
                    AppPrefs.setFontStyle(ctx, fs)
                    updateChipStates(fontChips, FontStyle.entries.indexOf(fs))
                    refreshAllPreviewsAndWidgets()
                }
            }
            fontChips.add(chip)
            fontRow.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = d(4); marginStart = d(4)
            })
        }
        updateChipStates(fontChips, FontStyle.entries.indexOf(AppPrefs.getFontStyle(ctx)))
        panel.addView(fontRow)

        // Opacity slider
        val opLabel = smallLabel("درجة الشفافية: ${AppPrefs.getOpacity(ctx)}%")
        panel.addView(opLabel)
        panel.addView(SeekBar(ctx).apply {
            max = 80
            progress = (AppPrefs.getOpacity(ctx) - 12).coerceIn(0, 80)
            progressTintList = ColorStateList.valueOf(AppPrefs.getAccentColor(ctx))
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + 12
                    opLabel.text = "درجة الشفافية: $v%"
                    if (fromUser) {
                        AppPrefs.setOpacity(ctx, v)
                        refreshAllPreviewsAndWidgets(syncHomeWidgets = false)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { WidgetUpdater.refreshAll(ctx) }
            })
        })

        // Corner Radius slider
        val radLabel = smallLabel("استدارة الحواف: ${AppPrefs.getCornerRadiusDp(ctx)} dp")
        panel.addView(radLabel.apply { setPadding(0, d(8), 0, 0) })
        panel.addView(SeekBar(ctx).apply {
            max = 28
            progress = (AppPrefs.getCornerRadiusDp(ctx) - 8).coerceIn(0, 28)
            progressTintList = ColorStateList.valueOf(AppPrefs.getAccentColor(ctx))
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + 8
                    radLabel.text = "استدارة الحواف: $v dp"
                    if (fromUser) {
                        AppPrefs.setCornerRadiusDp(ctx, v)
                        refreshAllPreviewsAndWidgets(syncHomeWidgets = false)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { WidgetUpdater.refreshAll(ctx) }
            })
        })

        // Accent color swatches
        panel.addView(smallLabel("لون التمييز والإضاءة:").apply { setPadding(0, d(10), 0, d(6)) })
        val swatchRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, d(2), 0, d(12))
        }
        val swatchViews = mutableListOf<View>()
        AppPrefs.ACCENT_SWATCHES.forEach { colorVal ->
            val v = View(ctx).apply {
                setOnClickListener {
                    AppPrefs.setAccentColor(ctx, colorVal)
                    swatchViews.forEachIndexed { i, sv ->
                        val c = AppPrefs.ACCENT_SWATCHES[i]
                        sv.background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(c)
                            if (c == colorVal) setStroke(d(3), Color.WHITE)
                            else setStroke(d(1), Color.argb(80, 255, 255, 255))
                        }
                    }
                    refreshAllPreviewsAndWidgets()
                }
            }
            val selected = colorVal == AppPrefs.getAccentColor(ctx)
            v.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colorVal)
                if (selected) setStroke(d(3), Color.WHITE)
                else setStroke(d(1), Color.argb(80, 255, 255, 255))
            }
            swatchViews.add(v)
            swatchRow.addView(v, LinearLayout.LayoutParams(d(32), d(32)).apply {
                marginEnd = d(8)
            })
        }
        panel.addView(swatchRow)

        // Toggle row: Arabic Digits + 24h Format
        val toggleRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val arDigitBtn = TextView(ctx).apply {
            fun label() = if (AppPrefs.isArabicDigits(ctx)) "الأرقام: عربية (١٢٣)" else "الأرقام: إنجليزية (123)"
            text = label()
            typeface = tajBold
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding(d(10), d(10), d(10), d(10))
            setOnClickListener {
                AppPrefs.setArabicDigits(ctx, !AppPrefs.isArabicDigits(ctx))
                text = label()
                refreshAllPreviewsAndWidgets()
            }
        }
        val h24Btn = TextView(ctx).apply {
            fun label() = if (AppPrefs.isHour24(ctx)) "الساعة: ٢٤ ساعة" else "الساعة: ١٢ ساعة (ص/م)"
            text = label()
            typeface = tajBold
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding(d(10), d(10), d(10), d(10))
            setOnClickListener {
                AppPrefs.setHour24(ctx, !AppPrefs.isHour24(ctx))
                text = label()
                refreshAllPreviewsAndWidgets()
            }
        }
        toggleRow.addView(arDigitBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = d(5) })
        toggleRow.addView(h24Btn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = d(5) })
        panel.addView(toggleRow)

        // Apply button
        panel.addView(TextView(ctx).apply {
            text = "تطبيق التصميم على كل الويدجت فورًا ✨"
            typeface = tajBold
            textSize = 14f
            setTextColor(0xFF061318.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_btn_primary)
            setPadding(d(14), d(12), d(14), d(12))
            setOnClickListener {
                WidgetUpdater.refreshAll(ctx)
                onStyleChanged()
                Toast.makeText(ctx, "تم تحديث كل الويدجت بالشكل الجديد ✅", Toast.LENGTH_SHORT).show()
            }
        }, lpMatch(top = 12))

        col.addView(panel, lpMatch(bottom = 18))

        // Gallery of 6 real pin-able widgets
        val widgetsMeta = listOf(
            Triple("clock", "الساعة والتاريخ الهجري (4×2)", ClockWidgetProvider::class.java),
            Triple("prayer", "مواقيت الصلاة والعدّاد (4×2)", PrayerWidgetProvider::class.java),
            Triple("matches", "ماتشات اليوم المباشرة (4×2)", MatchesWidgetProvider::class.java),
            Triple("weather", "الطقس الزجاجي المباشر (2×2)", WeatherWidgetProvider::class.java),
            Triple("azkar", "الأذكار والآية اليومية (4×2)", AzkarWidgetProvider::class.java),
            Triple("tasbeeh", "السبحة التفاعلية باللمس (2×2)", TasbeehWidgetProvider::class.java)
        )

        widgetsMeta.forEach { (key, title, cls) ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_glass_card)
                setPadding(d(14), d(14), d(14), d(14))
            }
            val headRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, d(10))
            }
            headRow.addView(TextView(ctx).apply {
                text = title
                typeface = tajBold
                textSize = 14.5f
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            headRow.addView(TextView(ctx).apply {
                text = "إضافة للشاشة +"
                typeface = tajBold
                textSize = 12f
                setTextColor(0xFF071117.toInt())
                setBackgroundResource(R.drawable.bg_btn_gold)
                setPadding(d(12), d(7), d(12), d(7))
                setOnClickListener { requestPinWidget(cls, title) }
            })
            card.addView(headRow)

            val preview = ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
                setImageBitmap(renderWidgetBitmapByKey(key))
            }
            widgetPreviews[key] = preview
            card.addView(preview, LinearLayout.LayoutParams(
                if (key == "weather" || key == "tasbeeh") d(210) else ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER_HORIZONTAL })

            col.addView(card, lpMatch(bottom = 14))
        }

        scroll.addView(col)
        return scroll
    }

    private fun renderWidgetBitmapByKey(key: String) = when (key) {
        "clock" -> WidgetRenderer.renderClockCard(ctx, drawTime = true)
        "prayer" -> WidgetRenderer.renderPrayerWidget(ctx)
        "matches" -> WidgetRenderer.renderMatchesWidget(ctx, getMatches())
        "weather" -> WidgetRenderer.renderWeatherWidget(ctx, getWeather())
        "azkar" -> WidgetRenderer.renderAzkarWidget(ctx)
        else -> WidgetRenderer.renderTasbeehWidget(ctx)
    }

    fun refreshHomePreviews() {
        homeBgPreview?.setImageBitmap(
            WallpaperRenderer.renderThumbnail(CitiesAndContent.wallpaperById(AppPrefs.getWallpaperId(ctx)), 540, 960)
        )
        homeClockImg?.setImageBitmap(WidgetRenderer.renderClockCard(ctx, drawTime = true))
        homePrayerImg?.setImageBitmap(WidgetRenderer.renderPrayerWidget(ctx))
        homeMatchesImg?.setImageBitmap(WidgetRenderer.renderMatchesWidget(ctx, getMatches()))
        homeWeatherImg?.setImageBitmap(WidgetRenderer.renderWeatherWidget(ctx, getWeather()))
        homeAzkarImg?.setImageBitmap(WidgetRenderer.renderAzkarWidget(ctx, 640, 400))
        homeCityChipTv?.text = "📍 ${CitiesAndContent.cityById(AppPrefs.getCityId(ctx)).nameAr}"
        homeCityChipTv?.setTextColor(AppPrefs.getAccentColor(ctx))
        homeCountdownTv?.text = nextPrayerLine()
    }

    fun tickLive() {
        homeCountdownTv?.text = nextPrayerLine()
        homePrayerImg?.setImageBitmap(WidgetRenderer.renderPrayerWidget(ctx))
    }

    private fun refreshAllPreviewsAndWidgets(syncHomeWidgets: Boolean = true) {
        refreshHomePreviews()
        widgetPreviews.forEach { (k, iv) -> iv.setImageBitmap(renderWidgetBitmapByKey(k)) }
        if (syncHomeWidgets) {
            WidgetUpdater.refreshAll(ctx)
            onStyleChanged()
        }
    }

    private fun nextPrayerLine(): String {
        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        val sc = PrayerCalculator.getSchedule(city, AppPrefs.getPrayerMethod(ctx))
        val cd = sc.countdownFormatted(AppPrefs.isArabicDigits(ctx))
        return "🕌 ${sc.nextPrayer.nameAr} بعد $cd"
    }

    private fun requestPinWidget(cls: Class<*>, title: String) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val provider = ComponentName(ctx, cls)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
            val ok = mgr.requestPinAppWidget(provider, null, null)
            if (ok) {
                Toast.makeText(ctx, "وافق على النافذة لإضافة ($title) للشاشة الرئيسية ✨", Toast.LENGTH_LONG).show()
                return
            }
        }
        AlertDialog.Builder(ctx)
            .setTitle("إضافة $title")
            .setMessage(
                "لإضافة الويدجت على أي تليفون (سامسونج، شاومي، أوبو، ريلمي، بيكسل):\n\n" +
                    "1. اضغط مطوّلاً على مكان فاضي في الشاشة الرئيسية.\n" +
                    "2. اختر «الويدجت / Widgets».\n" +
                    "3. ابحث عن «بَرِيق» واسحب الويدجت اللي تحبه!"
            )
            .setPositiveButton("فهمت", null)
            .show()
    }

    private fun updateChipStates(chips: List<TextView>, selectedIdx: Int) {
        val accent = AppPrefs.getAccentColor(ctx)
        chips.forEachIndexed { idx, tv ->
            val sel = idx == selectedIdx
            tv.background = GradientDrawable().apply {
                cornerRadius = 100 * dp
                if (sel) {
                    setColor(accent)
                } else {
                    setColor(Color.argb(34, 255, 255, 255))
                    setStroke(d(1), Color.argb(56, 255, 255, 255))
                }
            }
            tv.setTextColor(if (sel) 0xFF071117.toInt() else Color.WHITE)
        }
    }

    private fun quickCard(emoji: String, title: String, sub: String, color: Int, onClick: () -> Unit): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding(d(14), d(14), d(14), d(14))
            setOnClickListener { onClick() }
            addView(TextView(ctx).apply {
                text = emoji
                textSize = 22f
            })
            addView(TextView(ctx).apply {
                text = title
                typeface = tajBold
                textSize = 13.5f
                setTextColor(Color.WHITE)
                setPadding(0, d(6), 0, d(2))
            })
            addView(TextView(ctx).apply {
                text = sub
                typeface = tajMed
                textSize = 11f
                setTextColor(color)
            })
        }

    private fun smallLabel(t: String) = TextView(ctx).apply {
        text = t
        typeface = tajBold
        textSize = 12.5f
        setTextColor(Color.argb(225, 232, 240, 255))
    }

    private fun lpMatch(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(top)
            bottomMargin = d(bottom)
        }
}
