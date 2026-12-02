package com.ejemplo.whatif.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * Двумерная колода карточек:
 * - Ось X (вправо/влево как в Tinder): смена историй «А что если..?».
 * - Ось Y (вниз/вверх): погружение в альтернативные ветки игроков и возврат назад.
 */
class StoryDeckLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    interface DeckListener {
        fun canSwipeHorizontal(direction: Int): Boolean
        fun canSwipeVertical(dragDown: Boolean): Boolean
        fun prepareHorizontalPreview(container: FrameLayout, direction: Int)
        fun getHorizontalBadgeLabel(direction: Int): String
        fun onHorizontalSwipeCommitted(direction: Int)
        fun onHorizontalSwipeBlocked(direction: Int)
        fun prepareVerticalPreview(container: FrameLayout, dragDown: Boolean)
        fun getVerticalBadgeLabel(dragDown: Boolean): String
        fun onVerticalSwipeCommitted(dragDown: Boolean)
    }

    companion object {
        private const val AXIS_NONE = 0
        private const val AXIS_HORIZONTAL = 1
        private const val AXIS_VERTICAL = 2
    }

    var listener: DeckListener? = null

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val smoothOutInterpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
    private val springBackInterpolator = OvershootInterpolator(0.7f)

    private var underSlot: FrameLayout
    private var frontSlot: FrameLayout
    private val dragBadge: TextView

    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var activeAxis = AXIS_NONE
    private var previewDirection = 0
    private var previewPrepared = false
    private var isAnimating = false

    init {
        clipChildren = false
        clipToPadding = false

        underSlot = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            visibility = INVISIBLE
        }
        frontSlot = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        dragBadge = TextView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = (56f * density).toInt()
            }
            setPadding(
                (18f * density).toInt(),
                (9f * density).toInt(),
                (18f * density).toInt(),
                (9f * density).toInt()
            )
            setTextColor(0xFFF2F4F8.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = GeminiCapsuleDrawable(20f * density, 1.3f * density, 0xE616181F.toInt())
            elevation = 12f * density
            alpha = 0f
            visibility = GONE
        }

        addView(underSlot)
        addView(frontSlot)
        addView(dragBadge)
    }

    fun getFrontContainer(): FrameLayout = frontSlot

    fun isTransitioning(): Boolean = isAnimating

    fun setTopBadgeInset(statusBarTopPx: Int) {
        val lp = dragBadge.layoutParams as LayoutParams
        lp.topMargin = statusBarTopPx + (14f * density).toInt()
        dragBadge.layoutParams = lp
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (isAnimating) return true

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                activeAxis = AXIS_NONE
                previewDirection = 0
                previewPrepared = false
                resetVelocityTracker(ev)
            }

            MotionEvent.ACTION_MOVE -> {
                if (activeAxis != AXIS_NONE) return true
                val dx = ev.x - downX
                val dy = ev.y - downY
                val absDx = abs(dx)
                val absDy = abs(dy)

                if (absDx > touchSlop && absDx > absDy * 1.15f) {
                    activeAxis = AXIS_HORIZONTAL
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
                if (absDy > touchSlop && absDy > absDx * 1.15f) {
                    val dragDown = dy > 0f
                    val scrollDir = if (dragDown) -1 else 1
                    val childNeedsScroll = canChildScrollVertically(frontSlot, scrollDir, downX, downY)
                    if (!childNeedsScroll && listener?.canSwipeVertical(dragDown) == true) {
                        activeAxis = AXIS_VERTICAL
                        parent?.requestDisallowInterceptTouchEvent(true)
                        return true
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                recycleVelocityTracker()
            }
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isAnimating) return true
        velocityTracker?.addMovement(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                activeAxis = AXIS_NONE
                previewDirection = 0
                previewPrepared = false
                resetVelocityTracker(event)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                val dy = event.y - downY

                if (activeAxis == AXIS_NONE) {
                    val absDx = abs(dx)
                    val absDy = abs(dy)
                    if (absDx > touchSlop && absDx >= absDy) {
                        activeAxis = AXIS_HORIZONTAL
                    } else if (absDy > touchSlop && absDy > absDx) {
                        val dragDown = dy > 0f
                        val scrollDir = if (dragDown) -1 else 1
                        if (!canChildScrollVertically(frontSlot, scrollDir, downX, downY) &&
                            listener?.canSwipeVertical(dragDown) == true
                        ) {
                            activeAxis = AXIS_VERTICAL
                        }
                    }
                }

                if (activeAxis == AXIS_HORIZONTAL) {
                    handleHorizontalDrag(dx)
                } else if (activeAxis == AXIS_VERTICAL) {
                    handleVerticalDrag(dy)
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val dx = event.x - downX
                val dy = event.y - downY
                velocityTracker?.computeCurrentVelocity(1000)
                val vx = velocityTracker?.xVelocity ?: 0f
                val vy = velocityTracker?.yVelocity ?: 0f
                recycleVelocityTracker()

                if (activeAxis == AXIS_HORIZONTAL) {
                    finishHorizontalDrag(dx, vx, event.actionMasked == MotionEvent.ACTION_CANCEL)
                } else if (activeAxis == AXIS_VERTICAL) {
                    finishVerticalDrag(dy, vy, event.actionMasked == MotionEvent.ACTION_CANCEL)
                }
                activeAxis = AXIS_NONE
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun canChildScrollVertically(view: View, direction: Int, x: Float, y: Float): Boolean {
        if (view.visibility != VISIBLE) return false
        if (view is ViewGroup) {
            for (i in view.childCount - 1 downTo 0) {
                val child = view.getChildAt(i)
                if (child.visibility != VISIBLE) continue
                val localX = x - child.left + view.scrollX
                val localY = y - child.top + view.scrollY
                if (localX >= 0f && localX < child.width && localY >= 0f && localY < child.height) {
                    if (canChildScrollVertically(child, direction, localX, localY)) {
                        return true
                    }
                }
            }
        }
        return view.canScrollVertically(direction)
    }

    private fun handleHorizontalDrag(dx: Float) {
        val w = width.coerceAtLeast(1).toFloat()
        val direction = if (dx >= 0f) 1 else -1
        val allowed = listener?.canSwipeHorizontal(direction) == true

        if (!allowed) {
            // Мягкое резиновое сопротивление, если свайп в запрещённую сторону
            previewPrepared = false
            previewDirection = 0
            underSlot.visibility = INVISIBLE
            dragBadge.alpha = 0f
            dragBadge.visibility = GONE

            val damped = dx * 0.28f
            frontSlot.translationX = damped
            frontSlot.translationY = 0f
            frontSlot.scaleX = 1f
            frontSlot.scaleY = 1f
            frontSlot.rotation = (damped / w) * 6f
            return
        }

        if (!previewPrepared || previewDirection != direction) {
            previewDirection = direction
            previewPrepared = true
            underSlot.removeAllViews()
            listener?.prepareHorizontalPreview(underSlot, direction)
            underSlot.visibility = VISIBLE
            dragBadge.text = listener?.getHorizontalBadgeLabel(direction) ?: ""
            dragBadge.visibility = VISIBLE
        }

        val progress = (abs(dx) / (w * 0.45f)).coerceIn(0f, 1f)
        frontSlot.translationX = dx
        frontSlot.translationY = -abs(dx) * 0.03f
        frontSlot.rotation = (dx / w) * 11f
        val frontScale = 1f - 0.03f * progress
        frontSlot.scaleX = frontScale
        frontSlot.scaleY = frontScale

        val underScale = 0.93f + 0.07f * progress
        underSlot.scaleX = underScale
        underSlot.scaleY = underScale
        underSlot.alpha = 0.45f + 0.55f * progress
        underSlot.translationX = 0f
        underSlot.translationY = 0f

        dragBadge.alpha = ((progress - 0.12f) / 0.55f).coerceIn(0f, 1f)
    }

    private fun finishHorizontalDrag(dx: Float, vx: Float, cancelled: Boolean) {
        val w = width.coerceAtLeast(1).toFloat()
        val direction = if (dx >= 0f) 1 else -1
        val allowed = listener?.canSwipeHorizontal(direction) == true

        if (!allowed) {
            snapFrontBack()
            if (!cancelled && abs(dx) > 24f * density) {
                listener?.onHorizontalSwipeBlocked(direction)
            }
            return
        }

        val minDist = w * 0.21f
        val minVel = 620f * density
        val sameDirVelocity = (direction > 0 && vx > minVel) || (direction < 0 && vx < -minVel)
        val shouldCommit = !cancelled && (abs(dx) > minDist || (abs(dx) > 36f * density && sameDirVelocity))

        if (shouldCommit) {
            commitHorizontalAnimation(direction)
        } else {
            snapFrontBack()
        }
    }

    private fun handleVerticalDrag(dy: Float) {
        val h = height.coerceAtLeast(1).toFloat()
        val dragDown = dy > 0f
        val dir = if (dragDown) 1 else -1
        val allowed = listener?.canSwipeVertical(dragDown) == true
        if (!allowed) {
            previewPrepared = false
            previewDirection = 0
            underSlot.visibility = INVISIBLE
            dragBadge.alpha = 0f
            dragBadge.visibility = GONE

            frontSlot.translationX = 0f
            frontSlot.translationY = dy * 0.25f
            frontSlot.rotation = 0f
            frontSlot.scaleX = 1f
            frontSlot.scaleY = 1f
            return
        }

        if (!previewPrepared || previewDirection != dir) {
            previewDirection = dir
            previewPrepared = true
            underSlot.removeAllViews()
            listener?.prepareVerticalPreview(underSlot, dragDown)
            underSlot.visibility = VISIBLE
            dragBadge.text = listener?.getVerticalBadgeLabel(dragDown) ?: ""
            dragBadge.visibility = VISIBLE
        }

        val progress = (abs(dy) / (h * 0.36f)).coerceIn(0f, 1f)
        frontSlot.translationY = dy
        val frontScale = 1f - 0.04f * progress
        frontSlot.scaleX = frontScale
        frontSlot.scaleY = frontScale

        val underScale = 0.94f + 0.06f * progress
        underSlot.scaleX = underScale
        underSlot.scaleY = underScale
        underSlot.alpha = 0.45f + 0.55f * progress
        underSlot.translationX = 0f
        underSlot.translationY = 0f

        dragBadge.alpha = ((progress - 0.10f) / 0.50f).coerceIn(0f, 1f)
    }

    private fun finishVerticalDrag(dy: Float, vy: Float, cancelled: Boolean) {
        val h = height.coerceAtLeast(1).toFloat()
        val dragDown = dy > 0f
        val allowed = listener?.canSwipeVertical(dragDown) == true
        if (!allowed) {
            snapFrontBack()
            return
        }

        val minDist = h * 0.16f
        val minVel = 560f * density
        val sameDirVelocity = (dragDown && vy > minVel) || (!dragDown && vy < -minVel)
        val shouldCommit = !cancelled && (abs(dy) > minDist || (abs(dy) > 32f * density && sameDirVelocity))

        if (shouldCommit) {
            commitVerticalAnimation(dragDown)
        } else {
            snapFrontBack()
        }
    }

    fun animateAdvanceHorizontal(direction: Int = 1): Boolean {
        if (isAnimating) return false
        if (listener?.canSwipeHorizontal(direction) != true) {
            listener?.onHorizontalSwipeBlocked(direction)
            return false
        }
        underSlot.removeAllViews()
        listener?.prepareHorizontalPreview(underSlot, direction)
        underSlot.visibility = VISIBLE
        underSlot.scaleX = 0.94f
        underSlot.scaleY = 0.94f
        underSlot.alpha = 0.5f
        commitHorizontalAnimation(direction)
        return true
    }

    fun animateVerticalTransition(dragDown: Boolean): Boolean {
        if (isAnimating) return false
        if (listener?.canSwipeVertical(dragDown) != true) return false
        underSlot.removeAllViews()
        listener?.prepareVerticalPreview(underSlot, dragDown)
        underSlot.visibility = VISIBLE
        underSlot.scaleX = 0.94f
        underSlot.scaleY = 0.94f
        underSlot.alpha = 0.5f
        commitVerticalAnimation(dragDown)
        return true
    }

    private fun commitHorizontalAnimation(direction: Int) {
        isAnimating = true
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val targetX = width * 1.18f * direction
        val targetRot = 13f * direction

        hideBadgeSmoothly()

        underSlot.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(270L)
            .setInterpolator(smoothOutInterpolator)
            .start()

        frontSlot.animate()
            .translationX(targetX)
            .rotation(targetRot)
            .alpha(0.75f)
            .setDuration(270L)
            .setInterpolator(smoothOutInterpolator)
            .setListener(object : AnimatorListenerAdapter() {
                private var isCancelled = false

                override fun onAnimationCancel(animation: Animator) {
                    isCancelled = true
                    frontSlot.animate().setListener(null)
                    isAnimating = false
                }

                override fun onAnimationEnd(animation: Animator) {
                    frontSlot.animate().setListener(null)
                    if (!isCancelled) {
                        swapSlotsAfterCommit()
                        listener?.onHorizontalSwipeCommitted(direction)
                    }
                    isAnimating = false
                }
            })
            .start()
    }

    private fun commitVerticalAnimation(dragDown: Boolean) {
        isAnimating = true
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        val targetY = height * 1.08f * (if (dragDown) 1f else -1f)

        hideBadgeSmoothly()

        underSlot.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(280L)
            .setInterpolator(smoothOutInterpolator)
            .start()

        frontSlot.animate()
            .translationY(targetY)
            .scaleX(0.95f)
            .scaleY(0.95f)
            .alpha(0.65f)
            .setDuration(280L)
            .setInterpolator(smoothOutInterpolator)
            .setListener(object : AnimatorListenerAdapter() {
                private var isCancelled = false

                override fun onAnimationCancel(animation: Animator) {
                    isCancelled = true
                    frontSlot.animate().setListener(null)
                    isAnimating = false
                }

                override fun onAnimationEnd(animation: Animator) {
                    frontSlot.animate().setListener(null)
                    if (!isCancelled) {
                        swapSlotsAfterCommit()
                        listener?.onVerticalSwipeCommitted(dragDown)
                    }
                    isAnimating = false
                }
            })
            .start()
    }

    private fun snapFrontBack() {
        isAnimating = true
        hideBadgeSmoothly()

        underSlot.animate()
            .scaleX(0.93f)
            .scaleY(0.93f)
            .alpha(0.45f)
            .setDuration(220L)
            .setInterpolator(smoothOutInterpolator)
            .start()

        frontSlot.animate()
            .translationX(0f)
            .translationY(0f)
            .rotation(0f)
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(240L)
            .setInterpolator(springBackInterpolator)
            .setListener(object : AnimatorListenerAdapter() {
                private var isCancelled = false

                override fun onAnimationCancel(animation: Animator) {
                    isCancelled = true
                    frontSlot.animate().setListener(null)
                    isAnimating = false
                }

                override fun onAnimationEnd(animation: Animator) {
                    frontSlot.animate().setListener(null)
                    if (!isCancelled) {
                        underSlot.visibility = INVISIBLE
                        underSlot.removeAllViews()
                        previewPrepared = false
                    }
                    isAnimating = false
                }
            })
            .start()
    }

    private fun swapSlotsAfterCommit() {
        val oldFront = frontSlot
        frontSlot = underSlot
        underSlot = oldFront

        frontSlot.apply {
            translationX = 0f
            translationY = 0f
            rotation = 0f
            scaleX = 1f
            scaleY = 1f
            alpha = 1f
            visibility = VISIBLE
            bringToFront()
        }
        dragBadge.bringToFront()

        underSlot.apply {
            removeAllViews()
            translationX = 0f
            translationY = 0f
            rotation = 0f
            scaleX = 1f
            scaleY = 1f
            alpha = 1f
            visibility = INVISIBLE
        }
        previewPrepared = false
    }

    private fun hideBadgeSmoothly() {
        if (dragBadge.visibility == VISIBLE) {
            dragBadge.animate()
                .alpha(0f)
                .setDuration(140L)
                .withEndAction { dragBadge.visibility = GONE }
                .start()
        }
    }

    private fun resetVelocityTracker(ev: MotionEvent) {
        velocityTracker?.recycle()
        velocityTracker = VelocityTracker.obtain().apply { addMovement(ev) }
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }
}
