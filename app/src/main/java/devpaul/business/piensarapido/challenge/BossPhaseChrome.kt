package devpaul.business.piensarapido.challenge

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import devpaul.business.piensarapido.R

internal data class BossPhasePalette(val accent: Int, val emphasis: Int, val action: Int, val surface: Int, val soft: Int, val track: Int, val combo: Int)

/** Colors the battle chrome without changing numeric text, answer tiles, sizes, or placement. */
internal class BossPhaseChrome(private val root: View) {
    private val context = root.context
    private var currentWorld = -2
    private var palette: BossPhasePalette? = null

    fun apply(world: Int?): BossPhasePalette? {
        val key = world ?: -1
        if (key == currentWorld) return palette
        currentWorld = key
        val base = context.mapColor(R.color.challenge_map_surface)
        val outline = context.mapColor(R.color.challenge_map_outline)
        val theme = world?.let {
            val accent = BossArt.healthColor(it, true)
            val action = blend(accent, Color.BLACK, .48f)
            val emphasis = if (ColorUtils.calculateLuminance(base) < .5) blend(accent, Color.WHITE, .6f) else action
            BossPhasePalette(accent, emphasis, action,
                blend(accent, base, .91f), blend(accent, base, .79f),
                blend(accent, base, .86f), blend(accent, Color.WHITE, .76f))
        }
        palette = theme
        root.findViewById<View>(R.id.quest_banner).background = if (theme == null) AppCompatResources.getDrawable(context, R.drawable.challenge_game_surface)
            else GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(base, theme.surface, theme.soft)).apply {
                cornerRadius = context.mapDp(16f)
                setStroke(context.mapDp(2f).toInt(), theme.accent)
            }
        root.findViewById<TextView>(R.id.challenge_back).apply {
            background = if (theme == null) AppCompatResources.getDrawable(context, R.drawable.challenge_game_pill)
                else context.mapPanel(theme.surface, 28f, theme.accent)
            setTextColor(theme?.emphasis ?: context.mapColor(R.color.challenge_map_ink))
        }
        root.findViewById<View>(R.id.quest_combo).background = context.gameSurface(theme?.combo ?: 0xfff59f00.toInt(), theme?.accent ?: 0xffc27b00.toInt(), 24f)
        root.findViewById<FrameLayout>(R.id.quest_combo_icon).apply {
            removeAllViews()
            addView(MapIcon(context, "flame", theme?.action ?: 0xff191d14.toInt()), FrameLayout.LayoutParams(-1, -1))
        }
        root.findViewById<MaterialCardView>(R.id.quest_question_card).apply {
            setCardBackgroundColor(theme?.surface ?: base)
            strokeColor = theme?.accent ?: outline
        }
        root.findViewById<TextView>(R.id.quest_timer_label).setTextColor(theme?.emphasis ?: context.mapColor(R.color.challenge_sheet_muted))
        root.findViewById<View>(R.id.challenge_feedback).background = theme?.let { context.mapPanel(it.surface, 16f, it.accent) }
        listOf(R.id.challenge_next, R.id.challenge_retry, R.id.challenge_continue, R.id.challenge_practice).forEach { id ->
            root.findViewById<MaterialButton>(id).apply {
                backgroundTintList = ColorStateList.valueOf(theme?.action ?: QuestArt.green)
                strokeWidth = if (theme == null) 0 else context.mapDp(1f).toInt()
                strokeColor = ColorStateList.valueOf(theme?.accent ?: Color.TRANSPARENT)
            }
        }
        return theme
    }

    private fun blend(first: Int, second: Int, ratio: Float) = ColorUtils.setAlphaComponent(ColorUtils.blendARGB(first, second, ratio), 255)
}
