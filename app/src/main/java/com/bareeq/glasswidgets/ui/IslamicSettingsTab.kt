package com.bareeq.glasswidgets.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.core.ArabicUtils
import com.bareeq.glasswidgets.core.PrayerMethod
import com.bareeq.glasswidgets.data.CitiesAndContent
import com.bareeq.glasswidgets.data.PrayerCalculator
import com.bareeq.glasswidgets.widgets.WidgetUpdater
import java.util.Calendar
import java.util.TimeZone

class IslamicSettingsTab(
    private val ctx: Context,
    private val tajBold: Typeface,
    private val tajMed: Typeface,
    private val amiri: Typeface,
    private val onPickCity: () -> Unit,
    private val onSettingsChanged: () -> Unit
) {
    private val dp = ctx.resources.displayMetrics.density
    private fun d(v: Number) = (v.toFloat() * dp).toInt()

    private var countdownTv: TextView? = null
    private var tasbeehCountTv: TextView? = null
    private var tasbeehPhraseTv: TextView? = null
    private var tasbeehTotalTv: TextView? = null

    fun buildTab(): View {
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(d(16), d(16), d(16), d(115))
        }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        val method = AppPrefs.getPrayerMethod(ctx)
        val sc = PrayerCalculator.getSchedule(city, method)
        val arDigits = AppPrefs.isArabicDigits(ctx)
        val h24 = AppPrefs.isHour24(ctx)
        val accent = AppPrefs.getAccentColor(ctx)
        val cal = Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId))

        col.addView(TextView(ctx).apply {
            text = "الأذكار والصلاة 📿"
            typeface = tajBold
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, d(26), 0, d(4))
        })
        col.addView(TextView(ctx).apply {
            text = "${ArabicUtils.dayName(cal)} • ${ArabicUtils.hijriDate(cal, arDigits)} • ${ArabicUtils.gregorianDate(cal, arDigits)}"
            typeface = tajMed
            textSize = 12.5f
            setTextColor(accent)
            setPadding(0, 0, 0, d(14))
        })

        // Prayer Times Card
        val prayerCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding(d(16), d(16), d(16), d(16))
        }
        val pHead = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, d(10))
        }
        val pTitleCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        pTitleCol.addView(TextView(ctx).apply {
            text = "مواقيت الصلاة • ${city.nameAr}"
            typeface = tajBold
            textSize = 16f
            setTextColor(Color.WHITE)
        })
        val cd = TextView(ctx).apply {
            text = "الصلاة القادمة: ${sc.nextPrayer.nameAr} بعد ${sc.countdownFormatted(arDigits)}"
            typeface = tajBold
            textSize = 13f
            setTextColor(accent)
        }
        countdownTv = cd
        pTitleCol.addView(cd)
        pHead.addView(pTitleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        pHead.addView(TextView(ctx).apply {
            text = "تغيير المدينة"
            typeface = tajBold
            textSize = 11.5f
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding(d(12), d(7), d(12), d(7))
            setOnClickListener { onPickCity() }
        })
        prayerCard.addView(pHead)

        sc.entries.forEach { entry ->
            val isNext = entry.key == sc.nextPrayer.key
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(d(12), d(9), d(12), d(9))
                if (isNext) {
                    background = GradientDrawable().apply {
                        cornerRadius = 12 * dp
                        setColor(Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent)))
                        setStroke(d(1), accent)
                    }
                }
            }
            row.addView(TextView(ctx).apply {
                text = (if (isNext) "✦ " else "") + entry.nameAr
                typeface = tajBold
                textSize = 14f
                setTextColor(if (isNext) accent else Color.WHITE)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val (tStr, suf) = ArabicUtils.formatTime(entry.hour24, entry.minute, h24, arDigits)
            row.addView(TextView(ctx).apply {
                text = "$tStr $suf".trim()
                typeface = tajBold
                textSize = 14.5f
                setTextColor(Color.WHITE)
            })
            prayerCard.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = d(4) })
        }
        col.addView(prayerCard, lpMatch(bottom = 14))

        // Interactive Haptic Tasbeeh Card (synced with home widget!)
        val tCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding(d(18), d(18), d(18), d(18))
        }
        tCard.addView(TextView(ctx).apply {
            text = "السبحة الإلكترونية (مرتبطة بالويدجت)"
            typeface = tajBold
            textSize = 15f
            setTextColor(Color.WHITE)
        })
        val pPhrase = TextView(ctx).apply {
            text = CitiesAndContent.TASBEEH_PHRASES[AppPrefs.getTasbeehDhikrIndex(ctx) % CitiesAndContent.TASBEEH_PHRASES.size]
            typeface = amiri
            textSize = 24f
            setTextColor(accent)
            setPadding(0, d(6), 0, d(10))
        }
        tasbeehPhraseTv = pPhrase
        tCard.addView(pPhrase)

        val ringBtn = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                colors = intArrayOf(Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.argb(30, 255, 255, 255))
                setStroke(d(3), accent)
            }
            setOnClickListener {
                val c = AppPrefs.getTasbeehCount(ctx) + 1
                val tot = AppPrefs.getTasbeehTotal(ctx) + 1
                AppPrefs.setTasbeehCount(ctx, c)
                AppPrefs.setTasbeehTotal(ctx, tot)
                updateTasbeehUi()
                WidgetUpdater.refreshAll(ctx)
                vibrateLight()
            }
        }
        val cTv = TextView(ctx).apply {
            text = ArabicUtils.digits(AppPrefs.getTasbeehCount(ctx).toString(), arDigits)
            typeface = tajBold
            textSize = 38f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        tasbeehCountTv = cTv
        ringBtn.addView(cTv)
        ringBtn.addView(TextView(ctx).apply {
            text = "اضغط للتسبيح"
            typeface = tajMed
            textSize = 11f
            setTextColor(Color.argb(210, 230, 240, 255))
        })
        tCard.addView(ringBtn, LinearLayout.LayoutParams(d(140), d(140)))

        val totTv = TextView(ctx).apply {
            text = "إجمالي التسبيحات: ${ArabicUtils.digits(AppPrefs.getTasbeehTotal(ctx).toString(), arDigits)}"
            typeface = tajMed
            textSize = 12f
            setTextColor(Color.argb(190, 210, 224, 245))
            setPadding(0, d(10), 0, d(12))
        }
        tasbeehTotalTv = totTv
        tCard.addView(totTv)

        val tBtns = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        tBtns.addView(TextView(ctx).apply {
            text = "تغيير الذكر ↻"
            typeface = tajBold
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding(d(12), d(9), d(12), d(9))
            setOnClickListener {
                val nx = (AppPrefs.getTasbeehDhikrIndex(ctx) + 1) % CitiesAndContent.TASBEEH_PHRASES.size
                AppPrefs.setTasbeehDhikrIndex(ctx, nx)
                AppPrefs.setTasbeehCount(ctx, 0)
                updateTasbeehUi()
                WidgetUpdater.refreshAll(ctx)
            }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = d(6) })
        tBtns.addView(TextView(ctx).apply {
            text = "تصفير العدّاد"
            typeface = tajBold
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding(d(12), d(9), d(12), d(9))
            setOnClickListener {
                AppPrefs.setTasbeehCount(ctx, 0)
                updateTasbeehUi()
                WidgetUpdater.refreshAll(ctx)
            }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = d(6) })
        tCard.addView(tBtns, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(tCard, lpMatch(bottom = 14))

        // Azkar Checklist
        col.addView(TextView(ctx).apply {
            text = "مختارات الأذكار والآيات"
            typeface = tajBold
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, d(4), 0, d(8))
        })
        CitiesAndContent.AZKAR_LIST.take(6).forEach { z ->
            var left = z.targetCount
            val zCard = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_glass_card)
                setPadding(d(15), d(13), d(15), d(13))
            }
            val topZ = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            topZ.addView(TextView(ctx).apply {
                text = "✦ ${z.category}"
                typeface = tajBold
                textSize = 11.5f
                setTextColor(accent)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val cntPill = TextView(ctx).apply {
                text = "متبقي ${ArabicUtils.digits(left.toString(), arDigits)}"
                typeface = tajBold
                textSize = 11f
                setTextColor(Color.WHITE)
                setBackgroundResource(R.drawable.bg_glass_pill)
                setPadding(d(10), d(3), d(10), d(3))
            }
            topZ.addView(cntPill)
            zCard.addView(topZ)
            zCard.addView(TextView(ctx).apply {
                text = z.text
                typeface = amiri
                textSize = 18.5f
                setLineSpacing(6f, 1.25f)
                setTextColor(Color.WHITE)
                setPadding(0, d(8), 0, d(4))
            })
            zCard.addView(TextView(ctx).apply {
                text = z.reference
                typeface = tajMed
                textSize = 11f
                setTextColor(Color.argb(185, 210, 224, 245))
            })
            zCard.setOnClickListener {
                if (left > 0) {
                    left--
                    vibrateLight()
                    cntPill.text = if (left == 0) "تم ✓" else "متبقي ${ArabicUtils.digits(left.toString(), AppPrefs.isArabicDigits(ctx))}"
                    if (left == 0) cntPill.setTextColor(0xFF34D399.toInt())
                }
            }
            col.addView(zCard, lpMatch(bottom = 10))
        }

        // Settings section
        col.addView(TextView(ctx).apply {
            text = "الإعدادات"
            typeface = tajBold
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, d(8), 0, d(8))
        })

        col.addView(settingsRow("طريقة حساب الصلاة", method.labelAr) {
            val names = PrayerMethod.entries.map { it.labelAr }.toTypedArray()
            AlertDialog.Builder(ctx)
                .setTitle("طريقة حساب الصلاة")
                .setItems(names) { _, which ->
                    AppPrefs.setPrayerMethod(ctx, PrayerMethod.entries[which])
                    WidgetUpdater.refreshAll(ctx)
                    onSettingsChanged()
                }
                .show()
        }, lpMatch(bottom = 8))

        col.addView(settingsRow("تحديث كل الويدجت على الشاشة", "إعادة رسم وتحديث فوري") {
            WidgetUpdater.refreshAll(ctx)
            Toast.makeText(ctx, "تم تحديث كل الويدجت بنجاح ✨", Toast.LENGTH_SHORT).show()
        }, lpMatch(bottom = 8))

        col.addView(settingsRow("إعادة عرض شاشة الترحيب", "شاهد الدخل الأنيميشن مرة تانية") {
            ctx.startActivity(Intent(ctx, SplashActivity::class.java).putExtra("replay", true))
        }, lpMatch(bottom = 8))

        col.addView(settingsRow("حول بَرِيق", "الإصدار 1.0.0 • بديل فاخر وسريع") {
            AlertDialog.Builder(ctx)
                .setTitle("بَرِيق — ودجت عربية فاخرة")
                .setMessage(
                    "تطبيق ويدجت عربي زجاجي متكامل يعمل أوفلاين وأونلاين:\n" +
                        "• ٦ ويدجت أصلية للشاشة الرئيسية\n" +
                        "• ماتشات اليوم مباشرة من ٨ دوريات\n" +
                        "• ١٢ خلفية 4K زجاجية وإسلامية فاخرة\n" +
                        "• مواقيت صلاة دقيقة وأذكار وسبحة إلكترونية\n\n" +
                        "الإصدار 1.0.0"
                )
                .setPositiveButton("تمام", null)
                .show()
        })

        scroll.addView(col)
        return scroll
    }

    fun tickLive() {
        val city = CitiesAndContent.cityById(AppPrefs.getCityId(ctx))
        val sc = PrayerCalculator.getSchedule(city, AppPrefs.getPrayerMethod(ctx))
        countdownTv?.text = "الصلاة القادمة: ${sc.nextPrayer.nameAr} بعد ${sc.countdownFormatted(AppPrefs.isArabicDigits(ctx))}"
    }

    private fun updateTasbeehUi() {
        val ar = AppPrefs.isArabicDigits(ctx)
        tasbeehCountTv?.text = ArabicUtils.digits(AppPrefs.getTasbeehCount(ctx).toString(), ar)
        tasbeehPhraseTv?.text = CitiesAndContent.TASBEEH_PHRASES[AppPrefs.getTasbeehDhikrIndex(ctx) % CitiesAndContent.TASBEEH_PHRASES.size]
        tasbeehTotalTv?.text = "إجمالي التسبيحات: ${ArabicUtils.digits(AppPrefs.getTasbeehTotal(ctx).toString(), ar)}"
    }

    private fun settingsRow(title: String, sub: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding(d(16), d(13), d(16), d(13))
            setOnClickListener { onClick() }
            val textCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            textCol.addView(TextView(ctx).apply {
                text = title
                typeface = tajBold
                textSize = 14f
                setTextColor(Color.WHITE)
            })
            textCol.addView(TextView(ctx).apply {
                text = sub
                typeface = tajMed
                textSize = 12f
                setTextColor(Color.argb(190, 210, 224, 245))
            })
            addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(ctx).apply {
                text = "❮"
                typeface = tajBold
                textSize = 16f
                setTextColor(AppPrefs.getAccentColor(ctx))
            })
        }

    @Suppress("DEPRECATION")
    private fun vibrateLight() {
        try {
            val vib = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vib.vibrate(18)
            }
        } catch (_: Exception) {
        }
    }

    private fun lpMatch(bottom: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = d(bottom)
        }
}
