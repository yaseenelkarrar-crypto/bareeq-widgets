package com.bareeq.glasswidgets.render

import android.graphics.*
import com.bareeq.glasswidgets.data.WallpaperItem
import kotlin.math.*
import kotlin.random.Random

object WallpaperRenderer {
    private val thumbCache = mutableMapOf<String, Bitmap>()

    fun renderThumbnail(item: WallpaperItem, width: Int = 360, height: Int = 640): Bitmap {
        val key = "${item.id}_${width}x$height"
        thumbCache[key]?.let { if (!it.isRecycled) return it }
        val bmp = render(item, width, height)
        thumbCache[key] = bmp
        return bmp
    }

    fun render(item: WallpaperItem, width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = width.toFloat()
        val h = height.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Base rich vertical/diagonal gradient
        p.shader = LinearGradient(
            0f, 0f, w * 0.45f, h,
            intArrayOf(item.c1, item.c2, item.c3, item.c1),
            floatArrayOf(0f, 0.38f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, p)
        p.shader = null

        val seed = item.id.hashCode().toLong()
        val rnd = Random(seed)

        when (item.pattern) {
            "aurora" -> drawAurora(canvas, w, h, item, rnd)
            "crescent" -> drawCrescentScene(canvas, w, h, item, rnd)
            "geometric" -> drawIslamicGeometry(canvas, w, h, item)
            "waves" -> drawLiquidWaves(canvas, w, h, item)
            "prism" -> drawObsidianPrism(canvas, w, h, item)
            "marble" -> drawMarbleGold(canvas, w, h, item, rnd)
            "nebula" -> drawNebula(canvas, w, h, item, rnd)
            else -> drawAurora(canvas, w, h, item, rnd)
        }

        // 2. Subtle atmospheric vignette for gorgeous widget legibility
        p.shader = RadialGradient(
            w * 0.5f, h * 0.42f, max(w, h) * 0.78f,
            intArrayOf(Color.TRANSPARENT, Color.argb(120, 3, 6, 12)),
            floatArrayOf(0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, p)
        p.shader = null

        return bmp
    }

    private fun drawAurora(canvas: Canvas, w: Float, h: Float, item: WallpaperItem, rnd: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val orbs = listOf(
            Triple(w * 0.18f, h * 0.24f, w * 0.65f),
            Triple(w * 0.88f, h * 0.50f, w * 0.72f),
            Triple(w * 0.30f, h * 0.82f, w * 0.68f)
        )
        val cols = listOf(item.accent, shiftHue(item.accent, 38f), shiftHue(item.accent, -34f))
        orbs.forEachIndexed { idx, (cx, cy, r) ->
            val col = cols[idx]
            p.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(withAlpha(col, 138), withAlpha(col, 42), Color.TRANSPARENT),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r, p)
        }
        p.shader = null

        // Flowing translucent glass ribbons
        for (i in 0 until 4) {
            val path = Path()
            val yBase = h * (0.28f + i * 0.18f)
            path.moveTo(-w * 0.1f, yBase)
            path.cubicTo(
                w * 0.3f, yBase - h * 0.10f * (if (i % 2 == 0) 1f else -1f),
                w * 0.7f, yBase + h * 0.12f * (if (i % 2 == 0) 1f else -1f),
                w * 1.1f, yBase - h * 0.04f
            )
            p.style = Paint.Style.STROKE
            p.strokeWidth = w * (0.045f - i * 0.006f)
            p.shader = LinearGradient(
                0f, yBase, w, yBase,
                intArrayOf(Color.TRANSPARENT, withAlpha(Color.WHITE, 28 + i * 6), withAlpha(item.accent, 52), Color.TRANSPARENT),
                floatArrayOf(0f, 0.35f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, p)
        }
        p.style = Paint.Style.FILL
        p.shader = null

        // Soft sparkle dust
        for (i in 0 until 42) {
            val sx = rnd.nextFloat() * w
            val sy = rnd.nextFloat() * h
            val sr = w * (0.002f + rnd.nextFloat() * 0.0045f)
            p.color = withAlpha(Color.WHITE, 30 + rnd.nextInt(110))
            canvas.drawCircle(sx, sy, sr, p)
        }
    }

    private fun drawCrescentScene(canvas: Canvas, w: Float, h: Float, item: WallpaperItem, rnd: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Warm horizon glow
        p.shader = RadialGradient(
            w * 0.5f, h * 0.36f, w * 0.85f,
            intArrayOf(withAlpha(item.accent, 118), withAlpha(item.accent, 28), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, h * 0.36f, w * 0.85f, p)
        p.shader = null

        // Stars in upper sky
        for (i in 0 until 80) {
            val sx = rnd.nextFloat() * w
            val sy = rnd.nextFloat() * h * 0.65f
            val sr = w * (0.0018f + rnd.nextFloat() * 0.0038f)
            p.color = withAlpha(Color.WHITE, 45 + rnd.nextInt(155))
            canvas.drawCircle(sx, sy, sr, p)
        }

        // Elegant glowing crescent using saveLayer + CLEAR
        val cx = w * 0.5f
        val cy = h * 0.34f
        val rOuter = w * 0.19f
        val layer = canvas.saveLayer(0f, 0f, w, h, null)
        p.color = withAlpha(item.accent, 240)
        p.shader = LinearGradient(
            cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter,
            intArrayOf(Color.WHITE, item.accent, withAlpha(item.accent, 200)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, rOuter, p)
        p.shader = null
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        canvas.drawCircle(cx + rOuter * 0.34f, cy - rOuter * 0.14f, rOuter * 0.86f, p)
        p.xfermode = null
        canvas.restoreToCount(layer)

        // Subtle halo around crescent
        p.style = Paint.Style.STROKE
        p.strokeWidth = w * 0.004f
        p.color = withAlpha(item.accent, 55)
        canvas.drawCircle(cx, cy, rOuter * 1.48f, p)
        p.color = withAlpha(Color.WHITE, 25)
        canvas.drawCircle(cx, cy, rOuter * 1.92f, p)
        p.style = Paint.Style.FILL

        // Minimalist layered dunes / domes silhouette at bottom
        val dune1 = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.3f, h * 0.71f, w * 0.68f, h * 0.83f, w, h * 0.74f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        p.color = Color.argb(120, 4, 8, 16)
        canvas.drawPath(dune1, p)

        val dune2 = Path().apply {
            moveTo(0f, h * 0.86f)
            cubicTo(w * 0.36f, h * 0.79f, w * 0.72f, h * 0.90f, w, h * 0.83f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        p.color = Color.argb(200, 3, 5, 11)
        canvas.drawPath(dune2, p)

        // Golden rim curve
        p.style = Paint.Style.STROKE
        p.strokeWidth = w * 0.003f
        p.color = withAlpha(item.accent, 90)
        val rim = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.3f, h * 0.71f, w * 0.68f, h * 0.83f, w, h * 0.74f)
        }
        canvas.drawPath(rim, p)
        p.style = Paint.Style.FILL
    }

    private fun drawIslamicGeometry(canvas: Canvas, w: Float, h: Float, item: WallpaperItem) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Soft central glow
        p.shader = RadialGradient(
            w * 0.5f, h * 0.45f, w * 0.78f,
            intArrayOf(withAlpha(item.accent, 75), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, h * 0.45f, w * 0.78f, p)
        p.shader = null

        val cell = w / 3.8f
        p.style = Paint.Style.STROKE
        p.strokeWidth = max(1.4f, w * 0.0032f)

        var row = -1
        while (row * cell < h + cell) {
            var col = -1
            while (col * cell < w + cell) {
                val cx = col * cell + if (row % 2 == 0) 0f else cell * 0.5f
                val cy = row * cell * 0.86f
                val rad = cell * 0.42f
                val distFade = (1f - (hypot(cx - w * 0.5f, cy - h * 0.45f) / (h * 0.75f))).coerceIn(0.18f, 1f)
                p.color = withAlpha(item.accent, (95 * distFade).toInt())
                draw8PointStar(canvas, cx, cy, rad, p)
                p.color = withAlpha(Color.WHITE, (36 * distFade).toInt())
                canvas.drawCircle(cx, cy, rad * 0.44f, p)
                col++
            }
            row++
        }

        // Large centerpiece medallion
        p.strokeWidth = max(2.2f, w * 0.005f)
        p.color = withAlpha(item.accent, 145)
        draw8PointStar(canvas, w * 0.5f, h * 0.45f, w * 0.34f, p)
        p.color = withAlpha(Color.WHITE, 65)
        draw8PointStar(canvas, w * 0.5f, h * 0.45f, w * 0.22f, p)
        p.style = Paint.Style.FILL
    }

    private fun draw8PointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val path = Path()
        for (offset in listOf(0f, 45f)) {
            path.reset()
            for (i in 0 until 4) {
                val a = Math.toRadians((offset + i * 90f).toDouble())
                val x = cx + r * cos(a).toFloat()
                val y = cy + r * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            canvas.drawPath(path, p)
        }
    }

    private fun drawLiquidWaves(canvas: Canvas, w: Float, h: Float, item: WallpaperItem) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 6) {
            val t = i / 5f
            val yTop = h * (0.14f + t * 0.68f)
            val amp = h * (0.045f + 0.015f * sin(i * 1.7f))
            val path = Path().apply {
                moveTo(0f, h)
                lineTo(0f, yTop)
                cubicTo(w * 0.28f, yTop - amp, w * 0.65f, yTop + amp * 1.35f, w, yTop - amp * 0.4f)
                lineTo(w, h)
                close()
            }
            val waveCol = if (i % 2 == 0) item.accent else shiftHue(item.accent, 28f)
            p.shader = LinearGradient(
                0f, yTop - amp, w, h,
                intArrayOf(withAlpha(waveCol, 85 - i * 8), withAlpha(item.c2, 160), withAlpha(item.c1, 220)),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, p)
            p.shader = null

            // Liquid specular glass highlight along wave crest
            val crest = Path().apply {
                moveTo(0f, yTop)
                cubicTo(w * 0.28f, yTop - amp, w * 0.65f, yTop + amp * 1.35f, w, yTop - amp * 0.4f)
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = max(1.8f, w * 0.0045f)
            p.color = withAlpha(Color.WHITE, 65 - i * 7)
            canvas.drawPath(crest, p)
            p.style = Paint.Style.FILL
        }
    }

    private fun drawObsidianPrism(canvas: Canvas, w: Float, h: Float, item: WallpaperItem) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val shards = listOf(
            floatArrayOf(0.05f, 0.12f, 0.65f, 0.02f, 0.38f, 0.56f),
            floatArrayOf(0.95f, 0.20f, 0.42f, 0.48f, 1.02f, 0.78f),
            floatArrayOf(-0.08f, 0.52f, 0.52f, 0.44f, 0.22f, 0.94f),
            floatArrayOf(0.50f, 0.34f, 0.92f, 0.72f, 0.30f, 0.98f)
        )
        shards.forEachIndexed { idx, s ->
            val path = Path().apply {
                moveTo(s[0] * w, s[1] * h)
                lineTo(s[2] * w, s[3] * h)
                lineTo(s[4] * w, s[5] * h)
                close()
            }
            val col = shiftHue(item.accent, idx * 32f - 28f)
            p.shader = LinearGradient(
                s[0] * w, s[1] * h, s[4] * w, s[5] * h,
                intArrayOf(withAlpha(col, 85), withAlpha(Color.WHITE, 14), withAlpha(col, 40)),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, p)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = max(1.6f, w * 0.0038f)
            p.color = withAlpha(col, 130)
            canvas.drawPath(path, p)
            p.style = Paint.Style.FILL
        }
    }

    private fun drawMarbleGold(canvas: Canvas, w: Float, h: Float, item: WallpaperItem, rnd: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Soft jade/emerald clouds
        for (i in 0 until 5) {
            val cx = rnd.nextFloat() * w
            val cy = rnd.nextFloat() * h
            val r = w * (0.45f + rnd.nextFloat() * 0.4f)
            p.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(withAlpha(item.accent, 34), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r, p)
        }
        p.shader = null

        // Flowing gold marble veins
        p.style = Paint.Style.STROKE
        for (i in 0 until 9) {
            val path = Path()
            var x = -w * 0.05f
            var y = h * (0.08f + i * 0.11f)
            path.moveTo(x, y)
            val steps = 8
            for (s in 1..steps) {
                val nx = (w * 1.1f) * s / steps
                val ny = y + (rnd.nextFloat() - 0.42f) * h * 0.16f
                path.quadTo((x + nx) * 0.5f, (y + ny) * 0.5f + (rnd.nextFloat() - 0.5f) * h * 0.06f, nx, ny)
                x = nx; y = ny
            }
            p.strokeWidth = max(1.4f, w * (0.0018f + (i % 3) * 0.002f))
            p.color = withAlpha(item.accent, if (i % 3 == 0) 145 else 68)
            canvas.drawPath(path, p)
        }
        p.style = Paint.Style.FILL
    }

    private fun drawNebula(canvas: Canvas, w: Float, h: Float, item: WallpaperItem, rnd: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 4) {
            val cx = w * (0.18f + rnd.nextFloat() * 0.64f)
            val cy = h * (0.16f + rnd.nextFloat() * 0.62f)
            val r = w * (0.55f + rnd.nextFloat() * 0.35f)
            val col = shiftHue(item.accent, i * 44f - 40f)
            p.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(withAlpha(col, 98), withAlpha(col, 24), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r, p)
        }
        p.shader = null
        for (i in 0 until 150) {
            val sx = rnd.nextFloat() * w
            val sy = rnd.nextFloat() * h
            val big = i % 16 == 0
            val sr = w * if (big) 0.006f else (0.0015f + rnd.nextFloat() * 0.003f)
            p.color = withAlpha(if (big) item.accent else Color.WHITE, if (big) 235 else 60 + rnd.nextInt(165))
            canvas.drawCircle(sx, sy, sr, p)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun shiftHue(color: Int, deg: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[0] = (hsv[0] + deg + 360f) % 360f
        return Color.HSVToColor(hsv)
    }
}
