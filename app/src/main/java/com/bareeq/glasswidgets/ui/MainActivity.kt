package com.bareeq.glasswidgets.ui

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.data.CitiesAndContent
import com.bareeq.glasswidgets.data.LiveApis
import com.bareeq.glasswidgets.data.MatchItem
import com.bareeq.glasswidgets.data.WeatherData
import com.bareeq.glasswidgets.render.WallpaperRenderer
import com.bareeq.glasswidgets.widgets.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val tickerHandler = Handler(Looper.getMainLooper())
    private val dp by lazy { resources.displayMetrics.density }
    private fun d(v: Number) = (v.toFloat() * dp).toInt()

    private var currentTab = 0
    private var liveMatches: List<MatchItem> = emptyList()
    private var liveWeather: WeatherData = WeatherData(21, 24, 14, 48, 12, 1, fromCache = true)

    private lateinit var contentHolder: FrameLayout
    private lateinit var bgWall: ImageView
    private val navItems = mutableListOf<LinearLayout>()

    private lateinit var tajBold: Typeface
    private lateinit var tajMed: Typeface
    private lateinit var amiri: Typeface

    private lateinit var homeWidgetsTabs: HomeWidgetsTabs
    private lateinit var matchesWallpapersTabs: MatchesWallpapersTabs
    private lateinit var islamicSettingsTab: IslamicSettingsTab

    private val tickerRunnable = object : Runnable {
        override fun run() {
            if (currentTab == 0) homeWidgetsTabs.tickLive()
            if (currentTab == 4) islamicSettingsTab.tickLive()
            tickerHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        tajBold = ResourcesCompat.getFont(this, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        tajMed = ResourcesCompat.getFont(this, R.font.tajawal_medium) ?: Typeface.DEFAULT
        amiri = ResourcesCompat.getFont(this, R.font.amiri_bold) ?: Typeface.SERIF

        liveMatches = LiveApis.loadCachedMatches(this)
        liveWeather = LiveApis.cachedWeather(this)

        homeWidgetsTabs = HomeWidgetsTabs(
            ctx = this,
            tajBold = tajBold,
            tajMed = tajMed,
            amiri = amiri,
            onSwitchTab = { selectTab(it) },
            onPickCity = { showCityPicker() },
            onStyleChanged = { updateNavColors() },
            getMatches = { liveMatches },
            getWeather = { liveWeather }
        )

        matchesWallpapersTabs = MatchesWallpapersTabs(
            ctx = this,
            tajBold = tajBold,
            tajMed = tajMed,
            onRefreshMatches = { syncLiveData(userInitiated = true) },
            onPinnedChanged = { homeWidgetsTabs.refreshHomePreviews() },
            getMatches = { liveMatches }
        )

        islamicSettingsTab = IslamicSettingsTab(
            ctx = this,
            tajBold = tajBold,
            tajMed = tajMed,
            amiri = amiri,
            onPickCity = { showCityPicker() },
            onSettingsChanged = {
                homeWidgetsTabs.refreshHomePreviews()
                selectTab(4)
            }
        )

        val root = FrameLayout(this)

        // Subtle dark-tinted live wallpaper backdrop behind entire app
        bgWall = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.42f
        }
        root.addView(bgWall, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        // Dark glass veil for readability
        root.addView(View(this).apply {
            setBackgroundColor(Color.argb(145, 5, 8, 16))
        }, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))

        contentHolder = FrameLayout(this)
        root.addView(contentHolder, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))

        // Floating Liquid Glass Bottom Navigation Pill
        val navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_glass_nav)
            elevation = 14 * dp
            setPadding(d(8), d(7), d(8), d(7))
        }
        val tabs = listOf(
            "🏠" to "الرئيسية",
            "🧩" to "الويدجت",
            "⚽" to "الماتشات",
            "🎨" to "الخلفيات",
            "📿" to "الأذكار"
        )
        tabs.forEachIndexed { idx, (icon, label) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(d(4), d(6), d(4), d(6))
                setOnClickListener { selectTab(idx) }
                addView(TextView(this@MainActivity).apply {
                    text = icon
                    textSize = 18f
                    gravity = Gravity.CENTER
                })
                addView(TextView(this@MainActivity).apply {
                    text = label
                    typeface = tajBold
                    textSize = 11f
                    gravity = Gravity.CENTER
                })
            }
            navItems.add(item)
            navBar.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        root.addView(navBar, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ).apply {
            marginStart = d(14)
            marginEnd = d(14)
            bottomMargin = d(16)
        })

        setContentView(root)
        refreshBackdrop()

        val initialTab = intent.getIntExtra("open_tab", 0).coerceIn(0, 4)
        selectTab(initialTab)
        syncLiveData(userInitiated = false)
    }

    override fun onResume() {
        super.onResume()
        refreshBackdrop()
        if (currentTab == 0) homeWidgetsTabs.refreshHomePreviews()
        if (currentTab == 3) selectTab(3) // refresh active wallpaper checkmark
        tickerHandler.removeCallbacks(tickerRunnable)
        tickerHandler.post(tickerRunnable)
    }

    override fun onPause() {
        tickerHandler.removeCallbacks(tickerRunnable)
        super.onPause()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refreshBackdrop() {
        val wp = CitiesAndContent.wallpaperById(AppPrefs.getWallpaperId(this))
        bgWall.setImageBitmap(WallpaperRenderer.renderThumbnail(wp, 360, 640))
    }

    private fun selectTab(index: Int) {
        currentTab = index
        contentHolder.removeAllViews()
        val view = when (index) {
            0 -> homeWidgetsTabs.buildHomeTab()
            1 -> homeWidgetsTabs.buildWidgetsTab()
            2 -> matchesWallpapersTabs.buildMatchesTab()
            3 -> matchesWallpapersTabs.buildWallpapersTab()
            else -> islamicSettingsTab.buildTab()
        }
        view.alpha = 0f
        contentHolder.addView(view, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        view.animate().alpha(1f).setDuration(190L).start()
        updateNavColors()
    }

    private fun updateNavColors() {
        val accent = AppPrefs.getAccentColor(this)
        navItems.forEachIndexed { idx, box ->
            val sel = idx == currentTab
            box.background = if (sel) GradientDrawable().apply {
                cornerRadius = 20 * dp
                setColor(Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent)))
            } else null
            val labelTv = box.getChildAt(1) as TextView
            labelTv.setTextColor(if (sel) accent else Color.argb(185, 220, 232, 248))
        }
    }

    private fun showCityPicker() {
        val names = CitiesAndContent.CITIES.map { "${it.nameAr} — ${it.countryAr}" }.toTypedArray()
        val currentIdx = CitiesAndContent.CITIES.indexOfFirst { it.id == AppPrefs.getCityId(this) }.coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("اختر مدينتك (للصلاة والطقس)")
            .setSingleChoiceItems(names, currentIdx) { dlg, which ->
                AppPrefs.setCityId(this, CitiesAndContent.CITIES[which].id)
                dlg.dismiss()
                Toast.makeText(this, "تم تغيير المدينة إلى ${CitiesAndContent.CITIES[which].nameAr} 📍", Toast.LENGTH_SHORT).show()
                syncLiveData(userInitiated = false)
                if (currentTab == 0) homeWidgetsTabs.refreshHomePreviews()
                else selectTab(currentTab)
            }
            .show()
    }

    private fun syncLiveData(userInitiated: Boolean) {
        scope.launch {
            val w = withContext(Dispatchers.IO) { LiveApis.fetchWeather(this@MainActivity, force = userInitiated) }
            val m = withContext(Dispatchers.IO) { LiveApis.fetchMatches(this@MainActivity) }
            liveWeather = w
            liveMatches = m
            WidgetUpdater.refreshAll(this@MainActivity)
            if (currentTab == 0) homeWidgetsTabs.refreshHomePreviews()
            if (currentTab == 2) {
                matchesWallpapersTabs.renderMatchesList(
                    statusOverride = "تم التحديث الآن • ${m.size} مباراة من أشهر الدوريات"
                )
            }
            if (userInitiated) {
                Toast.makeText(this@MainActivity, "تم تحديث المباريات والطقس مباشرة ✅", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
