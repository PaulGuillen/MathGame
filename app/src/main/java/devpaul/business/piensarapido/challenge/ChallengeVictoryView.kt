package devpaul.business.piensarapido.challenge

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.shell.ChallengeFragment
import java.util.Locale

/** Celebration of actual earned stars and XP; pending chests are never credited here. */
class ChallengeVictoryView(context: Context, attrs: AttributeSet? = null) : ScrollView(context, attrs) {
    private var boundState: RoundState? = null
    private var boundProgress: Progress? = null
    private var boundXp = -1
    private var boundRecord = -1
    private var boundError: String? = null
    private val ink get() = context.mapColor(R.color.challenge_map_ink)
    private val muted get() = context.mapColor(R.color.challenge_sheet_muted)
    private val surface get() = context.mapColor(R.color.challenge_map_surface)
    private val outline get() = context.mapColor(R.color.challenge_map_outline)
    private val green get() = context.mapColor(R.color.design_accent)

    init { isFillViewport = true; isVerticalScrollBarEnabled = false; setBackgroundColor(context.mapColor(R.color.challenge_map_paper)) }

    fun bind(state: RoundState, progress: Progress, xp: Int, record: Int, saveError: String?,
             next: () -> Unit, map: () -> Unit, retry: () -> Unit, review: () -> Unit) {
        val stable = state.copy(paused = false)
        if (boundState == stable && boundProgress == progress && boundXp == xp && boundRecord == record && boundError == saveError) return
        boundState = stable; boundProgress = progress; boundXp = xp; boundRecord = record; boundError = saveError
        removeAllViews()
        val level = state.level
        val world = Campaign.worlds[level.world]
        val boss = state.won
        val chestOpen = level.id in progress.chests
        val gems = if (!chestOpen && saveError == null) Progress.chestReward(level.id) else 0
        val following = Campaign.levels.getOrNull(level.id + 1)
        val canContinue = saveError == null && following != null && progress.missing(following) == null
        val body = column().apply { setPadding(dp(16), dp(16), dp(16), dp(24)) }
        addView(body, LayoutParams(-1, -2))

        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        val badge = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL; background = context.mapPanel(context.mapColor(R.color.challenge_map_road), 24f)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            addView(MapIcon(context, "trophy", ink), LinearLayout.LayoutParams(dp(16), dp(16)))
            addView(text(context.getString(if (boss) R.string.challenge_victory_world else R.string.challenge_victory_level,
                if (boss) level.world + 1 else level.number), 12f, true).apply { id = R.id.victory_badge; setPadding(dp(5), 0, 0, 0) })
        }
        header.addView(badge, LinearLayout.LayoutParams(-2, -2))
        header.addView(Space(context), LinearLayout.LayoutParams(0, dp(1), 1f))
        header.addView(text("×", 27f).apply {
            id = R.id.victory_close
            background = context.mapPanel(surface, 28f, outline); elevation = context.mapDp(1f)
            contentDescription = context.getString(R.string.challenge_victory_close)
            isFocusable = true; setOnClickListener { map() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        body.addView(header)
        spacer(body)

        val hero = column().apply { gravity = Gravity.CENTER_HORIZONTAL }
        hero.addView(FrameLayout(context).apply {
            background = context.mapPanel(0xfff59f00.toInt(), 24f); elevation = context.mapDp(4f)
            clipToOutline = true
            addView(MapImage(context, false).apply {
                setImageResource(R.drawable.challenge_result_victory); scaleType = ImageView.ScaleType.CENTER_CROP
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
        }, LinearLayout.LayoutParams(dp(176), dp(176)))
        hero.addView(LinearLayout(context).apply {
            id = R.id.victory_stars; gravity = Gravity.CENTER
            background = context.mapPanel(surface, 28f, outline); elevation = context.mapDp(1f)
            setPadding(dp(16), dp(4), dp(16), dp(4))
            contentDescription = context.getString(R.string.challenge_victory_stars, state.stars)
            repeat(3) { index ->
                val size = if (index == 1) 32 else 28
                addView(MapIcon(context, if (index < state.stars) "star" else "star_outline",
                    if (index < state.stars) 0xfff59f00.toInt() else outline), LinearLayout.LayoutParams(dp(size), dp(size)).apply { if (index > 0) marginStart = dp(4) })
            }
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(10) })
        hero.addView(text(context.getString(if (boss) R.string.challenge_victory_boss else R.string.challenge_victory_passed,
            if (boss) world.boss else level.number), 20f, true).apply {
            id = R.id.victory_title; typeface = ResourcesCompat.getFont(context, R.font.challenge_title)
            ViewCompat.setAccessibilityHeading(this, true)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val description = when {
            boss && level.world == Campaign.worlds.lastIndex -> context.getString(R.string.challenge_victory_campaign_description)
            boss -> context.getString(R.string.challenge_victory_world_description, world.name)
            else -> context.getString(R.string.challenge_victory_level_description, ChallengeFragment.names[level.number - 1], world.name)
        }
        hero.addView(text(description, 14f, tint = muted), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        body.addView(hero)
        spacer(body)

        val rewards = column()
        val tiles = LinearLayout(context)
        tiles.addView(reward("bolt", context.getString(R.string.challenge_victory_xp, xp),
            context.getString(R.string.challenge_victory_experience), green, 0xff689f38.toInt(), R.id.victory_xp), LinearLayout.LayoutParams(0, -1, 1f))
        tiles.addView(reward("gem", if (gems > 0) "+$gems" else "0",
            context.getString(if (gems > 0) R.string.challenge_victory_gems else R.string.challenge_victory_no_gems),
            0xff3b5bdb.toInt(), 0xff2740a8.toInt(), R.id.victory_gems), LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(8) })
        val chest = when {
            chestOpen -> R.string.challenge_victory_chest_open
            gems == 0 -> R.string.challenge_victory_no_chest
            boss -> R.string.challenge_victory_final_chest
            level.number == 7 -> R.string.challenge_victory_special_chest
            else -> R.string.challenge_victory_regular_chest
        }
        tiles.addView(reward("gift", context.getString(chest), context.getString(R.string.challenge_victory_chest),
            0xffb26a00.toInt(), 0xffc27b00.toInt(), R.id.victory_chest), LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(8) })
        rewards.addView(tiles)
        if (gems > 0) rewards.addView(text(context.getString(R.string.challenge_victory_pending, gems), 12f, tint = muted).apply {
            id = R.id.victory_pending
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val attempts = state.correct + state.errors.size
        val accuracy = if (attempts == 0) 0 else state.correct * 100 / attempts
        val seconds = state.elapsed / 1000
        val time = String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60)
        val stats = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), dp(12), dp(8), dp(12))
            background = context.mapPanel(context.mapColor(R.color.challenge_sheet_low), 16f, outline)
        }
        listOf(Triple("$accuracy%", R.string.challenge_victory_accuracy, R.id.victory_accuracy),
            Triple(time, R.string.challenge_victory_time, R.id.victory_time),
            Triple("×${state.bestCombo}", R.string.challenge_victory_streak, R.id.victory_streak)).forEachIndexed { index, (value, label, id) ->
            if (index > 0) stats.addView(View(context).apply { setBackgroundColor(outline) }, LinearLayout.LayoutParams(dp(1), dp(36)))
            stats.addView(column().apply {
                addView(text(value, 18f, true).apply { this.id = id }, LinearLayout.LayoutParams(-1, -2))
                addView(text(context.getString(label), 12f, tint = muted), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        rewards.addView(stats, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        rewards.addView(text(context.getString(R.string.challenge_victory_score, state.score, record), 12f, tint = muted),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        if (saveError != null) rewards.addView(text(saveError, 12f, tint = 0xffba1a1a.toInt()))
        body.addView(rewards)
        spacer(body)

        val actions = column()
        val primaryLabel = when {
            saveError != null -> context.getString(R.string.challenge_victory_saving)
            canContinue && boss -> context.getString(R.string.challenge_victory_explore, level.world + 2)
            canContinue -> context.getString(R.string.challenge_victory_next)
            else -> context.getString(R.string.challenge_victory_map)
        }
        actions.addView(LinearLayout(context).apply {
            id = R.id.victory_primary; gravity = Gravity.CENTER
            background = context.gameSurface(QuestArt.green, 0xff294d00.toInt(), 28f)
            setPadding(dp(12), 0, dp(12), dp(5)); minimumHeight = dp(56)
            isEnabled = saveError == null; alpha = if (isEnabled) 1f else .6f
            isFocusable = true; contentDescription = primaryLabel
            addView(text(primaryLabel, 16f, true, Color.WHITE))
            if (canContinue) addView(MapIcon(context, "forward", Color.WHITE), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(8) })
            setOnClickListener { if (canContinue) next() else map() }
        }, LinearLayout.LayoutParams(-1, -2))
        actions.addView(text(context.getString(if (canContinue) R.string.challenge_victory_map else R.string.challenge_victory_retry), 16f).apply {
            id = R.id.victory_map; minimumHeight = dp(48); setPadding(dp(12), dp(8), dp(12), dp(8))
            background = context.mapPanel(context.mapColor(R.color.challenge_sheet_low), 28f, outline)
            isFocusable = true; setOnClickListener { if (canContinue) map() else retry() }
            isEnabled = canContinue || saveError == null
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        if (canContinue || state.errors.isNotEmpty()) actions.addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER
            if (canContinue) addView(link(R.id.victory_retry, R.string.challenge_victory_retry, saveError == null, retry), LinearLayout.LayoutParams(0, -2, 1f))
            if (state.errors.isNotEmpty()) addView(link(R.id.victory_review, R.string.challenge_victory_review, true, review), LinearLayout.LayoutParams(0, -2, 1f))
        }, LinearLayout.LayoutParams(-1, -2))
        body.addView(actions)
    }

    private fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private fun spacer(parent: LinearLayout) = parent.addView(Space(context).apply { minimumHeight = dp(16) }, LinearLayout.LayoutParams(-1, 0, 1f))
    private fun text(value: String, size: Float, bold: Boolean = false, tint: Int = ink) = context.mapText(value, size, bold, tint)
    private fun dp(value: Int) = context.mapDp(value.toFloat()).toInt()
    private fun link(id: Int, label: Int, enabled: Boolean, action: () -> Unit) = text(context.getString(label), 13f, true, green).apply {
        this.id = id; minimumHeight = dp(48); isFocusable = true; isEnabled = enabled
        setOnClickListener { action() }
    }
    private fun reward(icon: String, value: String, label: String, tint: Int, edge: Int, id: Int) = column().apply {
        gravity = Gravity.CENTER; minimumHeight = dp(92); setPadding(dp(6), dp(8), dp(6), dp(13))
        background = context.gameSurface(surface, edge, 16f).apply { setLayerInset(1, dp(1), dp(1), dp(1), dp(5)) }
        addView(MapIcon(context, icon, tint), LinearLayout.LayoutParams(dp(24), dp(24)))
        addView(text(value, 16f, true, tint).apply { this.id = id }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        addView(text(label, 12f, tint = muted), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
    }
}
