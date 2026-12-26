package devpaul.business.piensarapido.challenge

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.core.content.res.ResourcesCompat
import devpaul.business.piensarapido.R

/** Stitch world cards use live progression instead of the mockup's sample stars and locks. */
internal fun Context.worldExplorerCard(world: Int, progress: Progress, selected: Boolean, open: () -> Unit): View {
    fun dp(value: Int) = mapDp(value.toFloat()).toInt()
    val configuration = Campaign.worlds[world]
    val locked = progress.missing(Campaign.levels[world * 10]) != null
    val completed = Campaign.levels.count { it.world == world && (progress.best[it.id]?.stars ?: 0) > 0 }
    val stars = progress.worldStars(world)
    val active = selected && !locked
    val green = 0xff3e6a00.toInt()
    val images = intArrayOf(R.drawable.challenge_explore_world1, R.drawable.challenge_explore_world2,
        R.drawable.challenge_explore_world3, R.drawable.challenge_explore_world4,
        R.drawable.challenge_explore_world5, R.drawable.challenge_explore_world6, R.drawable.challenge_explore_world7)
    val accents = intArrayOf(0xff8bc34a.toInt(), 0xfff59f00.toInt(), 0xffc92a5a.toInt(),
        0xff3b5bdb.toInt(), 0xff6741d9.toInt(), 0xffc92a5a.toInt(), 0xfff59f00.toInt())
    return MapBannerFrame(this).apply {
        tag = "world:$world"
        isSelected = active
        isEnabled = !locked
        background = mapPanel(if (active) green else Color.BLACK, 16f)
        foreground = mapPanel(Color.TRANSPARENT, 16f, if (active) 0xff689f38.toInt() else mapColor(R.color.challenge_map_outline))
        elevation = mapDp(if (active) 3f else 1f)
        addView(WorldExplorerBackdrop(context, images[world]).apply { alpha = if (active) .35f else 1f }, FrameLayout.LayoutParams(-1, -1))
        addView(View(context).apply {
            setBackgroundColor(if (active) 0xb33e6a00.toInt() else if (locked) 0xa6191d14.toInt() else 0x88191d14.toInt())
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, FrameLayout.LayoutParams(-1, -1))
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val heading = LinearLayout(context)
        val copy = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(mapText(worldBadge(world), 12f, true,
                if (world == 0 || world == 1 || world == 6) 0xff191d14.toInt() else Color.WHITE).apply {
                background = mapPanel(accents[world], 20f)
                gravity = Gravity.START; setPadding(dp(8), dp(2), dp(8), dp(2))
            }, LinearLayout.LayoutParams(-2, -2))
            addView(mapText(configuration.name, 18f, true, Color.WHITE).apply {
                typeface = ResourcesCompat.getFont(context, R.font.challenge_title); gravity = Gravity.START
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
            addView(mapText(getString(R.string.challenge_explore_description,
                resources.getStringArray(R.array.challenge_world_landscapes)[world], configuration.boss), 12f, false, 0xfff2f5e7.toInt()).apply {
                gravity = Gravity.START
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
        }
        heading.addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
        val emblem = FrameLayout(context).apply {
            background = mapPanel(Color.WHITE, 28f)
            if (locked) addView(MapIcon(context, "lock", 0xff191d14.toInt()),
                FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            else if (world == 0) addView(MapImage(context).apply {
                setImageResource(R.drawable.challenge_explore_mascot)
                scaleType = ImageView.ScaleType.FIT_CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
            else addView(mapText(configuration.operation?.symbol ?: "±", 26f, true, green), FrameLayout.LayoutParams(-1, -1))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        heading.addView(emblem, LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginStart = dp(8) })
        column.addView(heading)
        if (locked) {
            val stats = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
            stats.addView(mapText(getString(R.string.challenge_explore_progress, completed, stars), 12f, false, Color.WHITE).apply {
                gravity = Gravity.START
            }, LinearLayout.LayoutParams(0, -2, 1f))
            stats.addView(mapText(getString(R.string.challenge_explore_locked, Campaign.worlds[world - 1].boss), 12f, true, Color.WHITE).apply {
                background = mapPanel(0xb3191d14.toInt(), 20f)
                gravity = Gravity.START; setPadding(dp(8), dp(3), dp(8), dp(3))
            }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(4) })
            column.addView(stats, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        } else {
            val stats = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
            stats.addView(mapText(getString(R.string.challenge_world_levels, completed), 14f, true, Color.WHITE).apply {
                gravity = Gravity.START
            }, LinearLayout.LayoutParams(0, -2, 1f))
            stats.addView(MapIcon(context, "star", 0xfff59f00.toInt()), LinearLayout.LayoutParams(dp(16), dp(16)))
            stats.addView(mapText(getString(R.string.challenge_world_stars, stars), 14f, true, Color.WHITE).apply { setPadding(dp(4), 0, 0, 0) })
            column.addView(stats, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            column.addView(ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 10; setProgress(completed)
                progressTintList = ColorStateList.valueOf(0xff8bc34a.toInt())
                progressBackgroundTintList = ColorStateList.valueOf(0x40ffffff)
                contentDescription = getString(R.string.challenge_world_levels, completed)
            }, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(8) })
            val action = LinearLayout(context).apply {
                gravity = Gravity.CENTER
                background = mapPanel(Color.WHITE, 28f)
                elevation = mapDp(2f)
                isClickable = true; isFocusable = true
                contentDescription = getString(R.string.challenge_explore_select, configuration.name)
                addView(mapText(getString(if (active) R.string.challenge_explore_continue else R.string.challenge_explore_open), 16f, false, green))
                addView(MapIcon(context, "forward", green), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(6) })
                setOnClickListener { open() }
            }
            column.addView(FrameLayout(context).apply {
                background = mapPanel(0xffcdd3c0.toInt(), 28f)
                addView(action, FrameLayout.LayoutParams(-1, dp(48)))
            }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })
            setOnClickListener { open() }
        }
        addView(column, FrameLayout.LayoutParams(-1, -2))
    }
}

/** Decorative artwork fills the measured card without imposing its intrinsic image height. */
private class WorldExplorerBackdrop(context: Context, image: Int) : View(context) {
    private val bitmap = BitmapFactory.decodeResource(resources, image)
    private val texture = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { shader = texture }
    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val scale = maxOf(w.toFloat() / bitmap.width, h.toFloat() / bitmap.height)
        texture.setLocalMatrix(Matrix().apply {
            setScale(scale, scale)
            postTranslate((w - bitmap.width * scale) / 2f, (h - bitmap.height * scale) / 2f)
        })
    }
    override fun onDraw(canvas: Canvas) { canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint) }
}
