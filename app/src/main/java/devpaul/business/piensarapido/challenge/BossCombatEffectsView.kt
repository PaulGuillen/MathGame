package devpaul.business.piensarapido.challenge

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import devpaul.business.piensarapido.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Non-interactive feedback clipped to the arena; HUD and answer cards remain unobstructed. */
class BossCombatEffectsView(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private val arena = RectF()
    private val character = RectF()
    private val face = RectF()
    private val clip = Path()
    private val sparks = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animation: ValueAnimator? = null
    private var progress = 1f
    private var critical = false
    private var impact = false
    private var lastSide = -1
    private val clear = Runnable { clearEffects() }

    init {
        setWillNotDraw(false)
        isClickable = false; isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }

    fun setArena(bounds: RectF, boss: RectF) {
        val safeBounds = RectF(bounds).apply { inset(dp(6), dp(6)) }
        if (arena != safeBounds && childCount > 0) clearEffects()
        arena.set(safeBounds)
        character.set(boss)
        // Protect the entire upper half, including horns, heads and breathing-camera movement.
        face.set(boss.left, boss.top, boss.right, boss.top + boss.height() * .5f)
        face.inset(-maxOf(dp(8), boss.width() * .02f), -maxOf(dp(8), boss.height() * .02f))
        clip.reset(); clip.fillType = Path.FillType.EVEN_ODD
        clip.addRect(arena, Path.Direction.CW); clip.addRect(face, Path.Direction.CW)
    }

    fun showHit(hit: BossHit) {
        clearEffects()
        if (arena.isEmpty || !isAttachedToWindow || visibility != VISIBLE) return
        critical = hit.critical
        impact = hit.correct
        val heading = context.getString(when { !hit.correct -> R.string.challenge_hit_miss; hit.critical -> R.string.challenge_hit_critical; else -> R.string.challenge_hit_normal })
        val damage = if (hit.correct) context.getString(R.string.challenge_hit_damage, hit.damage) else context.getString(R.string.challenge_hit_reset)
        val detail = if (hit.critical) context.getString(R.string.challenge_hit_fast) else ""
        val sides = (0..3).shuffled().sortedBy { it == lastSide }
        lastSide = sides.first()
        val compact = when {
            !hit.correct -> heading
            hit.critical -> context.getString(R.string.challenge_hit_compact_critical, hit.damage)
            else -> damage
        }
        val notices = mutableListOf(notice("damage", compact, if (hit.critical || !hit.correct) 0xffa71d2a.toInt() else 0xff12324c.toInt(),
            if (hit.critical) 0xffffce56.toInt() else 0xffa8dfff.toInt(), 0xffffffff.toInt()))
        var announcement = "$heading. $damage. $detail"
        if (hit.correct && hit.combo >= 2) {
            val combo = context.getString(R.string.challenge_hit_combo, hit.combo)
            val bonus = if (hit.bonusDamage > 0) context.getString(R.string.challenge_hit_bonus, hit.bonusDamage)
                else context.getString(R.string.challenge_hit_streak, hit.combo)
            notices += notice("combo", combo, 0xffffc83d.toInt(), 0xffffe6a1.toInt(), 0xff352500.toInt())
            announcement += ". $combo. $bonus"
        }
        placeNotices(notices, sides)
        contentDescription = announcement
        val enabled = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f &&
            (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled())
        if (!enabled) { progress = .35f; invalidate(); postDelayed(clear, 1700); return }
        animation = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1700
            interpolator = LinearInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                val appear = (progress / .14f).coerceIn(0f, 1f)
                val fade = ((1f - progress) / .22f).coerceIn(0f, 1f)
                val pop = if (progress < .18f) .82f + .24f * (progress / .18f) else 1f + .06f * (1f - ((progress - .18f) / .12f).coerceIn(0f, 1f))
                for (index in 0 until childCount) getChildAt(index).apply {
                    alpha = appear * fade
                    scaleX = pop; scaleY = pop
                    translationY = -dp(10) * progress
                }
                invalidate()
            }
            start()
        }
        // Also clear the view after the animator's system-scaled lifetime.
        val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        postDelayed(clear, (1700 * scale).toLong() + 100)
    }

    private fun notice(tagName: String, label: String, fill: Int, border: Int, ink: Int): View {
        val maximum = minOf(dp(160), (arena.width() - dp(28)) / 2f / 1.06f).toInt().coerceAtLeast(1)
        val iconWidth = if (tagName == "combo") dp(18).toInt() else 0
        val text = context.mapText(label, 12f, true, ink).apply {
            setSingleLine(true); ellipsize = TextUtils.TruncateAt.END
            while (paint.measureText(label) > maximum - dp(20) - iconWidth && textSize / resources.displayMetrics.scaledDensity > 10f) {
                textSize = (textSize / resources.displayMetrics.scaledDensity - .5f).coerceAtLeast(10f)
            }
        }
        val card = LinearLayout(context).apply {
            tag = "boss_effect_$tagName"
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            minimumHeight = dp(28).toInt()
            setPadding(dp(10).toInt(), dp(4).toInt(), dp(10).toInt(), dp(4).toInt())
            background = context.mapPanel(fill, 18f, border)
            elevation = dp(2)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            if (iconWidth > 0) addView(MapIcon(context, "bolt", ink), LinearLayout.LayoutParams(dp(14).toInt(), dp(14).toInt()).apply { marginEnd = dp(4).toInt() })
            addView(text, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val width = (text.paint.measureText(label) + dp(20) + iconWidth + 1).toInt().coerceAtMost(maximum)
        card.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        return card
    }

    /** Bounds swept by the complete pop and upward drift, not just a single animation frame. */
    private fun swept(bounds: RectF) = RectF(bounds).apply {
        inset(-bounds.width() * .03f, -bounds.height() * .03f)
        top -= dp(10)
    }

    private fun candidates(card: View, sides: List<Int>): List<RectF> {
        val safe = RectF(arena).apply { inset(dp(6), dp(12)) }
        val width = card.measuredWidth.toFloat()
        val height = card.measuredHeight.toFloat()
        fun position(left: Float, top: Float) = RectF(
            left.coerceIn(safe.left, (safe.right - width).coerceAtLeast(safe.left)),
            top.coerceIn(safe.top, (safe.bottom - height).coerceAtLeast(safe.top)), 0f, 0f
        ).apply { right = this.left + width; bottom = this.top + height }
        val around = sides.map { side ->
            val left = when (side) { 2 -> character.left - width * .4f; 3 -> character.right - width * .6f; else -> character.centerX() - width / 2 }
            val top = when (side) { 0 -> character.top - height - dp(12); 1 -> character.bottom - height; else -> character.centerY() - height / 2 }
            position(left + Random.nextInt(-8, 9) * resources.displayMetrics.density, top)
        }
        val grid = listOf(safe.bottom - height, safe.centerY() - height / 2, safe.top).flatMap { top ->
            listOf(safe.left, safe.right - width, safe.centerX() - width / 2).map { left -> position(left, top) }
        }
        return (around + grid).filter { candidate ->
            val envelope = swept(candidate)
            arena.contains(envelope) && !RectF.intersects(face, envelope)
        }
    }

    private fun placeNotices(notices: List<View>, sides: List<Int>) {
        fun attach(card: View, bounds: RectF) {
            addView(card, LayoutParams(card.measuredWidth, card.measuredHeight).apply { leftMargin = bounds.left.toInt(); topMargin = bounds.top.toInt() })
        }
        if (critical) {
            // Critical damage always ends at the lower right; keep the combo at the opposite edge.
            fun corner(card: View, right: Boolean): RectF {
                val left = if (right) arena.right - dp(6) - card.measuredWidth else arena.left + dp(6)
                val top = arena.bottom - dp(12) - card.measuredHeight
                return RectF(left, top, left + card.measuredWidth, top + card.measuredHeight)
            }
            fun safe(bounds: RectF) = arena.contains(swept(bounds)) && !RectF.intersects(face, swept(bounds))
            val damage = corner(notices.first(), true)
            if (safe(damage)) {
                attach(notices.first(), damage)
                notices.getOrNull(1)?.let { combo ->
                    val bounds = corner(combo, false)
                    if (safe(bounds) && !RectF.intersects(swept(damage), swept(bounds))) attach(combo, bounds)
                }
            }
            return
        }
        val firstCandidates = candidates(notices.first(), sides)
        val secondCandidates = notices.getOrNull(1)?.let { candidates(it, sides.reversed()) }
        for (first in firstCandidates) {
            if (secondCandidates == null) { attach(notices.first(), first); return }
            val second = secondCandidates.firstOrNull {
                val firstEnvelope = swept(first).apply { inset(-dp(3), -dp(3)) }
                !RectF.intersects(firstEnvelope, swept(it))
            }
            if (second != null) { attach(notices[0], first); attach(notices[1], second); return }
        }
        // Never use the head as a fallback in an unusually constrained window.
        firstCandidates.firstOrNull()?.let { attach(notices.first(), it) }
    }

    override fun dispatchDraw(canvas: Canvas) {
        val save = canvas.save()
        canvas.clipRect(arena)
        canvas.clipPath(clip)
        super.dispatchDraw(canvas)
        canvas.restoreToCount(save)
    }

    override fun onDraw(canvas: Canvas) {
        if (childCount == 0 || !impact || progress > .55f) return
        val save = canvas.save(); canvas.clipRect(arena)
        canvas.clipPath(clip)
        sparks.color = if (critical) 0xffffd15c.toInt() else 0xffb0e9ff.toInt()
        sparks.alpha = ((1f - progress / .55f) * 190).toInt().coerceIn(0, 190)
        sparks.strokeWidth = dp(if (critical) 3 else 2); sparks.strokeCap = Paint.Cap.ROUND
        val radius = dp(20) + dp(48) * progress
        repeat(8) { index ->
            val angle = index * PI / 4
            val x = cos(angle).toFloat(); val y = sin(angle).toFloat()
            canvas.drawLine(character.centerX() + x * radius, character.centerY() + y * radius,
                character.centerX() + x * (radius + dp(9)), character.centerY() + y * (radius + dp(9)), sparks)
        }
        canvas.restoreToCount(save)
    }

    fun clearEffects() {
        animation?.cancel(); animation = null
        removeCallbacks(clear); removeAllViews(); contentDescription = null
        progress = 1f; invalidate()
    }

    override fun onDetachedFromWindow() { clearEffects(); super.onDetachedFromWindow() }
    private fun dp(value: Int) = context.mapDp(value.toFloat())
}
