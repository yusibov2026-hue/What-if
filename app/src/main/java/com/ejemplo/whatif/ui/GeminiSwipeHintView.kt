package com.ejemplo.whatif.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.sin

/**
 * Нижняя анимированная капсула подсказки:
 * «Свайпните вправо» + «от левого края» со световой волной слева направо.
 */
class GeminiSwipeHintView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var titleText: String = "Свайпните вправо"
        set(value) {
            field = value
            adjustTitleTextSize()
            invalidate()
        }

    var subText: String = "от левого края"
        set(value) {
            field = value
            invalidate()
        }

    private val colors = intArrayOf(
        0xFF4285F4.toInt(),
        0xFF9B51E0.toInt(),
        0xFFEA4335.toInt(),
        0xFFFBBC05.toInt()
    )

    private val density = resources.displayMetrics.density
    private val baseTitleSizePx = 15.5f * resources.displayMetrics.scaledDensity
    private val pillRect = RectF()
    private val clipPath = Path()
    private val chevronPath = Path()
    private val sweepMatrix = Matrix()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xD916181F.toInt()
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.3f * density
    }
    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF2F4F8.toInt()
        textSize = baseTitleSizePx
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF9AA1B2.toInt()
        textSize = 12f * resources.displayMetrics.scaledDensity
        textAlign = Paint.Align.CENTER
    }
    private val chevronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var phase = 0f
    private var nudgeAlpha = 0f
    private var waveWidth = 1f
    private var borderShader: LinearGradient? = null
    private var sweepShader: LinearGradient? = null

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2400L
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.RESTART
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun pulseNudge() {
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 650L
            addUpdateListener {
                nudgeAlpha = it.animatedValue as Float
                invalidate()
            }
            start()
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
        if (w <= 0) return
        val pillWidth = minOf(w - 32f * density, 290f * density)
        val pillHeight = 52f * density
        val left = (w - pillWidth) * 0.5f
        val top = 4f * density
        pillRect.set(left, top, left + pillWidth, top + pillHeight)

        val radius = pillRect.height() * 0.5f
        clipPath.reset()
        clipPath.addRoundRect(pillRect, radius, radius, Path.Direction.CW)

        borderShader = LinearGradient(
            pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
            intArrayOf(
                withAlpha(colors[0], 170),
                withAlpha(colors[1], 190),
                withAlpha(colors[2], 170),
                withAlpha(colors[3], 155)
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )

        waveWidth = (pillRect.width() * 0.55f).coerceAtLeast(1f)
        sweepShader = LinearGradient(
            0f, 0f, waveWidth, 0f,
            intArrayOf(
                Color.TRANSPARENT,
                withAlpha(colors[0], 55),
                withAlpha(colors[1], 75),
                withAlpha(colors[2], 50),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.25f, 0.52f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )

        adjustTitleTextSize()
    }

    private fun adjustTitleTextSize() {
        titlePaint.textSize = baseTitleSizePx
        if (pillRect.width() <= 0f) return
        val maxContentWidth = (pillRect.width() - 28f * density).coerceAtLeast(40f * density)
        val chevronsTotal = 34f * density
        val measured = titlePaint.measureText(titleText) + chevronsTotal
        if (measured > maxContentWidth) {
            val textBudget = (maxContentWidth - chevronsTotal).coerceAtLeast(20f * density)
            val rawTextWidth = titlePaint.measureText(titleText).coerceAtLeast(1f)
            val scale = (textBudget / rawTextWidth).coerceIn(0.65f, 1f)
            titlePaint.textSize = baseTitleSizePx * scale
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (pillRect.width() <= 0f) return

        val radius = pillRect.height() * 0.5f

        // Подложка капсулы
        canvas.drawRoundRect(pillRect, radius, radius, bgPaint)

        // Скользящий световой блик слева направо без аллокаций на кадре
        sweepShader?.let { shader ->
            canvas.save()
            canvas.clipPath(clipPath)
            val waveStart = pillRect.left - waveWidth + (pillRect.width() + waveWidth * 1.4f) * phase
            sweepMatrix.reset()
            sweepMatrix.setTranslate(waveStart, 0f)
            shader.setLocalMatrix(sweepMatrix)
            sweepPaint.shader = shader
            canvas.drawRect(pillRect, sweepPaint)
            canvas.restore()
        }

        // Контур градиентом Gemini
        borderPaint.shader = borderShader
        borderPaint.alpha = (205 + (50 * nudgeAlpha)).toInt().coerceIn(0, 255)
        canvas.drawRoundRect(pillRect, radius, radius, borderPaint)

        // Текст и 3 бегущие стрелки › › ›
        val shift = sin((phase * 2.0 * PI).toFloat()) * (3f * density)
        val textWidth = titlePaint.measureText(titleText)
        val chevronsTotal = 34f * density
        val contentStart = pillRect.centerX() - (textWidth + chevronsTotal) * 0.5f + shift * 0.4f

        val textBaseline = pillRect.centerY() - (titlePaint.descent() + titlePaint.ascent()) * 0.5f
        canvas.drawText(titleText, contentStart, textBaseline, titlePaint)

        val chevronBaseX = contentStart + textWidth + 14f * density + shift
        val cy = pillRect.centerY()
        val size = 4.6f * density
        for (i in 0 until 3) {
            val offset = (phase * 3f - i * 0.35f)
            val wave = ((sin(offset * 2.0 * PI) + 1.0) * 0.5).toFloat()
            val alpha = (95 + 160 * wave).toInt().coerceIn(60, 255)
            chevronPaint.color = withAlpha(colors[i % colors.size], alpha)
            val cx = chevronBaseX + i * (9f * density)
            chevronPath.reset()
            chevronPath.moveTo(cx - size * 0.45f, cy - size)
            chevronPath.lineTo(cx + size * 0.55f, cy)
            chevronPath.lineTo(cx - size * 0.45f, cy + size)
            canvas.drawPath(chevronPath, chevronPaint)
        }

        // Подпись под капсулой
        val subY = pillRect.bottom + 20f * density
        canvas.drawText(subText, width * 0.5f, subY, subPaint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
    }
}
