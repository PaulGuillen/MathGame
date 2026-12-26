package devpaul.business.piensarapido.challenge

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.TextView
import android.widget.FrameLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import devpaul.business.piensarapido.R
import kotlin.math.cos
import kotlin.math.sin

internal fun Context.mapDp(value: Float) = value * resources.displayMetrics.density
internal fun Context.mapColor(id: Int) = ContextCompat.getColor(this, id)
internal fun Context.mapPanel(fill: Int, radius: Float = 16f, border: Int? = null) = GradientDrawable().apply {
    setColor(fill); cornerRadius = mapDp(radius)
    if (border != null) setStroke(mapDp(1f).toInt(), border)
}
internal fun Context.mapText(value: String, size: Float = 14f, bold: Boolean = false, tint: Int = mapColor(R.color.challenge_map_ink)) = TextView(this).apply {
    text = value; textSize = size; setTextColor(tint); gravity = Gravity.CENTER
    typeface = ResourcesCompat.getFont(context, if (bold) R.font.challenge_bold else R.font.challenge_body)
    includeFontPadding = false
}

/** Clip in Canvas too, so software rendering and hardware rendering match. */
internal class MapImage(context: Context, private val round: Boolean = true) : AppCompatImageView(context) {
    private val clip = Path()
    private val bounds = RectF()
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        bounds.set(0f, 0f, w.toFloat(), h.toFloat()); clip.reset()
        val radius = if (round) minOf(w, h) / 2f else context.mapDp(16f)
        clip.addRoundRect(bounds, radius, radius, Path.Direction.CW)
    }
    override fun onDraw(canvas: Canvas) { canvas.save(); canvas.clipPath(clip); super.onDraw(canvas); canvas.restore() }
}
internal class MapBannerFrame(context: Context) : FrameLayout(context) {
    private val clip = Path()
    private val bounds = RectF()
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        bounds.set(0f, 0f, w.toFloat(), h.toFloat()); clip.reset()
        clip.addRoundRect(bounds, context.mapDp(16f), context.mapDp(16f), Path.Direction.CW)
    }
    override fun dispatchDraw(canvas: Canvas) { canvas.save(); canvas.clipPath(clip); super.dispatchDraw(canvas); canvas.restore() }
}

/** The same bundled Material Symbols used by Stitch, available fully offline. */
internal class MapIcon(context: Context, private val symbol: String, private val tint: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val glyph = when (symbol) {
        "1" -> '\ue400'; "2" -> '\ue401'; "3" -> '\ue3fb'; "4" -> '\ue3fd'
        "timer" -> '\ue425'; "help" -> '\ue8fd'; "brain" -> '\uea4a'; "lock" -> '\ue899'
        "globe" -> '\ue80b'; "gift" -> '\uef91'; "gem" -> '\uead5'; "bolt" -> '\uea0b'
        "shield" -> '\ue9e0'; "quiz" -> '\uf04c'; "clock" -> '\ue8b5'; "trophy" -> '\ue71a'
        "back" -> '\ue5c4'; "star_outline" -> '\ue838'; "lock_filled" -> '\ue897'
        "heart", "survival" -> '\ue87d'; "heart_outline" -> '\ue87e'; "flame" -> '\uef55'; else -> null
    }
    private val font = ResourcesCompat.getFont(context, if (symbol in listOf("timer", "bolt", "heart", "survival", "flame", "shield", "trophy", "lock_filled")) R.font.challenge_symbols_filled else R.font.challenge_symbols)
    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save(); canvas.scale(width / 24f, height / 24f)
        paint.color = tint; paint.style = Paint.Style.FILL
        if (symbol == "infinity") {
            path.reset(); path.moveTo(12f, 12f)
            path.cubicTo(8f, 7f, 6f, 5f, 3f, 8f); path.cubicTo(-1f, 12f, 2f, 18f, 6f, 16f)
            path.cubicTo(10f, 14f, 14f, 8f, 18f, 8f); path.cubicTo(25f, 8f, 25f, 16f, 20f, 17f)
            path.cubicTo(17f, 18f, 14f, 14f, 12f, 12f)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f; paint.strokeCap = Paint.Cap.ROUND
            canvas.drawPath(path, paint)
        } else if (symbol == "forward") {
            path.reset(); path.moveTo(4f, 12f); path.lineTo(20f, 12f)
            path.moveTo(14f, 6f); path.lineTo(20f, 12f); path.lineTo(14f, 18f)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f
            paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(path, paint)
        } else if (symbol == "star") {
            path.reset()
            for (i in 0..9) {
                val angle = -Math.PI / 2 + i * Math.PI / 5; val radius = if (i % 2 == 0) 11 else 5
                val x = 12 + cos(angle).toFloat() * radius; val y = 12 + sin(angle).toFloat() * radius
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close(); canvas.drawPath(path, paint)
        } else if (glyph != null) {
            paint.typeface = font; paint.textAlign = Paint.Align.CENTER; paint.textSize = 24f
            canvas.drawText(glyph.toString(), 12f, 12f - (paint.ascent() + paint.descent()) / 2f, paint)
        }
        canvas.restore()
    }
}

internal class SprintClockIcon(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hands = Path().apply { moveTo(24f, 16f); lineTo(24f, 26f); lineTo(31f, 29f) }
    private val flash = Path().apply { moveTo(35f, 11f); lineTo(31f, 19f); lineTo(36f, 19f); lineTo(32f, 26f) }
    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    override fun onDraw(canvas: Canvas) {
        canvas.save(); canvas.scale(width / 48f, height / 48f)
        paint.style = Paint.Style.FILL; paint.color = 0xfff8fbec.toInt(); canvas.drawCircle(24f, 26f, 15f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.5f; paint.color = 0xff1e3700.toInt(); canvas.drawCircle(24f, 26f, 15f, paint)
        paint.style = Paint.Style.FILL; canvas.drawRoundRect(20f, 6f, 28f, 10f, 2f, 2f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.strokeCap = Paint.Cap.ROUND; paint.color = 0xff3e6a00.toInt(); canvas.drawPath(hands, paint)
        paint.color = 0xfff59f00.toInt(); paint.strokeWidth = 2.5f; paint.strokeJoin = Paint.Join.ROUND; canvas.drawPath(flash, paint)
        canvas.restore()
    }
}
