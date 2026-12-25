package devpaul.business.piensarapido.ui.loading

import android.content.Context
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import devpaul.business.piensarapido.R

/** Masks content without removing it from measurement, so loading keeps its layout. */
class StatsSkeletonLayout @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    private var overlay: Placeholder? = null
    var isLoading = false
        private set

    override fun onFinishInflate() {
        super.onFinishInflate()
        val variant = tag?.toString().orEmpty()
        overlay = Placeholder(context, variant).also {
            it.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }
        setLoading(variant != "button")
    }

    fun setLoading(loading: Boolean) {
        val targetVisibility = if (loading) VISIBLE else GONE
        if (isLoading == loading && overlay?.visibility == targetVisibility) return
        isLoading = loading
        getChildAt(0)?.apply {
            visibility = if (loading) INVISIBLE else VISIBLE
            importantForAccessibility =
                if (loading) IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS else IMPORTANT_FOR_ACCESSIBILITY_AUTO
        }
        overlay?.apply {
            visibility = targetVisibility
            setAnimating(loading)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val content = getChildAt(0)
        if (content == null) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        // The overlay follows the content's size; it must never determine wrap_content.
        measureChildWithMargins(content, widthMeasureSpec, 0, heightMeasureSpec, 0)
        val margins = content.layoutParams as LayoutParams
        val horizontal = paddingLeft + paddingRight + margins.leftMargin + margins.rightMargin
        val vertical = paddingTop + paddingBottom + margins.topMargin + margins.bottomMargin
        setMeasuredDimension(
            resolveSize(
                maxOf(suggestedMinimumWidth, content.measuredWidth + horizontal),
                widthMeasureSpec
            ),
            resolveSize(
                maxOf(suggestedMinimumHeight, content.measuredHeight + vertical),
                heightMeasureSpec
            )
        )
        if ((margins.width == LayoutParams.MATCH_PARENT && content.measuredWidth != measuredWidth - horizontal) ||
            (margins.height == LayoutParams.MATCH_PARENT && content.measuredHeight != measuredHeight - vertical)
        ) {
            content.measure(
                if (margins.width == LayoutParams.MATCH_PARENT) MeasureSpec.makeMeasureSpec(
                    (measuredWidth - horizontal).coerceAtLeast(
                        0
                    ), MeasureSpec.EXACTLY
                )
                else getChildMeasureSpec(widthMeasureSpec, horizontal, margins.width),
                if (margins.height == LayoutParams.MATCH_PARENT) MeasureSpec.makeMeasureSpec(
                    (measuredHeight - vertical).coerceAtLeast(
                        0
                    ), MeasureSpec.EXACTLY
                )
                else getChildMeasureSpec(heightMeasureSpec, vertical, margins.height)
            )
        }
        if (overlay?.visibility == VISIBLE) {
            overlay?.measure(
                MeasureSpec.makeMeasureSpec(measuredWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(measuredHeight, MeasureSpec.EXACTLY)
            )
        }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean =
        isLoading || super.onInterceptTouchEvent(event)

    override fun onTouchEvent(event: MotionEvent): Boolean = isLoading || super.onTouchEvent(event)

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        overlay?.setAnimating(visibility == VISIBLE && isLoading)
    }

    override fun onDetachedFromWindow() {
        overlay?.setAnimating(false)
        super.onDetachedFromWindow()
    }
}

private class Placeholder(context: Context, private val variant: String) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private val surface = ContextCompat.getColor(context, R.color.design_surface)
    private val panel = ContextCompat.getColor(context, R.color.design_secondary_button)
    private val block = ContextCompat.getColor(context, R.color.design_disabled_background)
    private val gradientMatrix = Matrix()
    private var gradient: LinearGradient? = null
    private var animator: ValueAnimator? = null
    private var animationRequested = false
    private var lastFrame = 0L
    private fun dp(value: Float) = value * density

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0) gradient = LinearGradient(
            0f, 0f, w * .6f, 0f,
            intArrayOf(block, surface, block), null, Shader.TileMode.CLAMP
        )
    }

    fun setAnimating(requested: Boolean) {
        animationRequested = requested
        updateAnimation()
    }

    private fun updateAnimation() {
        val animationsEnabled = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
        if (!animationRequested || !isAttachedToWindow || !isShown || windowVisibility != VISIBLE || !animationsEnabled) {
            animator?.cancel()
            return
        }
        if (animator?.isStarted == true) return
        lastFrame = 0L
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1400L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                val now = SystemClock.uptimeMillis()
                // Limit redraws to about 30 fps; no intermediate bitmaps are created.
                if (now - lastFrame >= 32L) {
                    lastFrame = now
                    gradientMatrix.setTranslate(
                        ((it.animatedValue as Float) * 1.6f - .6f) * width,
                        0f
                    )
                    gradient?.setLocalMatrix(gradientMatrix)
                    invalidate()
                }
            }
            start()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimation()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        updateAnimation()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun Canvas.box(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        color: Int = block,
        radius: Float = dp(8f)
    ) {
        paint.color = color
        paint.shader = if (color == block) gradient else null
        paint.style = Paint.Style.FILL
        drawRoundRect(left, top, right, bottom, radius, radius, paint)
    }

    override fun onDraw(canvas: Canvas) = with(canvas) {
        val w = this@Placeholder.width.toFloat()
        val h = this@Placeholder.height.toFloat()
        val pad = dp(16f)
        when (variant) {
            "button" -> {
                box(0f, 0f, w, h, panel, h / 2)
                box(w * .28f, h / 2 - dp(7f), w * .72f, h / 2 + dp(7f))
            }

            "ranking" -> repeat(3) { index ->
                val y = dp(82f) * index
                box(0f, y, w, y + dp(72f), surface, dp(18f))
                box(pad, y + dp(20f), pad + dp(32f), y + dp(52f), block, dp(16f))
                box(dp(60f), y + dp(18f), w * .68f, y + dp(32f))
                box(dp(60f), y + dp(42f), w * .55f, y + dp(52f))
                box(w - dp(44f), y + dp(22f), w - pad, y + dp(44f))
            }

            "summary" -> {
                val firstHeight = h * .57f
                box(0f, 0f, w, firstHeight, surface, dp(24f))
                paint.color = block
                paint.shader = gradient
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(24f)
                drawCircle(w / 2, firstHeight * .42f, minOf(w * .24f, firstHeight * .25f), paint)
                paint.style = Paint.Style.FILL
                box(w * .38f, firstHeight * .39f, w * .62f, firstHeight * .45f)
                box(pad, firstHeight - dp(70f), w / 2 - dp(4f), firstHeight - pad)
                box(w / 2 + dp(4f), firstHeight - dp(70f), w - pad, firstHeight - pad)
                val detailsTop = firstHeight + dp(20f)
                box(0f, detailsTop, w, h, surface, dp(24f))
                repeat(4) { row ->
                    val y = detailsTop + pad + (h - detailsTop - 2 * pad) / 4 * row
                    box(pad, y + dp(8f), w * .46f, y + dp(22f))
                    box(w * .65f, y + dp(8f), w - pad, y + dp(22f))
                }
            }

            else -> {
                box(0f, 0f, w, h, surface, dp(24f))
                box(pad, pad, pad + dp(48f), pad + dp(48f), block, dp(24f))
                box(dp(76f), dp(22f), w * .63f, dp(40f))
                box(dp(76f), dp(48f), w * .56f, dp(60f))
                val gap = dp(8f)
                val cell = (w - 2 * pad - 2 * gap) / 3
                repeat(3) { column ->
                    val x = pad + (cell + gap) * column
                    box(x, dp(96f), x + cell, dp(196f), panel, dp(16f))
                    box(x + cell * .22f, dp(112f), x + cell * .78f, dp(124f))
                    box(x + cell * .34f, dp(140f), x + cell * .66f, dp(164f))
                    box(x + cell * .2f, dp(176f), x + cell * .8f, dp(186f))
                }
                box(pad, h - dp(68f), w - pad, h - pad, block, dp(26f))
            }
        }
    }
}
