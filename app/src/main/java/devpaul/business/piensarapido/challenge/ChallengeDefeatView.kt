package devpaul.business.piensarapido.challenge

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import com.google.android.material.button.MaterialButton
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.shell.ChallengeFragment

/** Full-page retry result, using the same native surfaces and typography as victory. */
class ChallengeDefeatView(context: Context, attrs: AttributeSet? = null) : ScrollView(context, attrs) {
    private var boundState: RoundState? = null
    private var boundError: String? = null

    init {
        isFillViewport = true; isVerticalScrollBarEnabled = false
        setBackgroundColor(context.mapColor(R.color.challenge_map_paper))
    }

    fun clearResult() { boundState = null; scrollTo(0, 0) }

    fun bind(state: RoundState, saveError: String?, retry: () -> Unit, map: () -> Unit, review: () -> Unit) {
        val stable = state.copy(paused = false)
        if (boundState == stable && boundError == saveError) return
        boundState = stable; boundError = saveError
        removeAllViews()
        val surface = context.mapColor(R.color.challenge_map_surface)
        val outline = context.mapColor(R.color.challenge_map_outline)
        val muted = context.mapColor(R.color.challenge_sheet_muted)
        val level = state.level
        val label = if (level.mode == Mode.BOSS) context.getString(R.string.challenge_defeat_boss, Campaign.worlds[level.world].boss)
            else context.getString(R.string.challenge_defeat_level, level.number, ChallengeFragment.names[level.number - 1])
        val body = LinearLayout(context).apply {
            id = R.id.challenge_defeat_content; orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        addView(body, LayoutParams(-1, -2))
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(context.mapText(label, 12f, true).apply {
            background = context.mapPanel(context.mapColor(R.color.challenge_map_road), 24f)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(context.mapText("×", 27f).apply {
            id = R.id.challenge_defeat_close; contentDescription = context.getString(R.string.challenge_defeat_map)
            background = context.mapPanel(surface, 28f, outline); isFocusable = true
            setOnClickListener { map() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(12) })
        body.addView(header, LinearLayout.LayoutParams(-1, -2))
        body.addView(Space(context), LinearLayout.LayoutParams(1, 0, 1f).apply { topMargin = dp(20) })
        body.addView(FrameLayout(context).apply {
            background = context.mapPanel(0xffffdad6.toInt(), 64f)
            addView(MapIcon(context, "heart_outline", 0xffa12828.toInt()), FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER))
        }, LinearLayout.LayoutParams(dp(112), dp(112)))
        body.addView(context.mapText(context.getString(R.string.challenge_defeat_title), 24f, true).apply {
            id = R.id.challenge_defeat_title; typeface = ResourcesCompat.getFont(context, R.font.challenge_title)
            ViewCompat.setAccessibilityHeading(this, true)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })
        val reason = when {
            state.hearts == 0 -> R.string.challenge_defeat_lives
            level.globalTimer && state.remaining == 0L -> R.string.challenge_defeat_time
            else -> R.string.challenge_defeat_accuracy
        }
        body.addView(context.mapText(context.getString(reason), 14f, tint = muted).apply {
            id = R.id.challenge_defeat_reason; setLineSpacing(context.mapDp(2f), 1f)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val stats = LinearLayout(context)
        listOf(Triple(state.correct, R.string.challenge_defeat_correct, R.id.challenge_defeat_correct),
            Triple(state.errors.size, R.string.challenge_defeat_errors, R.id.challenge_defeat_errors),
            Triple(state.score, R.string.challenge_defeat_score, R.id.challenge_defeat_score)).forEachIndexed { index, (value, title, viewId) ->
            stats.addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = context.mapPanel(surface, 20f, outline)
                setPadding(dp(6), dp(16), dp(6), dp(16))
                addView(context.mapText(value.toString(), 22f, true).apply { id = viewId })
                addView(context.mapText(context.getString(title), 12f, tint = muted), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
            }, LinearLayout.LayoutParams(0, -1, 1f).apply { if (index > 0) marginStart = dp(8) })
        }
        body.addView(stats, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        body.addView(context.mapText(context.getString(R.string.challenge_defeat_summary, state.bestCombo, state.elapsed / 1000), 12f, tint = muted), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        body.addView(context.mapText(saveError ?: context.getString(R.string.challenge_defeat_saved), 13f, tint = muted).apply {
            id = R.id.challenge_defeat_note
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        body.addView(Space(context), LinearLayout.LayoutParams(1, 0, 1f).apply { topMargin = dp(24) })
        fun button(title: Int, primary: Boolean) = MaterialButton(context).apply {
            text = context.getString(title); isAllCaps = false; textSize = 15f
            typeface = ResourcesCompat.getFont(context, R.font.challenge_bold)
            cornerRadius = dp(28); insetTop = 0; insetBottom = 0; minHeight = dp(56)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            elevation = 0f; translationZ = 0f; stateListAnimator = null
            backgroundTintList = ColorStateList.valueOf(if (primary) QuestArt.green else surface)
            setTextColor(if (primary) Color.WHITE else context.mapColor(R.color.challenge_map_ink))
            if (!primary) { strokeWidth = dp(1); strokeColor = ColorStateList.valueOf(outline) }
        }
        body.addView(button(R.string.challenge_defeat_retry, true).apply {
            id = R.id.challenge_defeat_retry; isEnabled = saveError == null; setOnClickListener { retry() }
        }, LinearLayout.LayoutParams(-1, -2))
        body.addView(button(R.string.challenge_defeat_map, false).apply {
            id = R.id.challenge_defeat_map; setOnClickListener { map() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        if (state.errors.isNotEmpty()) body.addView(context.mapText(context.getString(R.string.challenge_defeat_review), 13f, true, context.mapColor(R.color.design_accent)).apply {
            id = R.id.challenge_defeat_review; minimumHeight = dp(48); isFocusable = true; setOnClickListener { review() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
    }

    private fun dp(value: Int) = context.mapDp(value.toFloat()).toInt()
}
