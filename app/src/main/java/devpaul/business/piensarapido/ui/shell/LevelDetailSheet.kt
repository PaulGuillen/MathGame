package devpaul.business.piensarapido.ui.shell

import android.content.DialogInterface
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.Level
import devpaul.business.piensarapido.challenge.mapColor
import devpaul.business.piensarapido.challenge.MapIcon
import devpaul.business.piensarapido.challenge.MapImage
import devpaul.business.piensarapido.challenge.mapPanel
import devpaul.business.piensarapido.challenge.mapText
import devpaul.business.piensarapido.challenge.Progress
import devpaul.business.piensarapido.challenge.QuestArt
import devpaul.business.piensarapido.challenge.SprintClockIcon
import devpaul.business.piensarapido.R

/** Shared Stitch detail sheet for available and blocked levels; rewards require a finished round. */
class LevelDetailSheet : BottomSheetDialogFragment() {
    private val green = 0xff3e6a00.toInt()
    private val red = 0xffc62828.toInt()
    private val blue = 0xff3b5bdb.toInt()
    private val ink get() = requireContext().mapColor(R.color.challenge_map_ink)
    private val muted get() = requireContext().mapColor(R.color.challenge_sheet_muted)
    private val surface get() = requireContext().mapColor(R.color.challenge_map_surface)
    private val low get() = requireContext().mapColor(R.color.challenge_sheet_low)
    private val outline get() = requireContext().mapColor(R.color.challenge_map_outline)

    override fun getTheme() = R.style.ChallengeLockedDialog
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val level = Campaign.levels[requireArguments().getInt("level")]
        val identity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val progress = ChallengeStore(requireContext(), identity).load()
        val locked = progress.missing(level) != null
        val stars = progress.best[level.id]?.stars ?: 0
        val root = column().apply {
            id = R.id.locked_level_sheet
            setPadding(dp(16), dp(8), dp(16), dp(24))
            background = GradientDrawable().apply {
                setColor(surface)
                cornerRadii = floatArrayOf(dp(24).toFloat(), dp(24).toFloat(), dp(24).toFloat(), dp(24).toFloat(), 0f, 0f, 0f, 0f)
            }
        }
        root.addView(View(requireContext()).apply {
            background = requireContext().mapPanel(outline, 8f)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(48), dp(6)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(16) })
        val body = column()
        root.addView(ScrollView(requireContext()).apply {
            isFillViewport = false; isVerticalScrollBarEnabled = false; addView(body)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        add(body, header(level, locked))
        val description = if (!locked && level.number == 5) getString(R.string.challenge_detail_sprint, resources.getStringArray(R.array.challenge_operation_nouns)[level.world]) else ChallengeFragment.objectives[level.number - 1].substringBefore(" Las estrellas equivalen")
            .replace("1000", level.maxHp.toString()).replace("60 de daño", "${level.hit} de daño")
            .replace("100 antes", "${level.critical} antes")
        add(body, text(description, 14f, tint = muted).apply { setLineSpacing(dp(3).toFloat(), 1f) }, 16)
        if (!locked && level.number != 8 && level.number != 10) add(body, text(getString(R.string.challenge_detail_lives), 12f, tint = muted), 8)
        add(body, indicators(level, progress), 16)
        add(body, starObjectives(level, stars), 16)
        add(body, rewards(level, progress, stars), 16)
        if (locked) add(body, requirement(level, progress), 16)
        if (!locked) add(root, MaterialButton(requireContext()).apply {
            id = R.id.level_detail_start
            text = getString(if (stars > 0) R.string.challenge_detail_retry else R.string.challenge_detail_start)
            isAllCaps = false; textSize = 14f; minHeight = dp(56); cornerRadius = dp(28)
            typeface = ResourcesCompat.getFont(context, R.font.challenge_bold)
            backgroundTintList = ColorStateList.valueOf(green); setTextColor(Color.WHITE)
            insetTop = 0; insetBottom = 0; elevation = dp(3).toFloat()
            setOnClickListener {
                val currentIdentity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
                if (currentIdentity == identity && ChallengeStore(context, identity).load().missing(level) == null) {
                    startActivity(Intent(context, ChallengeActivity::class.java).putExtra("level", level.id))
                }
                dismiss()
            }
        }, 16)
        add(root, MaterialButton(requireContext()).apply {
            id = R.id.locked_level_back
            text = (if (locked) "←  " else "") + getString(R.string.reto_map)
            isAllCaps = false; textSize = 14f; minHeight = dp(56); cornerRadius = dp(28)
            typeface = ResourcesCompat.getFont(context, R.font.challenge_bold)
            backgroundTintList = ColorStateList.valueOf(if (locked) green else low); setTextColor(if (locked) Color.WHITE else muted)
            if (!locked) { strokeColor = ColorStateList.valueOf(outline); strokeWidth = dp(1) }
            insetTop = 0; insetBottom = 0
            stateListAnimator = null
            elevation = 0f
            translationZ = 0f
            setOnClickListener { dismiss() }
        }, if (locked) 16 else 8)
        return root
    }
    private fun header(level: Level, locked: Boolean): View {
        val boss = level.number == 10
        val row = LinearLayout(requireContext()).apply { gravity = Gravity.CENTER_VERTICAL }
        val badge = FrameLayout(requireContext()).apply {
            clipChildren = false; clipToPadding = false
            val tile = FrameLayout(context).apply {
                background = layered(if (boss) 0xfffbe8e8.toInt() else if (!locked) 0xff8bc34a.toInt() else requireContext().mapColor(R.color.challenge_sheet_container), if (boss) 0xffe99c9f.toInt() else if (!locked) 0xff689f38.toInt() else outline, 16f)
                if (boss) addView(MapImage(context, round = false).apply {
                    setImageResource(if (level.world == 0) R.drawable.challenge_sumatron else QuestArt.enemy(level.world, false))
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    if (locked) { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }); alpha = .8f }
                }, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(3), dp(3), dp(3), dp(4)) })
                else addView(if (!locked && level.number == 5) SprintClockIcon(context) else MapIcon(context, when (level.number) { 8 -> "shield"; 6 -> "brain"; 7 -> "help"; 5 -> "timer"; 9 -> "bolt"; else -> level.number.toString() }, if (locked) muted else 0xff1e3700.toInt()), FrameLayout.LayoutParams(dp(if (!locked && level.number == 5) 44 else 32), dp(if (!locked && level.number == 5) 44 else 32), Gravity.CENTER))
            }
            addView(tile, FrameLayout.LayoutParams(dp(64), dp(64)))
            if (locked) addView(FrameLayout(context).apply {
                background = requireContext().mapPanel(surface, 20f, outline); elevation = dp(2).toFloat()
                addView(MapIcon(context, "lock_filled", ink), FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER))
            }, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.BOTTOM or Gravity.END))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        row.addView(badge, LinearLayout.LayoutParams(dp(70), dp(70)).apply { marginEnd = dp(10) })
        val operation = resources.getStringArray(R.array.challenge_sheet_operations)[level.world]
        val labels = column()
        val wrapPills = locked && operation.length > 8
        val pills = LinearLayout(requireContext()).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = if (wrapPills) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        }
        pills.addView(pill(if (boss) getString(R.string.challenge_locked_boss_badge) else if (locked) getString(R.string.challenge_locked_level_badge, level.number, operation) else getString(R.string.challenge_detail_level, level.number), if (boss) red else 0xff22360b.toInt(), if (boss) 0xfffbe8e8.toInt() else 0xffcee9ac.toInt()))
        if (locked || boss) pills.addView(pill(if (boss) operation else getString(R.string.challenge_locked_badge), if (boss) 0xff22360b.toInt() else muted, if (boss) 0xffcee9ac.toInt() else requireContext().mapColor(R.color.challenge_sheet_container)), LinearLayout.LayoutParams(-2, -2).apply { if (wrapPills) topMargin = dp(4) else marginStart = dp(4) })
        else pills.addView(text(getString(R.string.challenge_detail_difficulty, resources.getStringArray(R.array.challenge_difficulty_names)[level.difficulty(0)]), 11f, true, muted), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4) })
        labels.addView(pills)
        labels.addView(text(if (boss) Campaign.worlds[level.world].boss else ChallengeFragment.names[level.number - 1], 20f, true).apply {
            id = R.id.locked_level_title
            typeface = ResourcesCompat.getFont(context, R.font.challenge_title)
            ViewCompat.setAccessibilityHeading(this, true)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        return row
    }
    private fun indicators(level: Level, progress: Progress): View {
        val row = LinearLayout(requireContext())
        val sprintDetail = level.number == 5 && progress.missing(level) == null
        val clock = when (level.number) {
            1 -> "Sin reloj"
            6 -> "3 + 10 s"
            9 -> "12 → 6 s"
            else -> getString(if (level.globalTimer) R.string.challenge_locked_seconds else R.string.challenge_locked_seconds_each, level.seconds)
        }
        val values = listOf(
            Triple(if (sprintDetail) "clock" else if (level.globalTimer) "timer" else "clock", if (sprintDetail) getString(R.string.challenge_detail_seconds, level.seconds) else clock, if (sprintDetail) getString(R.string.challenge_detail_time) else getString(if (level.globalTimer) R.string.challenge_locked_total_time else R.string.challenge_locked_question_time)),
            Triple(if (sprintDetail) "infinity" else "quiz", if (sprintDetail) getString(R.string.challenge_detail_unlimited) else if (level.number == 5) "∞" else level.questions.toString(), getString(R.string.challenge_locked_questions)),
            Triple("trophy", getString(R.string.challenge_locked_points, progress.best[level.id]?.score ?: 0), getString(R.string.challenge_locked_record))
        )
        values.forEachIndexed { index, (icon, value, caption) ->
            val tile = column().apply {
                gravity = Gravity.CENTER; minimumHeight = dp(80); setPadding(dp(4), dp(8), dp(4), dp(10))
                background = layered(low, outline, 24f)
                addView(MapIcon(context, icon, if (index == 0) { if (level.globalTimer && !sprintDetail) red else green } else if (index == 1) blue else if (sprintDetail) 0xfff59f00.toInt() else muted), LinearLayout.LayoutParams(dp(20), dp(20)))
                addView(text(value, 14f, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
                addView(text(caption, 12f, tint = muted).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
            }
            row.addView(tile, LinearLayout.LayoutParams(0, -1, 1f).apply { if (index > 0) marginStart = dp(4) })
        }
        return row
    }
    private fun starObjectives(level: Level, stars: Int): View {
        val box = column().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16)); background = requireContext().mapPanel(low, 16f, outline)
        }
        val heading = LinearLayout(requireContext()).apply { gravity = Gravity.CENTER_VERTICAL }
        heading.addView(text(getString(R.string.challenge_locked_objectives), 12f, true), LinearLayout.LayoutParams(0, -2, 1f))
        heading.addView(text(getString(R.string.challenge_locked_obtained, stars), 12f, tint = muted))
        box.addView(heading)
        val row = LinearLayout(requireContext())
        repeat(3) { index ->
            val tile = column().apply {
                gravity = Gravity.CENTER; minimumHeight = dp(52); setPadding(dp(4), dp(4), dp(4), dp(7))
                background = layered(if (index < stars) 0xffcee9ac.toInt() else surface, if (index < stars) 0xff689f38.toInt() else outline, 24f)
                val icons = LinearLayout(context).apply { gravity = Gravity.CENTER }
                repeat(index + 1) { icons.addView(MapIcon(context, if (index < stars) "star" else "star_outline", if (index < stars) 0xfff59f00.toInt() else requireContext().mapColor(R.color.challenge_map_lock_edge)), LinearLayout.LayoutParams(dp(16), dp(16))) }
                addView(icons)
                val goal = when (level.number) {
                    5 -> getString(R.string.challenge_locked_net, listOf(8, 12, 16)[index])
                    8 -> getString(R.string.challenge_locked_streak, listOf(8, 12, 15)[index])
                    10 -> (index + 1).toString()
                    else -> listOf("70 %", "85 %", "100 %")[index]
                }
                val target = LinearLayout(context).apply { gravity = Gravity.CENTER }
                target.addView(text(goal, 12f, true))
                if (level.number == 10) target.addView(MapIcon(context, "heart", red), LinearLayout.LayoutParams(dp(15), dp(15)).apply { marginStart = dp(2) })
                addView(target, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })
            }
            row.addView(tile, LinearLayout.LayoutParams(0, -1, 1f).apply { if (index > 0) marginStart = dp(4) })
        }
        box.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        return box
    }
    private fun rewards(level: Level, progress: Progress, stars: Int): View {
        val row = LinearLayout(requireContext())
        fun reward(icon: String, label: String, tint: Int, border: Int) = LinearLayout(requireContext()).apply {
            gravity = Gravity.CENTER; minimumHeight = dp(44); setPadding(dp(8), dp(8), dp(8), dp(10))
            background = layered(surface, border, 24f)
            addView(MapIcon(context, icon, tint), LinearLayout.LayoutParams(dp(20), dp(20)))
            addView(text(label, 14f, true, tint).apply { setPadding(dp(4), 0, 0, 0) })
        }
        val unlocked = progress.missing(level) == null
        row.addView(reward("bolt", getString(if (level.number == 10 || unlocked) R.string.challenge_locked_xp_short else R.string.challenge_locked_xp, 25 * (3 - stars)), green, 0xffa5c785.toInt()), LinearLayout.LayoutParams(0, -2, 1f))
        val gems = if (level.id in progress.chests) 0 else Progress.chestReward(level.id)
        if (gems > 0) row.addView(reward(if (unlocked) "gem" else "gift", getString(R.string.challenge_locked_gems, gems), blue, 0xffa4b3ef.toInt()), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        return row
    }
    private fun requirement(level: Level, progress: Progress): View {
        val boss = level.number == 10
        val row = LinearLayout(requireContext()).apply {
            gravity = if (boss) Gravity.TOP else Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = requireContext().mapPanel(requireContext().mapColor(R.color.challenge_sheet_container), 16f, outline)
        }
        row.addView(FrameLayout(requireContext()).apply {
            background = requireContext().mapPanel(surface, 24f, outline)
            addView(MapIcon(context, "lock_filled", ink), FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
        }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(8) })
        val body = column()
        val heading = LinearLayout(requireContext())
        heading.addView(text(getString(if (boss) R.string.challenge_locked_boss else R.string.challenge_locked_level), 12f, true), LinearLayout.LayoutParams(0, -2, 1f))
        val normalStars = (level.world * 10 until level.world * 10 + 9).sumOf { progress.best[it]?.stars ?: 0 }
        if (boss) heading.addView(text("$normalStars / 27", 12f, true, green))
        body.addView(heading)
        if (boss) body.addView(ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal).apply {
            id = R.id.locked_level_progress; max = 27; setProgress(normalStars)
            progressDrawable = LayerDrawable(arrayOf(requireContext().mapPanel(surface, 4f, outline), ClipDrawable(requireContext().mapPanel(green, 4f), Gravity.START, ClipDrawable.HORIZONTAL))).apply {
                setId(0, android.R.id.background); setId(1, android.R.id.progress)
            }
            progressTintList = ColorStateList.valueOf(green); progressBackgroundTintList = ColorStateList.valueOf(surface)
            contentDescription = "$normalStars de 27 estrellas. Se necesitan 20 y nueve niveles aprobados."
        }, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(5) })
        body.addView(text(missingRequirement(level, progress), 12f, tint = muted).apply { id = R.id.locked_level_requirement; setLineSpacing(dp(2).toFloat(), 1f) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        row.addView(body, LinearLayout.LayoutParams(0, -2, 1f))
        return row
    }
    private fun missingRequirement(level: Level, progress: Progress): String {
        if (level.number != 10 || (level.world > 0 && (progress.best[level.world * 10 - 1]?.stars ?: 0) == 0)) return progress.missing(level).orEmpty()
        val range = level.world * 10 until level.id
        val missingLevels = 9 - range.count { (progress.best[it]?.stars ?: 0) > 0 }
        val missingStars = (20 - range.sumOf { progress.best[it]?.stars ?: 0 }).coerceAtLeast(0)
        val needs = mutableListOf<String>()
        if (missingLevels > 0) needs += resources.getQuantityString(R.plurals.challenge_locked_need_levels, missingLevels, missingLevels)
        if (missingStars > 0) needs += resources.getQuantityString(R.plurals.challenge_locked_need_stars, missingStars, missingStars)
        return getString(R.string.challenge_locked_need, needs.joinToString(" y "))
    }
    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.apply {
            behavior.skipCollapsed = true; behavior.state = BottomSheetBehavior.STATE_EXPANDED
            window?.setDimAmount(.45f)
        }
    }
    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        parentFragmentManager.setFragmentResult(CLOSED, Bundle())
    }
    private fun pill(value: String, tint: Int, fill: Int) = text(value, 11f, tint = tint).apply {
        background = requireContext().mapPanel(fill, 20f); setPadding(dp(8), dp(2), dp(8), dp(2))
    }
    private fun column() = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
    private fun text(value: String, size: Float, bold: Boolean = false, tint: Int = ink) = requireContext().mapText(value, size, bold, tint).apply { gravity = Gravity.START }
    private fun add(parent: LinearLayout, child: View, top: Int = 0) { parent.addView(child, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }) }
    private fun layered(fill: Int, edge: Int, radius: Float) = LayerDrawable(arrayOf(requireContext().mapPanel(edge, radius), requireContext().mapPanel(fill, radius, edge))).apply { setLayerInset(1, 0, 0, 0, dp(3)) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    companion object {
        const val TAG = "challenge_locked_level"
        const val CLOSED = "challenge_locked_level_closed"
        fun create(levelId: Int) = LevelDetailSheet().apply { arguments = Bundle().apply { putInt("level", levelId) } }
    }
}
