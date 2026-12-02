package com.ejemplo.whatif.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Верхнее анимированное свечение в стиле чата Gemini с 4 цветами:
 * Синий (#4285F4), Фиолетовый (#9B51E0), Красный (#EA4335), Жёлтый (#FBBC05).
 */
class GeminiAuroraView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var welcomeMode: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            rebuildShaders()
            invalidate()
        }

    private val bgColor = 0xFF0E0F12.toInt()
    private val orbColors = intArrayOf(
        0xFF4285F4.toInt(),
        0xFF9B51E0.toInt(),
        0xFFEA4335.toInt(),
        0xFFFBBC05.toInt()
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val starPath = Path()
    private val orbMatrix = Matrix()
    private val orbRect = RectF()

    private var phase = 0f
    private var baseOrbRadius = 1f
    private var ribbonShader: LinearGradient? = null
    private var bottomScrimShader: LinearGradient? = null
    private val orbShaders = arrayOfNulls<RadialGradient>(4)

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 14000L
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.RESTART
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animator.isStarted) animator.start()
        else if (animator.isPaused) animator.resume()
    }

    override fun onDetachedFromWindow() {
        animator.pause()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildShaders()
    }

    private fun rebuildShaders() {
        if (width <= 0 || height <= 0) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        baseOrbRadius = (w * 0.55f).coerceAtLeast(1f)

        val orbAlphas = if (welcomeMode) {
            intArrayOf(185, 180, 155, 125)
        } else {
            intArrayOf(92, 86, 72, 58)
        }
        for (i in orbColors.indices) {
            val a = orbAlphas[i]
            orbShaders[i] = RadialGradient(
                0f, 0f, baseOrbRadius,
                intArrayOf(withAlpha(orbColors[i], a), withAlpha(orbColors[i], a / 3), Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        if (welcomeMode) {
            ribbonShader = LinearGradient(
                0f, 0f, w, h * 0.48f,
                intArrayOf(
                    withAlpha(orbColors[0], 145),
                    withAlpha(orbColors[1], 135),
                    withAlpha(orbColors[2], 118),
                    withAlpha(orbColors[3], 100)
                ),
                floatArrayOf(0f, 0.34f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
            bottomScrimShader = LinearGradient(
                0f, h * 0.45f,
                0f, h,
                intArrayOf(
                    Color.TRANSPARENT,
                    withAlpha(bgColor, 195),
                    bgColor
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            ribbonShader = null
            bottomScrimShader = null
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val twoPi = (2.0 * PI).toFloat()
        val a1 = phase * twoPi
        val a2 = phase * twoPi + 1.55f
        val a3 = phase * twoPi + 3.1f
        val a4 = phase * twoPi + 4.7f

        if (welcomeMode) {
            // Мягкое верхнее свечение на всю высоту, плавно растворяемое bottomScrimShader
            ribbonShader?.let {
                paint.shader = it
                paint.alpha = 155
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.alpha = 255
            }

            drawOrb(
                canvas, 0,
                cx = w * (0.20f + 0.10f * sin(a1)),
                cy = h * (0.18f + 0.08f * cos(a1)),
                rx = w * 0.62f,
                ry = w * 0.62f
            )
            drawOrb(
                canvas, 1,
                cx = w * (0.54f + 0.12f * cos(a2)),
                cy = h * (0.27f + 0.09f * sin(a2)),
                rx = w * 0.64f,
                ry = w * 0.64f
            )
            drawOrb(
                canvas, 2,
                cx = w * (0.82f + 0.10f * sin(a3)),
                cy = h * (0.20f + 0.09f * cos(a3)),
                rx = w * 0.56f,
                ry = w * 0.56f
            )
            drawOrb(
                canvas, 3,
                cx = w * (0.70f + 0.14f * cos(a4)),
                cy = h * (0.40f + 0.07f * sin(a4)),
                rx = w * 0.48f,
                ry = w * 0.48f
            )

            drawTwinklingStar(canvas, w * 0.16f, h * 0.22f, dp(6f), 0.35f + 0.45f * (0.5f + 0.5f * sin(a1 * 2f)))
            drawTwinklingStar(canvas, w * 0.84f, h * 0.17f, dp(5f), 0.30f + 0.50f * (0.5f + 0.5f * cos(a2 * 2f)))
            drawTwinklingStar(canvas, w * 0.76f, h * 0.46f, dp(4f), 0.25f + 0.40f * (0.5f + 0.5f * sin(a3 * 2f)))

            bottomScrimShader?.let {
                scrimPaint.shader = it
                canvas.drawRect(0f, 0f, w, h, scrimPaint)
            }
        } else {
            // Деликатная верхняя аура поверх иллюстрации: полностью растворяется к низу без полосы и стыка
            drawOrb(
                canvas, 0,
                cx = w * (0.18f + 0.08f * sin(a1)),
                cy = h * (0.14f + 0.05f * cos(a1)),
                rx = w * 0.46f,
                ry = h * 0.70f
            )
            drawOrb(
                canvas, 1,
                cx = w * (0.48f + 0.10f * cos(a2)),
                cy = h * (0.18f + 0.06f * sin(a2)),
                rx = w * 0.48f,
                ry = h * 0.68f
            )
            drawOrb(
                canvas, 2,
                cx = w * (0.78f + 0.08f * sin(a3)),
                cy = h * (0.15f + 0.05f * cos(a3)),
                rx = w * 0.42f,
                ry = h * 0.66f
            )
            drawOrb(
                canvas, 3,
                cx = w * (0.90f + 0.06f * cos(a4)),
                cy = h * (0.22f + 0.05f * sin(a4)),
                rx = w * 0.36f,
                ry = h * 0.62f
            )
        }
    }

    private fun drawOrb(canvas: Canvas, index: Int, cx: Float, cy: Float, rx: Float, ry: Float) {
        val shader = orbShaders[index] ?: return
        val sx = rx / baseOrbRadius
        val sy = ry / baseOrbRadius
        orbMatrix.reset()
        orbMatrix.setScale(sx, sy)
        orbMatrix.postTranslate(cx, cy)
        shader.setLocalMatrix(orbMatrix)
        paint.shader = shader
        orbRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        canvas.drawOval(orbRect, paint)
    }

    private fun drawTwinklingStar(canvas: Canvas, cx: Float, cy: Float, r: Float, alphaFraction: Float) {
        val inner = r * 0.22f
        starPath.reset()
        starPath.moveTo(cx, cy - r)
        starPath.quadTo(cx + inner, cy - inner, cx + r, cy)
        starPath.quadTo(cx + inner, cy + inner, cx, cy + r)
        starPath.quadTo(cx - inner, cy + inner, cx - r, cy)
        starPath.quadTo(cx - inner, cy - inner, cx, cy - r)
        starPath.close()

        starPaint.alpha = (alphaFraction.coerceIn(0f, 1f) * 210f).toInt()
        canvas.drawPath(starPath, starPaint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
}
