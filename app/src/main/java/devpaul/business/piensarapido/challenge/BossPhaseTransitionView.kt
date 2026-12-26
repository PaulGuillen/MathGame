package devpaul.business.piensarapido.challenge

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.AttributeSet
import android.view.View
import androidx.core.content.res.ResourcesCompat
import devpaul.business.piensarapido.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One soft energy surge with a label below the character; never flashes over its face. */
class BossPhaseTransitionView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val arena = RectF()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val aura = Paint(Paint.ANTI_ALIAS_FLAG)
    private var color = 0
    private var progress = 0f
    private var animator: ValueAnimator? = null
    private var scene: BossSceneView? = null
    private var swapped = false
    private var reduced = false
    private var reducedCompletion: (() -> Unit)? = null
    private var reducedStart = 0L
    internal val running get() = animator != null || reducedCompletion != null
    private val reducedFrame = object : Runnable {
        override fun run() {
            if (reducedCompletion == null) return
            val value = ((SystemClock.uptimeMillis() - reducedStart) / 200f).coerceIn(0f, 1f)
            scene?.phaseBlend = value
            if (value >= 1f) {
                val done = reducedCompletion
                cancel(); done?.invoke()
            } else postDelayed(this, 16)
        }
    }

    init { visibility = GONE; isClickable = false; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    fun setArena(bounds: RectF) { arena.set(bounds); invalidate() }

    internal fun start(boss: BossSceneView, target: BossScene, accent: Int, name: String, finished: () -> Unit) {
        if (running) return
        color = accent; scene = boss; swapped = false; progress = 0f
        reduced = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f ||
            (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled())
        visibility = VISIBLE
        announceForAccessibility(context.getString(R.string.boss_phase_announcement, name))
        if (reduced) { boss.crossfadeTo(target); swapped = true }
        // Drive reduced motion with wall time as a short dissolve; system animator scale may be zero.
        if (reduced) {
            reducedCompletion = finished; reducedStart = SystemClock.uptimeMillis(); post(reducedFrame)
            return
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1500
            addUpdateListener {
                progress = it.animatedValue as Float
                if (progress >= .42f && !swapped) { boss.crossfadeTo(target); swapped = true }
                boss.phaseBlend = ((progress - .42f) / .40f).coerceIn(0f, 1f)
                boss.cameraZoom = 1f + .025f * sin(progress * PI).toFloat()
                boss.translationX = if (progress in .40f.. .62f) sin(progress * 60f) * dp(2) else 0f
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationEnd(animation: Animator) { if (!cancelled) { this@BossPhaseTransitionView.cancel(); finished() } }
            })
            start()
        }
    }

    fun cancel() {
        removeCallbacks(reducedFrame); reducedCompletion = null
        animator?.cancel(); animator = null
        scene?.apply { clearCrossfade(); cameraZoom = 1f; translationX = 0f }
        scene = null; visibility = GONE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (arena.isEmpty || reduced) return
        val strength = sin(progress * PI).toFloat().coerceAtLeast(0f)
        val cx = arena.centerX(); val cy = arena.top + arena.height() * .72f
        val radius = arena.width() * .70f
        aura.shader = RadialGradient(cx, cy, radius, intArrayOf(color and 0x00ffffff or ((strength * 32).toInt() shl 24), 0), null, Shader.TileMode.CLAMP)
        canvas.save(); canvas.clipRect(arena)
        canvas.drawRect(arena, aura)
        ink.color = color; ink.alpha = (strength * 175).toInt()
        repeat(18) { index ->
            val angle = index * 2.0 * PI / 18 + progress * .65
            // Keep energy sparks along the outer edges, outside the central face region.
            val x = cx + cos(angle).toFloat() * arena.width() * .46f
            val y = cy + sin(angle).toFloat() * arena.height() * .30f
            if (x < arena.left + arena.width() * .18f || x > arena.right - arena.width() * .18f || y > arena.top + arena.height() * .65f)
                canvas.drawCircle(x, y, dp(2) + dp(2) * strength, ink)
        }
        val label = context.getString(R.string.boss_phase_two)
        ink.shader = null; ink.typeface = ResourcesCompat.getFont(context, R.font.challenge_bold)
        ink.textSize = dp(15); ink.textAlign = Paint.Align.CENTER
        val width = ink.measureText(label) + dp(40)
        val bottom = arena.bottom - dp(14)
        ink.color = 0xe61b2028.toInt(); ink.alpha = (strength * 230).toInt()
        canvas.drawRoundRect(cx - width / 2, bottom - dp(38), cx + width / 2, bottom, dp(19), dp(19), ink)
        ink.color = color; ink.alpha = (strength * 255).toInt()
        canvas.drawText(label, cx, bottom - dp(12), ink)
        canvas.restore()
    }

    private fun dp(value: Int) = context.mapDp(value.toFloat())
    override fun onDetachedFromWindow() { cancel(); super.onDetachedFromWindow() }
}
