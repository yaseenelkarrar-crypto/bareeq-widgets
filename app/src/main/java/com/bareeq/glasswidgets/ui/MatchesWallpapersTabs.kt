package com.bareeq.glasswidgets.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.core.ArabicUtils
import com.bareeq.glasswidgets.data.CitiesAndContent
import com.bareeq.glasswidgets.data.LiveApis
import com.bareeq.glasswidgets.data.MatchItem
import com.bareeq.glasswidgets.render.WallpaperRenderer
import com.bareeq.glasswidgets.widgets.WidgetUpdater

class MatchesWallpapersTabs(
    private val ctx: Context,
    private val tajBold: Typeface,
    private val tajMed: Typeface,
    private val onRefreshMatches: () -> Unit,
    private val onPinnedChanged: () -> Unit,
    private val getMatches: () -> List<MatchItem>
) {
    private val dp = ctx.resources.displayMetrics.density
    private fun d(v: Number) = (v.toFloat() * dp).toInt()

    private var selectedLeague = "all"
    private var selectedWpCat = "الكل"
    private var matchesListBox: LinearLayout? = null
    private var matchesStatusTv: TextView? = null

    fun buildMatchesTab(): View {
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(d(16), d(16), d(16), d(115))
        }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        val head = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, d(26), 0, d(6))
        }
        val titleCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(TextView(ctx).apply {
            text = "ماتشات اليوم ⚽"
            typeface = tajBold
            textSize = 24f
            setTextColor(Color.WHITE)
        })
        val stTv = TextView(ctx).apply {
            text = "تحديث مباشر من أشهر الدوريات العربية والأوروبية"
            typeface = tajMed
            textSize = 12f
            setTextColor(Color.argb(195, 210, 224, 245))
        }
        matchesStatusTv = stTv
        titleCol.addView(stTv)
        head.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        head.addView(TextView(ctx).apply {
            text = "تحديث ↻"
            typeface = tajBold
            textSize = 13f
            setTextColor(0xFF061318.toInt())
            setBackgroundResource(R.drawable.bg_btn_primary)
            setPadding(d(14), d(9), d(14), d(9))
            setOnClickListener {
                stTv.text = "جارٍ جلب أحدث النتائج مباشرة…"
                onRefreshMatches()
            }
        })
        col.addView(head)

        // League filter chips horizontal scroll
        val chipScroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, d(10), 0, d(12))
        }
        val chipRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val chips = mutableListOf<Pair<String, TextView>>()
        LiveApis.LEAGUES.forEach { lg ->
            val tv = TextView(ctx).apply {
                text = lg.nameAr
                typeface = tajBold
                textSize = 12.5f
                setPadding(d(14), d(8), d(14), d(8))
                setOnClickListener {
                    selectedLeague = lg.code
                    updateLeagueChips(chips)
                    renderMatchesList()
                }
            }
            chips.add(lg.code to tv)
            chipRow.addView(tv, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = d(8) })
        }
        updateLeagueChips(chips)
        chipScroll.addView(chipRow)
        col.addView(chipScroll)

        // Matches container
        val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        matchesListBox = box
        col.addView(box)

        renderMatchesList()
        scroll.addView(col)
        return scroll
    }

    fun renderMatchesList(statusOverride: String? = null) {
        val box = matchesListBox ?: return
        box.removeAllViews()
        if (statusOverride != null) matchesStatusTv?.text = statusOverride

        val all = getMatches()
        val filtered = if (selectedLeague == "all") all else all.filter { it.leagueCode == selectedLeague }
        val arDigits = AppPrefs.isArabicDigits(ctx)
        val accent = AppPrefs.getAccentColor(ctx)
        val pinnedId = AppPrefs.getPinnedMatchId(ctx)

        if (filtered.isEmpty()) {
            box.addView(TextView(ctx).apply {
                text = "لا توجد مباريات في هذا الدوري الآن — جرّب اختيار «الكل»."
                typeface = tajMed
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(Color.argb(200, 210, 224, 245))
                setBackgroundResource(R.drawable.bg_glass_card)
                setPadding(d(18), d(28), d(18), d(28))
            })
            return
        }

        filtered.forEach { m ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_glass_card)
                setPadding(d(14), d(13), d(14), d(13))
            }

            // Top row: League + Status badge
            val top = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, d(10))
            }
            top.addView(TextView(ctx).apply {
                text = "🏆 ${m.leagueNameAr}"
                typeface = tajBold
                textSize = 11.5f
                setTextColor(Color.argb(215, 220, 232, 248))
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val badge = TextView(ctx).apply {
                text = when (m.status) {
                    "LIVE", "HT" -> "● ${m.statusLabelAr}"
                    "FT" -> "انتهت"
                    else -> "${m.dateShortLabel(arDigits)} • ${m.kickoffLabel(arDigits)}"
                }
                typeface = tajBold
                textSize = 11f
                setPadding(d(10), d(4), d(10), d(4))
                if (m.isLive) {
                    setBackgroundResource(R.drawable.bg_live_badge)
                    setTextColor(0xFFFF6B81.toInt())
                } else {
                    setBackgroundResource(R.drawable.bg_glass_pill)
                    setTextColor(if (m.status == "FT") Color.argb(190, 200, 214, 235) else accent)
                }
            }
            top.addView(badge)
            card.addView(top)

            // Teams + Score Row
            val mid = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            mid.addView(TextView(ctx).apply {
                text = m.homeTeam
                typeface = tajBold
                textSize = 15f
                gravity = Gravity.END
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            mid.addView(TextView(ctx).apply {
                text = if (m.status == "SCHEDULED") "VS" else ArabicUtils.digits("${m.homeScore}  -  ${m.awayScore}", arDigits)
                typeface = tajBold
                textSize = if (m.status == "SCHEDULED") 14f else 21f
                gravity = Gravity.CENTER
                setTextColor(if (m.isLive) 0xFF34D399.toInt() else Color.WHITE)
                setPadding(d(12), d(4), d(12), d(4))
                background = GradientDrawable().apply {
                    cornerRadius = 12 * dp
                    setColor(Color.argb(38, 255, 255, 255))
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = d(8); marginEnd = d(8)
            })

            mid.addView(TextView(ctx).apply {
                text = m.awayTeam
                typeface = tajBold
                textSize = 15f
                gravity = Gravity.START
                setTextColor(Color.WHITE)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(mid)

            // Pin to home widget action
            val isPinned = pinnedId == m.id
            val pinBtn = TextView(ctx).apply {
                text = if (isPinned) "★ مثبّتة على ويدجت الشاشة" else "☆ تثبيت على ويدجت الشاشة"
                typeface = tajBold
                textSize = 11.5f
                gravity = Gravity.CENTER
                setTextColor(if (isPinned) 0xFF071117.toInt() else Color.argb(225, 224, 236, 250))
                background = GradientDrawable().apply {
                    cornerRadius = 100 * dp
                    if (isPinned) setColor(accent)
                    else setColor(Color.argb(24, 255, 255, 255))
                }
                setPadding(d(12), d(6), d(12), d(6))
                setOnClickListener {
                    AppPrefs.setPinnedMatchId(ctx, if (isPinned) null else m.id)
                    WidgetUpdater.refreshAll(ctx)
                    onPinnedChanged()
                    renderMatchesList()
                    Toast.makeText(
                        ctx,
                        if (isPinned) "تم إلغاء التثبيت" else "تم تثبيت المباراة على ويدجت الشاشة ⭐",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            card.addView(pinBtn, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = d(11) })

            box.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = d(11) })
        }
    }

    fun buildWallpapersTab(): View {
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(d(16), d(16), d(16), d(115))
        }
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        col.addView(TextView(ctx).apply {
            text = "خلفيات بَرِيق 4K 🎨"
            typeface = tajBold
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, d(26), 0, d(4))
        })
        col.addView(TextView(ctx).apply {
            text = "مصمّمة خصيصًا لتلمع مع الويدجت الزجاجية — اضغط أي خلفية للمعاينة والتعيين."
            typeface = tajMed
            textSize = 12.5f
            setTextColor(Color.argb(195, 210, 224, 245))
            setPadding(0, 0, 0, d(10))
        })

        val cats = listOf("الكل", "زجاج سائل", "إسلامي فاخر", "ليلي عميق", "طبيعة وفضاء")
        val chipScroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, d(4), 0, d(14))
        }
        val chipRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gridBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val chips = mutableListOf<Pair<String, TextView>>()

        fun populateGrid() {
            gridBox.removeAllViews()
            val list = if (selectedWpCat == "الكل") CitiesAndContent.WALLPAPERS
            else CitiesAndContent.WALLPAPERS.filter { it.category == selectedWpCat }

            val activeId = AppPrefs.getWallpaperId(ctx)
            list.chunked(2).forEach { pair ->
                val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                pair.forEachIndexed { idx, wp ->
                    val card = FrameLayout(ctx).apply {
                        background = GradientDrawable().apply {
                            cornerRadius = 20 * dp
                            setStroke(
                                if (wp.id == activeId) d(2) else d(1),
                                if (wp.id == activeId) AppPrefs.getAccentColor(ctx) else Color.argb(65, 255, 255, 255)
                            )
                        }
                        clipToOutline = true
                        setOnClickListener {
                            val intent = Intent(ctx, WallpaperPreviewActivity::class.java)
                            intent.putExtra("wallpaper_id", wp.id)
                            ctx.startActivity(intent)
                        }
                    }
                    card.addView(ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setImageBitmap(WallpaperRenderer.renderThumbnail(wp, 300, 480))
                    }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(245)))

                    val labelBar = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        background = GradientDrawable().apply {
                            colors = intArrayOf(Color.TRANSPARENT, Color.argb(215, 5, 8, 16))
                            orientation = GradientDrawable.Orientation.TOP_BOTTOM
                        }
                        setPadding(d(12), d(24), d(12), d(12))
                    }
                    labelBar.addView(TextView(ctx).apply {
                        text = wp.titleAr + if (wp.id == activeId) " ✓" else ""
                        typeface = tajBold
                        textSize = 13f
                        setTextColor(Color.WHITE)
                    })
                    labelBar.addView(TextView(ctx).apply {
                        text = wp.category
                        typeface = tajMed
                        textSize = 10.5f
                        setTextColor(wp.accent)
                    })
                    card.addView(labelBar, FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
                    ))

                    row.addView(card, LinearLayout.LayoutParams(0, d(245), 1f).apply {
                        if (idx == 0) marginEnd = d(6) else marginStart = d(6)
                    })
                }
                if (pair.size == 1) {
                    row.addView(View(ctx), LinearLayout.LayoutParams(0, d(245), 1f).apply { marginStart = d(6) })
                }
                gridBox.addView(row, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = d(12) })
            }
        }

        cats.forEach { cat ->
            val tv = TextView(ctx).apply {
                text = cat
                typeface = tajBold
                textSize = 12.5f
                setPadding(d(14), d(8), d(14), d(8))
                setOnClickListener {
                    selectedWpCat = cat
                    updateWpChips(chips)
                    populateGrid()
                }
            }
            chips.add(cat to tv)
            chipRow.addView(tv, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = d(8) })
        }
        updateWpChips(chips)
        chipScroll.addView(chipRow)
        col.addView(chipScroll)
        col.addView(gridBox)
        populateGrid()

        scroll.addView(col)
        return scroll
    }

    private fun updateLeagueChips(chips: List<Pair<String, TextView>>) {
        val accent = AppPrefs.getAccentColor(ctx)
        chips.forEach { (code, tv) ->
            val sel = code == selectedLeague
            tv.background = GradientDrawable().apply {
                cornerRadius = 100 * dp
                if (sel) setColor(accent)
                else {
                    setColor(Color.argb(30, 255, 255, 255))
                    setStroke(d(1), Color.argb(56, 255, 255, 255))
                }
            }
            tv.setTextColor(if (sel) 0xFF071117.toInt() else Color.WHITE)
        }
    }

    private fun updateWpChips(chips: List<Pair<String, TextView>>) {
        val accent = AppPrefs.getAccentColor(ctx)
        chips.forEach { (cat, tv) ->
            val sel = cat == selectedWpCat
            tv.background = GradientDrawable().apply {
                cornerRadius = 100 * dp
                if (sel) setColor(accent)
                else {
                    setColor(Color.argb(30, 255, 255, 255))
                    setStroke(d(1), Color.argb(56, 255, 255, 255))
                }
            }
            tv.setTextColor(if (sel) 0xFF071117.toInt() else Color.WHITE)
        }
    }
}
