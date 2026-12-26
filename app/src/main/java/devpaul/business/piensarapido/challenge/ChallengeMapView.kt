package devpaul.business.piensarapido.challenge

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import devpaul.business.piensarapido.R
import kotlin.math.max

/** Native, accessible controls positioned on the same 390-unit artboard as Stitch. */
class ChallengeMapView(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {
    private data class Placement(val view: View, val x: Float, val top: Float, val width: Float, val height: Float?, val centerY: Boolean = false)
    private data class NodeColors(val fill: Int, val edge: Int, val accent: Int, val icon: Int = Color.WHITE)
    private val placements = mutableListOf<Placement>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val road = Path()
    private val scenery = Path()
    private val dash = DashPathEffect(floatArrayOf(10f, 12f), 0f)
    private var sx = 1f
    private var sy = 1f
    private val topInset = 32f
    private val xs = floatArrayOf(82f, 195f, 322f, 88f, 300f, 195f, 74f, 117f, 289f, 195f)
    private val ys = floatArrayOf(64f, 212f, 360f, 508f, 670f, 834f, 958f, 1155f, 1155f, 1340f)
    private var activeIndex = -1
    private var artboardHeight = 1500f
    private var pulse: ValueAnimator? = null
    private var pulseNode: View? = null
    private var pulseLabel: View? = null
    private var pulseActive = true
    init { setWillNotDraw(false); clipChildren = false; clipToPadding = false }

    fun bind(world: Int, progress: Progress, onLevel: (Level) -> Unit, onChest: (Level) -> Unit) {
        stopPulse(); pulseNode = null; pulseLabel = null
        removeAllViews(); placements.clear(); artboardHeight = 1500f
        val next = Campaign.levels.firstOrNull { progress.missing(it) == null && (progress.best[it.id]?.stars ?: 0) == 0 }
        activeIndex = if (next?.world == world) next.number - 1 else -1
        Campaign.levels.filter { it.world == world }.forEachIndexed { index, level ->
            val stars = progress.best[level.id]?.stars ?: 0
            val blocked = progress.missing(level) != null
            val active = index == activeIndex
            val boss = index == 9
            val radius = if (boss) 48f else if (active) 38f else if (blocked) 30f else 32f
            val title = if (boss) Campaign.worlds[world].boss else if (index == 6) context.getString(R.string.challenge_map_hidden) else names[index]
            val node = Node(context, index, world, stars > 0, blocked, active, radius).apply {
                id = View.generateViewId(); tag = level.id
                contentDescription = "Nivel ${level.number}, $title. " + when { blocked -> "Bloqueado. ${progress.missing(level)}"; stars > 0 -> "Completado, $stars estrellas"; else -> "Disponible. Jugar" }
                isFocusable = true; setOnClickListener { onLevel(level) }
                foreground = context.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackgroundBorderless)).let { a -> a.getDrawable(0).also { a.recycle() } }
            }
            place(node, xs[index], ys[index] - radius - 7, (radius + 7) * 2, (radius + 7) * 2 + 8)
            if (active) pulseNode = node
            val labelTop = ys[index] + radius + if (stars > 0 && !boss) 30 else 10
            if (stars > 0 && !boss) {
                val starStrip = LinearLayout(context).apply {
                    gravity = Gravity.CENTER
                    background = context.mapPanel(context.mapColor(R.color.challenge_map_surface), 20f, context.mapColor(R.color.challenge_map_outline))
                    elevation = context.mapDp(1f); importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                    repeat(3) { i -> addView(MapIcon(context, "star", if (i < stars) 0xfff59f00.toInt() else context.mapColor(R.color.challenge_map_outline)), LinearLayout.LayoutParams(dp(15), dp(15))) }
                }
                place(starStrip, xs[index], ys[index] + radius + 7, 58f, 20f)
            }
            val accent = nodeColors(index).accent
            place(context.mapText(context.getString(R.string.challenge_map_level, index + 1, title), if (boss) 16f else if (active) 14f else 12f, boss || active, if (boss) 0xffc62828.toInt() else if (active) accent else context.mapColor(R.color.challenge_map_ink)).apply {
                setPadding(dp(3), dp(1), dp(3), dp(1))
                background = context.mapPanel(context.mapColor(R.color.challenge_map_paper), 8f)
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, xs[index], labelTop, if (boss || active) 172f else 136f, null)
            if (active) {
                val playLabel = context.mapText(context.getString(R.string.challenge_map_play), 12f, true, Color.WHITE).apply {
                    tag = "challenge_map_play"
                    background = context.mapPanel(accent, 20f)
                    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                place(playLabel, xs[index], ys[index] - radius - 30, 96f, 20f)
                pulseLabel = playLabel
            }
            if (boss) {
                place(context.mapText(context.getString(R.string.challenge_map_boss), 11f, false, Color.WHITE).apply {
                    background = context.mapPanel(0xffc62828.toInt(), 16f, Color.WHITE)
                    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                }, xs[index], ys[index] + radius - 14, 48f, 20f)
            }
        }
        // Keep the encouragement beside Contrarreloj, clear of both chest cards.
        if (activeIndex >= 0) addGuide(113f, ys[4])
        listOf(2, 6).forEach { index ->
            val level = Campaign.levels[world * 10 + index]
            val claimed = level.id in progress.chests
            val chest = LinearLayout(context).apply {
                gravity = Gravity.CENTER; setPadding(dp(5), dp(4), dp(7), dp(4))
                background = context.mapPanel(context.mapColor(R.color.challenge_map_surface), 16f, context.mapColor(R.color.challenge_map_outline))
                elevation = context.mapDp(3f)
                if (index == 2) addView(MapImage(context).apply {
                    setImageResource(R.drawable.challenge_chest); scaleType = ImageView.ScaleType.CENTER_CROP
                    background = context.mapPanel(0xfffaecd7.toInt(), 30f); clipToOutline = true
                }, LinearLayout.LayoutParams(dp(42), dp(42)))
                else addView(MapIcon(context, "gift", 0xff3b5bdb.toInt()), LinearLayout.LayoutParams(dp(22), dp(24)))
                addView(context.mapText(if (claimed) context.getString(R.string.challenge_map_chest_open) else if (index == 6) context.getString(R.string.challenge_map_special_chest) else context.getString(R.string.challenge_map_chest, Progress.chestReward(level.id)), 12f).apply { setPadding(dp(5), 0, 0, 0) })
                contentDescription = if (claimed) "Cofre abierto" else "Cofre de ${Progress.chestReward(level.id)} gemas. " + if ((progress.best[level.id]?.stars ?: 0) > 0) "Reclamar" else "Aprueba el nivel ${level.number} para abrirlo"
                isFocusable = true
                setOnClickListener { onChest(level) }
            }
            place(chest, if (index == 2) 83f else 296f, ys[index] - if (index == 2) 2 else 7, if (index == 2) 112f else 136f, if (index == 2) 56f else 48f)
        }
        val bossLevel = Campaign.levels[world * 10 + 9]
        if ((progress.best[bossLevel.id]?.stars ?: 0) > 0) {
            place(context.mapText(if (bossLevel.id in progress.chests) "Mundo completado · Cofre final abierto" else "Abrir cofre final · 50 gemas", 14f, true).apply {
                background = context.mapPanel(context.mapColor(R.color.challenge_map_surface), 20f, context.mapColor(R.color.challenge_map_outline))
                isFocusable = true; setOnClickListener { onChest(bossLevel) }
            }, 195f, 1440f, 310f, 48f)
        }
        if (world == Campaign.worlds.lastIndex && (progress.best[Campaign.levels.lastIndex]?.stars ?: 0) > 0) {
            place(context.mapText("¡Campaña completada! ${progress.best.values.sumOf { it.stars }}/${Campaign.levels.size * 3} estrellas", 16f, true), 195f, 1510f, 350f, null)
            artboardHeight = 1580f
        }
        requestLayout(); invalidate()
        post { startPulse() }
    }
    fun setPulseActive(active: Boolean) {
        pulseActive = active
        if (active) startPulse() else stopPulse()
    }
    private fun startPulse() {
        if (pulse != null || !pulseActive || !isAttachedToWindow || windowVisibility != VISIBLE || pulseNode == null) return
        if (pulseNode?.width == 0 || pulseNode?.height == 0) return
        if (Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) return
        if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return
        pulseNode?.apply { pivotX = width / 2f; pivotY = (height - context.mapDp(8f)) / 2f }
        pulse = ValueAnimator.ofFloat(1f, 1.055f, 1f, 1.035f, 1f).apply {
            duration = 1500; repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                val scale = it.animatedValue as Float
                pulseNode?.scaleX = scale; pulseNode?.scaleY = scale
                pulseLabel?.scaleX = scale; pulseLabel?.scaleY = scale
            }
            start()
        }
    }
    private fun stopPulse() {
        pulse?.cancel(); pulse = null
        pulseNode?.scaleX = 1f; pulseNode?.scaleY = 1f
        pulseLabel?.scaleX = 1f; pulseLabel?.scaleY = 1f
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); post { startPulse() } }
    override fun onDetachedFromWindow() { stopPulse(); super.onDetachedFromWindow() }
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) startPulse() else stopPulse()
    }
    fun currentTop() = if (activeIndex >= 0) ((ys[activeIndex] + topInset) * sy).toInt() else 0
    private fun addGuide(x: Float, y: Float) {
        val guide = LinearLayout(context).apply {
            tag = "challenge_map_guide"
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(5), dp(5), dp(6), dp(5))
            background = context.mapPanel(context.mapColor(R.color.challenge_map_surface), 16f, 0xff689f38.toInt())
            elevation = context.mapDp(3f); importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(MapImage(context).apply {
                setImageResource(R.drawable.challenge_guide); scaleType = ImageView.ScaleType.CENTER_CROP
                background = context.mapPanel(Color.WHITE, 30f, 0xff8bc34a.toInt()); clipToOutline = true
            }, LinearLayout.LayoutParams(dp(32), dp(32)))
            addView(context.mapText(context.getString(R.string.challenge_map_guide), 11f, true).apply { gravity = Gravity.START; setPadding(dp(5), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        place(guide, x, y, 158f, null, centerY = true)
    }
    private fun place(view: View, x: Float, y: Float, width: Float, height: Float?, centerY: Boolean = false) {
        addView(view); placements += Placement(view, x, y, width, height, centerY)
    }
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        sx = width / 390f; sy = sx * max(1f, resources.configuration.fontScale)
        placements.forEach { p -> p.view.measure(MeasureSpec.makeMeasureSpec((p.width * sx).toInt(), if (p.view is TextView && p.height == null) MeasureSpec.AT_MOST else MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(p.height?.let { (it * sy).toInt() } ?: 0, if (p.height == null) MeasureSpec.UNSPECIFIED else MeasureSpec.EXACTLY)) }
        setMeasuredDimension(width, ((artboardHeight + topInset) * sy).toInt())
    }
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        placements.forEach { p ->
            val centeredX = (p.x * sx - p.view.measuredWidth / 2).toInt()
            val margin = dp(8)
            val x = if (p.view is TextView) centeredX.coerceIn(margin, (width - p.view.measuredWidth - margin).coerceAtLeast(margin)) else centeredX
            val y = ((p.top + topInset) * sy - if (p.centerY) p.view.measuredHeight / 2f else 0f).toInt()
            p.view.layout(x, y, x + p.view.measuredWidth, y + p.view.measuredHeight)
        }
        startPulse()
    }
    override fun onDraw(canvas: Canvas) {
        paint.shader = LinearGradient(0f, 0f, 0f, height.toFloat(), intArrayOf(context.mapColor(R.color.challenge_map_paper), context.mapColor(R.color.challenge_map_middle), context.mapColor(R.color.challenge_map_bottom)), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint); paint.shader = null
        canvas.save(); canvas.scale(sx, sy)
        canvas.translate(0f, topInset)
        road.reset(); road.moveTo(82f, 64f)
        road.cubicTo(82f, 134f, 195f, 142f, 195f, 212f)
        road.cubicTo(195f, 282f, 350f, 290f, 322f, 360f)
        road.cubicTo(322f, 430f, 88f, 438f, 88f, 508f)
        road.cubicTo(88f, 578f, 300f, 586f, 300f, 670f)
        road.cubicTo(300f, 750f, 195f, 754f, 195f, 834f)
        road.cubicTo(195f, 904f, 74f, 888f, 74f, 958f)
        // Leave room for Hidden Number's stars and label before the next animated play pill.
        road.cubicTo(74f, 1108f, 280f, 1110f, 195f, 1280f)
        paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND; paint.strokeWidth = 26f
        paint.color = context.mapColor(R.color.challenge_map_road); canvas.drawPath(road, paint)
        paint.strokeWidth = 6f; paint.color = context.mapColor(R.color.challenge_map_dash); paint.pathEffect = dash; canvas.drawPath(road, paint)
        paint.pathEffect = null; paint.style = Paint.Style.FILL
        // Scenery copied as native vector geometry from the supplied SVG design.
        polygon(canvas, 0xffcce5ac.toInt(), 314f, 78f, 334f, 42f, 354f, 78f)
        polygon(canvas, 0xffb9d69b.toInt(), 336f, 78f, 350f, 52f, 364f, 78f)
        paint.color = 0xffa9c983.toInt(); canvas.drawCircle(322f, 72f, 6f, paint)
        paint.color = 0xff8c765e.toInt(); canvas.drawRoundRect(43f, 245f, 49f, 263f, 2f, 2f, paint)
        polygon(canvas, 0xff80a955.toInt(), 46f, 217f, 28f, 241f, 64f, 241f)
        polygon(canvas, 0xff587f2b.toInt(), 46f, 229f, 30f, 255f, 62f, 255f)
        // Leave the completed Advanced label and its stars clear of the decorative shrub.
        canvas.save(); canvas.translate(0f, 54f)
        paint.color = 0xff8bc34a.toInt(); canvas.drawCircle(336f, 433f, 12f, paint)
        paint.color = 0xff78a84a.toInt(); canvas.drawCircle(352f, 431f, 14f, paint)
        paint.color = 0xfff59f00.toInt(); canvas.drawCircle(338f, 427f, 3f, paint)
        paint.color = 0xffffdad6.toInt(); canvas.drawCircle(354f, 425f, 3f, paint)
        canvas.restore()
        paint.color = 0xffc2d6a4.toInt(); paint.textSize = 20f; paint.typeface = ResourcesCompat.getFont(context, R.font.challenge_bold)
        canvas.drawText("12", 31f, 562f, paint); paint.textSize = 17f; canvas.drawText("+", 331f, 129f, paint); canvas.drawText("=", 346f, 1305f, paint)
        canvas.restore()
    }
    private fun polygon(canvas: Canvas, color: Int, vararg points: Float) {
        scenery.reset(); scenery.moveTo(points[0], points[1]); var i = 2
        while (i < points.size) { scenery.lineTo(points[i], points[i + 1]); i += 2 }
        scenery.close(); paint.color = color; canvas.drawPath(scenery, paint)
    }
    private fun dp(value: Int) = context.mapDp(value.toFloat()).toInt()
    private class Node(context: Context, index: Int, world: Int, completed: Boolean, blocked: Boolean, active: Boolean, private val radius: Float) : FrameLayout(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val boss = index == 9
        private val colors = nodeColors(index)
        private val fill = when { boss -> 0xffc62828.toInt(); blocked -> context.mapColor(R.color.challenge_map_locked); completed && index < 4 -> 0xff1b6e2d.toInt(); else -> colors.fill }
        private val edge = when { boss -> 0xff93000a.toInt(); blocked -> context.mapColor(R.color.challenge_map_lock_edge); completed && index < 4 -> 0xff0b3b16.toInt(); else -> colors.edge }
        private val highlighted = active || boss
        private val symbolSize = if (boss) 84f else if (active) 26f else 22f
        init {
            setWillNotDraw(false); setLayerType(LAYER_TYPE_SOFTWARE, null)
            if (boss) addView(MapImage(context).apply {
                setImageResource(if (world == 0) R.drawable.challenge_sumatron else QuestArt.enemy(world, false))
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = context.mapPanel(Color.WHITE, 100f, Color.WHITE); clipToOutline = true
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LayoutParams(dp(96), dp(96), Gravity.CENTER).apply { bottomMargin = dp(8) })
            else {
                val symbol = if (blocked) "lock" else when (index) { in 0..3 -> (index + 1).toString(); 4 -> "timer"; 5 -> "brain"; 6 -> "help"; 7 -> "survival"; else -> "bolt" }
                addView(MapIcon(context, symbol, if (blocked) context.mapColor(R.color.challenge_map_ink) else if (active && index < 4) 0xff1e3700.toInt() else colors.icon), LayoutParams(dp(if (active) 38 else 30), dp(if (active) 38 else 30), Gravity.CENTER).apply { bottomMargin = dp(8) })
            }
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            descendantFocusability = FOCUS_BLOCK_DESCENDANTS
        }
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val side = (MeasureSpec.getSize(widthMeasureSpec) * symbolSize / ((radius + 7) * 2)).toInt()
            val child = getChildAt(0)
            val params = child.layoutParams as LayoutParams
            if (params.width != side || params.height != side) child.layoutParams = params.apply { width = side; height = side }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
        override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
            val child = getChildAt(0)
            val x = (width - child.measuredWidth) / 2
            val y = ((height - context.mapDp(8f) - child.measuredHeight) / 2f).toInt()
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
        }
        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f; val cy = (height - context.mapDp(8f)) / 2f
            val r = (width / 2f) * radius / (radius + 7)
            paint.style = Paint.Style.FILL
            if (highlighted) { paint.color = (fill and 0x00ffffff) or 0x44000000; canvas.drawCircle(cx, cy, r + context.mapDp(6f), paint) }
            paint.color = edge; paint.setShadowLayer(context.mapDp(7f), 0f, context.mapDp(5f), 0x331b6e2d)
            canvas.drawCircle(cx, cy + context.mapDp(7f), r, paint); paint.clearShadowLayer()
            paint.color = fill; canvas.drawCircle(cx, cy, r, paint)
            paint.color = 0x55ffffff; paint.style = Paint.Style.STROKE; paint.strokeWidth = context.mapDp(3f)
            canvas.drawArc(cx - r + 1, cy - r + 1, cx + r - 1, cy + r - 1, 185f, 170f, false, paint)
            if (boss) { paint.color = Color.WHITE; paint.strokeWidth = context.mapDp(2f); canvas.drawCircle(cx, cy, r - context.mapDp(6f), paint) }
        }
        private fun dp(value: Int) = context.mapDp(value.toFloat()).toInt()
    }
    companion object {
        private val names = listOf("Principiante", "Intermedio", "Avanzado", "Experto", "Contrarreloj", "Memoria", "Número oculto", "Supervivencia", "Frenesí")
        private fun nodeColors(index: Int) = when (index) {
            4 -> NodeColors(0xfffacc15.toInt(), 0xffca8a04.toInt(), 0xff854d0e.toInt(), 0xff422006.toInt())
            5 -> NodeColors(0xff3b5bdb.toInt(), 0xff2740a8.toInt(), 0xff2740a8.toInt())
            6 -> NodeColors(0xff6741d9.toInt(), 0xff4a2ba8.toInt(), 0xff4a2ba8.toInt())
            7 -> NodeColors(0xff7dd3fc.toInt(), 0xff0284c7.toInt(), 0xff075985.toInt(), 0xff0c4a6e.toInt())
            8 -> NodeColors(0xffef4444.toInt(), 0xffb91c1c.toInt(), 0xff991b1b.toInt())
            else -> NodeColors(0xff8bc34a.toInt(), 0xff689f38.toInt(), 0xff3e6a00.toInt())
        }
    }
}
