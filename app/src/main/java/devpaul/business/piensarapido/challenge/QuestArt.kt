package devpaul.business.piensarapido.challenge

import android.graphics.drawable.GradientDrawable
import android.view.View
import devpaul.business.piensarapido.R

internal object QuestArt {
    val worlds = intArrayOf(R.drawable.quest_world1, R.drawable.quest_world2, R.drawable.quest_world3, R.drawable.quest_world4, R.drawable.quest_world5, R.drawable.quest_world6, R.drawable.quest_world7)
    private val enemies = arrayOf(
        intArrayOf(R.drawable.quest_sumatron1, R.drawable.quest_sumatron2),
        intArrayOf(R.drawable.quest_minus1, R.drawable.quest_minus2),
        intArrayOf(R.drawable.quest_multiplex1, R.drawable.quest_multiplex2),
        intArrayOf(R.drawable.quest_divisor1, R.drawable.quest_divisor2),
        intArrayOf(R.drawable.quest_voltrix1, R.drawable.quest_voltrix2),
        intArrayOf(R.drawable.quest_caosion1, R.drawable.quest_caosion2),
        intArrayOf(R.drawable.quest_aureon1, R.drawable.quest_aureon2)
    )
    fun enemy(world: Int, enraged: Boolean) = enemies[world][if (enraged) 1 else 0]
    val green = 0xff396600.toInt()
    val ink = 0xff20251a.toInt()
    val paper = 0xfff8faee.toInt()
}

internal fun View.panel(color: Int, radius: Int = 20) {
    background = GradientDrawable().apply {
        cornerRadius = radius * resources.displayMetrics.density
        setColor(color)
    }
}
