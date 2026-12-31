package com.bareeq.glasswidgets.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.*

class AuroraSplashView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var phase = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animator: ValueAnimator? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 9000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Deep obsidian gradient backdrop
        paint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0xFF050811.toInt(), 0xFF0A1626.toInt(), 0xFF050B16.toInt()),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        // Three gently orbiting aurora glass orbs
        val orb1x = w * (0.28f + 0.16f * cos(phase))
        val orb1y = h * (0.26f + 0.08f * sin(phase))
        drawOrb(canvas, orb1x, orb1y, w * 0.68f, 0xFF34D399.toInt(), 110)

        val orb2x = w * (0.76f + 0.14f * sin(phase * 1.1f))
        val orb2y = h * (0.48f + 0.10f * cos(phase * 0.9f))
        drawOrb(canvas, orb2x, orb2y, w * 0.62f, 0xFF38BDF8.toInt(), 92)

        val orb3x = w * (0.45f + 0.18f * cos(phase * 0.8f + 2f))
        val orb3y = h * (0.76f + 0.07f * sin(phase + 1f))
        drawOrb(canvas, orb3x, orb3y, w * 0.66f, 0xFFF5C86B.toInt(), 82)

        // Slowly rotating delicate golden Islamic star halo in center
        val cx = w * 0.5f
        val cy = h * 0.37f
        val r = min(w, h) * 0.25f
        val deg = Math.toDegrees(phase.toDouble()).toFloat() * 0.28f
        canvas.save()
        canvas.rotate(deg, cx, cy)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f
        paint.color = Color.argb(46, 245, 200, 107)
        draw8Star(canvas, cx, cy, r)
        canvas.rotate(22.5f, cx, cy)
        paint.color = Color.argb(30, 255, 255, 255)
        draw8Star(canvas, cx, cy, r * 1.24f)
        canvas.restore()
        paint.style = Paint.Style.FILL
    }

    private fun drawOrb(canvas: Canvas, cx: Float, cy: Float, r: Float, col: Int, alpha: Int) {
        paint.shader = RadialGradient(
            cx, cy, r,
            intArrayOf(
                Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col)),
                Color.argb(alpha / 4, Color.red(col), Color.green(col), Color.blue(col)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, paint)
        paint.shader = null
    }

    private fun draw8Star(canvas: Canvas, cx: Float, cy: Float, r: Float) {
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
            canvas.drawPath(path, paint)
        }
    }
}
