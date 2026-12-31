package com.bareeq.glasswidgets.ui

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs

class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var navigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val dp = resources.displayMetrics.density
        val amiriBold = ResourcesCompat.getFont(this, R.font.amiri_bold) ?: Typeface.SERIF
        val tajBold = ResourcesCompat.getFont(this, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val tajMed = ResourcesCompat.getFont(this, R.font.tajawal_medium) ?: Typeface.DEFAULT

        val root = FrameLayout(this)
        root.addView(AuroraSplashView(this), FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((28 * dp).toInt(), (96 * dp).toInt(), (28 * dp).toInt(), (48 * dp).toInt())
        }

        // Glowing glass emblem container
        val emblemBox = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 32 * dp
                colors = intArrayOf(Color.argb(68, 255, 255, 255), Color.argb(26, 52, 211, 153))
                orientation = GradientDrawable.Orientation.TL_BR
                setStroke((1.5f * dp).toInt(), Color.argb(120, 245, 200, 107))
            }
            elevation = 16 * dp
        }
        val icon = ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding((10 * dp).toInt(), (10 * dp).toInt(), (10 * dp).toInt(), (10 * dp).toInt())
        }
        emblemBox.addView(icon, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        col.addView(emblemBox, LinearLayout.LayoutParams((114 * dp).toInt(), (114 * dp).toInt()))

        // Calligraphic Brand Title
        val title = TextView(this).apply {
            text = "بَرِيق"
            typeface = amiriBold
            textSize = 54f
            setTextColor(Color.WHITE)
            setShadowLayer(22f, 0f, 6f, Color.argb(130, 245, 200, 107))
            gravity = Gravity.CENTER
            setPadding(0, (20 * dp).toInt(), 0, 0)
        }
        col.addView(title)

        val subtitle = TextView(this).apply {
            text = "ودجت عربية زجاجية فاخرة • ماتشات • خلفيات • ساعات"
            typeface = tajMed
            textSize = 14.5f
            setTextColor(Color.argb(215, 224, 236, 250))
            gravity = Gravity.CENTER
            setPadding(0, (8 * dp).toInt(), 0, (28 * dp).toInt())
        }
        col.addView(subtitle)

        // Feature pills row
        val pillsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding((18 * dp).toInt(), (18 * dp).toInt(), (18 * dp).toInt(), (18 * dp).toInt())
        }
        val features = listOf(
            "✦  ٦ ويدجت أصلية للشاشة الرئيسية (ساعة، صلاة، ماتشات، طقس، أذكار، سبحة)",
            "⚽  ماتشات اليوم المباشرة (أبطال أوروبا، الإنجليزي، الإسباني، السعودي، إفريقيا)",
            "🎨  ١٢ خلفية فاخرة 4K مع تخصيص عميق للزجاج والشفافية والخطوط العربية"
        )
        features.forEachIndexed { idx, txt ->
            val tv = TextView(this).apply {
                text = txt
                typeface = tajMed
                textSize = 13.5f
                setTextColor(Color.argb(238, 240, 246, 255))
                setLineSpacing(6f, 1.15f)
                setPadding(0, if (idx > 0) (10 * dp).toInt() else 0, 0, 0)
            }
            pillsCard.addView(tv)
        }
        col.addView(pillsCard, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        // Spacer
        col.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        val isReplay = intent.getBooleanExtra("replay", false)
        val firstRun = !AppPrefs.isOnboarded(this) || isReplay

        val startBtn = TextView(this).apply {
            text = "ابدأ تجربة بَرِيق الآن"
            typeface = tajBold
            textSize = 16.5f
            setTextColor(0xFF071117.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_btn_gold)
            elevation = 8 * dp
            setPadding((24 * dp).toInt(), (15 * dp).toInt(), (24 * dp).toInt(), (15 * dp).toInt())
            setOnClickListener { enterApp() }
            visibility = if (firstRun) View.VISIBLE else View.GONE
        }
        col.addView(startBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val loadingHint = TextView(this).apply {
            text = "جارٍ تجهيز الزجاج السائل…"
            typeface = tajMed
            textSize = 13f
            setTextColor(Color.argb(190, 245, 200, 107))
            gravity = Gravity.CENTER
            setPadding(0, (12 * dp).toInt(), 0, 0)
            visibility = if (firstRun) View.GONE else View.VISIBLE
        }
        col.addView(loadingHint)

        root.addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)

        // Cinematic entrance spring animation
        emblemBox.scaleX = 0.5f; emblemBox.scaleY = 0.5f; emblemBox.alpha = 0f
        title.translationY = 40f; title.alpha = 0f
        subtitle.translationY = 30f; subtitle.alpha = 0f
        pillsCard.translationY = 50f; pillsCard.alpha = 0f

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(emblemBox, "scaleX", 0.5f, 1f).apply { duration = 700; interpolator = OvershootInterpolator(1.6f) },
                ObjectAnimator.ofFloat(emblemBox, "scaleY", 0.5f, 1f).apply { duration = 700; interpolator = OvershootInterpolator(1.6f) },
                ObjectAnimator.ofFloat(emblemBox, "alpha", 0f, 1f).apply { duration = 500 },
                ObjectAnimator.ofFloat(title, "translationY", 40f, 0f).apply { startDelay = 160; duration = 600 },
                ObjectAnimator.ofFloat(title, "alpha", 0f, 1f).apply { startDelay = 160; duration = 600 },
                ObjectAnimator.ofFloat(subtitle, "translationY", 30f, 0f).apply { startDelay = 280; duration = 550 },
                ObjectAnimator.ofFloat(subtitle, "alpha", 0f, 1f).apply { startDelay = 280; duration = 550 },
                ObjectAnimator.ofFloat(pillsCard, "translationY", 50f, 0f).apply { startDelay = 400; duration = 650 },
                ObjectAnimator.ofFloat(pillsCard, "alpha", 0f, 1f).apply { startDelay = 400; duration = 650 }
            )
            start()
        }

        if (!firstRun) {
            handler.postDelayed({ enterApp() }, 1650L)
        }
    }

    private fun enterApp() {
        if (navigated) return
        navigated = true
        AppPrefs.setOnboarded(this, true)
        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
