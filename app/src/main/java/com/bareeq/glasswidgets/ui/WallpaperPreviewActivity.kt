package com.bareeq.glasswidgets.ui

import android.app.WallpaperManager
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.core.ArabicUtils
import com.bareeq.glasswidgets.data.CitiesAndContent
import com.bareeq.glasswidgets.render.WallpaperRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class WallpaperPreviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val dp = resources.displayMetrics.density
        val wpId = intent.getStringExtra("wallpaper_id") ?: AppPrefs.getWallpaperId(this)
        val item = CitiesAndContent.wallpaperById(wpId)

        val tajBold = ResourcesCompat.getFont(this, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val tajMed = ResourcesCompat.getFont(this, R.font.tajawal_medium) ?: Typeface.DEFAULT
        val amiri = ResourcesCompat.getFont(this, R.font.amiri_bold) ?: Typeface.SERIF

        val root = FrameLayout(this)

        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(WallpaperRenderer.render(item, 720, 1600))
        }
        root.addView(img, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))

        // Lock-screen preview overlay
        val cal = Calendar.getInstance()
        val (tStr, _) = ArabicUtils.formatTime(
            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE),
            AppPrefs.isHour24(this), AppPrefs.isArabicDigits(this)
        )
        val lockBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, (86 * dp).toInt(), 0, 0)
        }
        lockBox.addView(TextView(this).apply {
            text = ArabicUtils.dayName(cal) + " • " + ArabicUtils.hijriDate(cal, AppPrefs.isArabicDigits(this@WallpaperPreviewActivity))
            typeface = tajMed
            textSize = 15f
            setTextColor(Color.argb(230, 255, 255, 255))
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
        })
        lockBox.addView(TextView(this).apply {
            text = tStr
            typeface = amiri
            textSize = 72f
            setTextColor(Color.WHITE)
            setShadowLayer(18f, 0f, 4f, Color.argb(140, 0, 0, 0))
        })
        root.addView(lockBox, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP
        ))

        // Back pill top-right
        val backBtn = TextView(this).apply {
            text = "رجوع ↩"
            typeface = tajBold
            textSize = 13.5f
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding((16 * dp).toInt(), (8 * dp).toInt(), (16 * dp).toInt(), (8 * dp).toInt())
            setOnClickListener { finish() }
        }
        root.addView(backBtn, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END
        ).apply { topMargin = (44 * dp).toInt(); marginEnd = (16 * dp).toInt() })

        // Bottom glass action sheet
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_glass_nav)
            setPadding((18 * dp).toInt(), (16 * dp).toInt(), (18 * dp).toInt(), (24 * dp).toInt())
        }
        sheet.addView(TextView(this).apply {
            text = item.titleAr
            typeface = tajBold
            textSize = 19f
            setTextColor(Color.WHITE)
        })
        sheet.addView(TextView(this).apply {
            text = "تصنيف: ${item.category} • دقة عالية مخصّصة للويدجت الزجاجية"
            typeface = tajMed
            textSize = 12.5f
            setTextColor(Color.argb(200, 210, 224, 245))
            setPadding(0, (3 * dp).toInt(), 0, (14 * dp).toInt())
        })

        fun makeBtn(label: String, bgRes: Int, textColor: Int, onClick: () -> Unit): TextView =
            TextView(this).apply {
                text = label
                typeface = tajBold
                textSize = 13.5f
                setTextColor(textColor)
                gravity = Gravity.CENTER
                setBackgroundResource(bgRes)
                setPadding((12 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt())
                setOnClickListener { onClick() }
            }

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(makeBtn("الشاشة الرئيسية", R.drawable.bg_btn_primary, 0xFF061318.toInt()) {
            applyWallpaper(item, WallpaperManager.FLAG_SYSTEM, "تم تعيين الخلفية للشاشة الرئيسية ✨")
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = (6 * dp).toInt() })
        row1.addView(makeBtn("شاشة القفل", R.drawable.bg_glass_pill, Color.WHITE) {
            applyWallpaper(item, WallpaperManager.FLAG_LOCK, "تم تعيين الخلفية لشاشة القفل 🔒")
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = (6 * dp).toInt() })
        sheet.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (10 * dp).toInt(), 0, 0)
        }
        row2.addView(makeBtn("تعيين للشاشتين", R.drawable.bg_btn_gold, 0xFF071117.toInt()) {
            applyWallpaper(item, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK, "تم تعيين الخلفية للشاشتين بنجاح 🌟")
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = (6 * dp).toInt() })
        row2.addView(makeBtn("حفظ في المعرض", R.drawable.bg_glass_pill, Color.WHITE) {
            saveToGallery(item)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = (6 * dp).toInt() })
        sheet.addView(row2)

        sheet.addView(makeBtn("استخدام كخلفية معاينة الويدجت داخل بريق", R.drawable.bg_glass_card, Color.WHITE) {
            AppPrefs.setWallpaperId(this, item.id)
            Toast.makeText(this, "تم اختيار الخلفية داخل استوديو بريق 🎨", Toast.LENGTH_SHORT).show()
            finish()
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = (10 * dp).toInt() })

        root.addView(sheet, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ).apply {
            marginStart = (12 * dp).toInt()
            marginEnd = (12 * dp).toInt()
            bottomMargin = (16 * dp).toInt()
        })

        setContentView(root)
    }

    private fun applyWallpaper(item: com.bareeq.glasswidgets.data.WallpaperItem, flag: Int, msg: String) {
        Toast.makeText(this, "جارٍ تجهيز الخلفية بدقة عالية…", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val bmp = WallpaperRenderer.render(item, 1080, 2400)
                val wm = WallpaperManager.getInstance(this@WallpaperPreviewActivity)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wm.setBitmap(bmp, null, true, flag)
                } else {
                    wm.setBitmap(bmp)
                }
                AppPrefs.setWallpaperId(this@WallpaperPreviewActivity, item.id)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@WallpaperPreviewActivity, msg, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@WallpaperPreviewActivity, "تعذر تعيين الخلفية: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun saveToGallery(item: com.bareeq.glasswidgets.data.WallpaperItem) {
        Toast.makeText(this, "جارٍ الحفظ في المعرض…", Toast.LENGTH_SHORT).show()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val bmp = WallpaperRenderer.render(item, 1080, 2400)
                val name = "Bareeq_${item.id}_${System.currentTimeMillis()}.png"
                val cv = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Bareeq")
                    }
                }
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
                    ?: throw IllegalStateException("Cannot create media entry")
                contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@WallpaperPreviewActivity, "تم حفظ الخلفية في المعرض (Bareeq) ✅", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@WallpaperPreviewActivity, "تعذر الحفظ: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
