package com.ejemplo.whatif.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * 4-лучевая звезда Gemini с градиентом Синий → Фиолетовый → Красный → Жёлтый.
 */
class GeminiSparkleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val colors = intArrayOf(
        0xFF4285F4.toInt(),
        0xFF9B51E0.toInt(),
        0xFFEA4335.toInt(),
        0xFFFBBC05.toInt()
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val path = Path()
    private val gradientMatrix = Matrix()
    private var shader: LinearGradient? = null

    private var phase = 0f
    private var isThinking = false

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 5200L
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.RESTART
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setThinking(thinking: Boolean) {
        if (isThinking == thinking) return
        isThinking = thinking
        animator.duration = if (thinking) 1400L else 5200L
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
        if (w <= 0 || h <= 0) return
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            colors,
            floatArrayOf(0f, 0.34f, 0.68f, 1f),
            Shader.TileMode.MIRROR
        )
        rebuildStarPath(w.toFloat(), h.toFloat())
    }

    private fun rebuildStarPath(w: Float, h: Float) {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = min(w, h) * 0.44f
        val ctrl = r * 0.16f

        path.reset()
        path.moveTo(cx, cy - r)
        path.quadTo(cx + ctrl, cy - ctrl, cx + r, cy)
        path.quadTo(cx + ctrl, cy + ctrl, cx, cy + r)
        path.quadTo(cx - ctrl, cy + ctrl, cx - r, cy)
        path.quadTo(cx - ctrl, cy - ctrl, cx, cy - r)
        path.close()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = shader ?: return
        val cx = width * 0.5f
        val cy = height * 0.5f

        val angle = if (isThinking) phase * 360f else 18f * sin((phase * 2.0 * PI).toFloat())
        val pulse = if (isThinking) {
            1f + 0.10f * sin((phase * 4.0 * PI).toFloat())
        } else {
            1f + 0.04f * sin((phase * 2.0 * PI).toFloat())
        }

        gradientMatrix.reset()
        gradientMatrix.setRotate(phase * 360f, cx, cy)
        s.setLocalMatrix(gradientMatrix)
        paint.shader = s

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(angle)
        canvas.scale(pulse, pulse)
        canvas.translate(-cx, -cy)
        canvas.drawPath(path, paint)
        canvas.restore()
    }
}
