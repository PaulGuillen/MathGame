package devpaul.business.piensarapido.challenge

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.core.content.res.ResourcesCompat
import devpaul.business.piensarapido.R
import java.text.NumberFormat

class ChallengeMapHeader(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    init { orientation = VERTICAL }
    fun bind(world: Int, progress: Progress, changeWorld: () -> Unit) {
        removeAllViews()
        setPadding(dp(16), dp(8), dp(16), dp(8))
        setBackgroundColor(context.mapColor(R.color.challenge_map_paper))
        val green = 0xff3e6a00.toInt()
        val resourcesRow = LinearLayout(context)
        val format = NumberFormat.getIntegerInstance()
        listOf(
            Triple("heart", "3/3", "Tres corazones por intento de jefe"),
            Triple("flame", format.format(progress.best.values.sumOf { it.stars }), "Estrellas totales"),
            Triple("gem", format.format(progress.gems), "Gemas"),
            Triple("bolt", format.format(progress.xp), "Puntos de experiencia")
        ).forEachIndexed { index, (symbol, value, description) ->
            val pill = LinearLayout(context).apply {
                gravity = Gravity.CENTER
                background = context.mapPanel(context.mapColor(if (index == 3) R.color.challenge_map_road else R.color.challenge_map_surface), 30f, context.mapColor(R.color.challenge_map_outline))
                elevation = context.mapDp(1f)
                contentDescription = "$description: $value"
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
                addView(MapIcon(context, symbol, listOf(0xffc62828.toInt(), 0xffb26a00.toInt(), 0xff0277bd.toInt(), green)[index]), LayoutParams(dp(17), dp(17)))
                addView(context.mapText(value, 12f, true).apply { setPadding(dp(4), 0, 0, 0); importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO })
            }
            resourcesRow.addView(pill, LayoutParams(0, dp(40), 1f).apply { if (index > 0) marginStart = dp(4) })
        }
        addView(resourcesRow, LayoutParams(-1, -2))
        val count = progress.best.count { it.key / 10 == world && it.value.stars > 0 }
        val banner = MapBannerFrame(context).apply {
            id = R.id.challenge_world_banner
            background = context.mapPanel(green, 16f, 0xff689f38.toInt()); clipToOutline = true
            addView(ImageView(context).apply {
                setImageResource(if (world == 0) R.drawable.challenge_valley else QuestArt.worlds[world])
                scaleType = ImageView.ScaleType.CENTER_CROP; alpha = .4f; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(-1, -1))
            addView(View(context).apply { setBackgroundColor(0xb33e6a00.toInt()) }, FrameLayout.LayoutParams(-1, -1))
            val textColumn = LinearLayout(context).apply {
                orientation = VERTICAL; setPadding(dp(14), dp(14), 0, dp(14))
                val eyebrow = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
                eyebrow.addView(context.mapText(context.getString(R.string.challenge_world_number, world + 1), 11f, true, 0xff1e3700.toInt()).apply {
                    background = context.mapPanel(0xff8bc34a.toInt(), 20f)
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                })
                eyebrow.addView(context.mapText(resources.getStringArray(R.array.challenge_world_mottos)[world], 10f, true, Color.WHITE).apply {
                    gravity = Gravity.START; setPadding(dp(4), 0, 0, 0); maxLines = 2
                }, LayoutParams(0, -2, 1f))
                addView(eyebrow)
                addView(context.mapText(Campaign.worlds[world].name, 18f, true, Color.WHITE).apply {
                    typeface = ResourcesCompat.getFont(context, R.font.challenge_title); gravity = Gravity.START
                }, LayoutParams(-1, -2).apply { topMargin = dp(4) })
                val stats = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
                stats.addView(context.mapText(context.getString(R.string.challenge_world_levels, count), 11f, true, Color.WHITE))
                stats.addView(MapIcon(context, "star", 0xfff59f00.toInt()), LayoutParams(dp(14), dp(14)).apply { marginStart = dp(10); marginEnd = dp(3) })
                stats.addView(context.mapText(context.getString(R.string.challenge_world_stars, progress.worldStars(world)), 11f, true, Color.WHITE))
                addView(stats, LayoutParams(-1, -2).apply { topMargin = dp(5) })
                addView(ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 10; setProgress(count); progressTintList = ColorStateList.valueOf(0xff8bc34a.toInt())
                    progressBackgroundTintList = ColorStateList.valueOf(0x66ffffff)
                    contentDescription = context.getString(R.string.challenge_world_levels, count)
                }, LayoutParams(-1, dp(8)).apply { topMargin = dp(5) })
            }
            addView(textColumn, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL).apply { marginEnd = dp(96) })
            val change = LinearLayout(context).apply {
                orientation = VERTICAL; gravity = Gravity.CENTER
                background = context.mapPanel(Color.WHITE, 26f); elevation = context.mapDp(3f)
                addView(MapIcon(context, "globe", green), LayoutParams(dp(17), dp(17)))
                addView(context.mapText(context.getString(R.string.challenge_change_world), 12f, true, green))
                contentDescription = "Cambiar mundo. Mundo actual: ${Campaign.worlds[world].name}"
                isFocusable = true; setOnClickListener { changeWorld() }
            }
            addView(change, FrameLayout.LayoutParams(dp(72), dp(52), Gravity.END or Gravity.CENTER_VERTICAL).apply { marginEnd = dp(14) })
        }
        addView(banner, LayoutParams(-1, -2).apply { topMargin = dp(8); height = dp((116 * resources.configuration.fontScale.coerceAtLeast(1f)).toInt()) })
    }
    private fun dp(value: Int) = context.mapDp(value.toFloat()).toInt()
}
