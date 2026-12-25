package devpaul.business.piensarapido.challenge

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import devpaul.business.piensarapido.R

/** The path follows measured node centers, including large-font layouts. */
class ChallengePathLayout(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.design_accent)
        alpha = 90; strokeWidth = 6 * resources.displayMetrics.density
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    init { setWillNotDraw(false) }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        var previousX = 0f; var previousY = 0f; var previousWorld: Any? = null
        for (index in 0 until childCount) {
            val node = getChildAt(index)
            val world = node.tag ?: continue
            val x = (node.left + node.right) / 2f; val y = (node.top + node.bottom) / 2f
            if (world == previousWorld) {
                val path = Path().apply { moveTo(previousX, previousY); cubicTo(previousX, (previousY + y) / 2, x, (previousY + y) / 2, x, y) }
                paint.pathEffect = null
                paint.color = 0xffcceba3.toInt()
                paint.strokeWidth = 18f * resources.displayMetrics.density
                canvas.drawPath(path, paint)
                paint.color = 0xff80b746.toInt()
                paint.strokeWidth /= 6f
                paint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(paint.strokeWidth * 2, paint.strokeWidth * 3), 0f)
                canvas.drawPath(path, paint)
            }
            previousX = x; previousY = y; previousWorld = world
        }
    }
}
