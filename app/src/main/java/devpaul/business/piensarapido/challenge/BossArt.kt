package devpaul.business.piensarapido.challenge

import android.graphics.RectF
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import devpaul.business.piensarapido.R

/** Original Stitch compositions with normalized bounds around the essential character. */
internal data class BossScene(@DrawableRes val artwork: Int, val character: RectF)

internal object BossArt {
    // Match each enraged character's energy and armor in the supplied Stitch artwork.
    private val phaseTwoHealthColors = intArrayOf(
        0xffef4444.toInt(), 0xffd99b24.toInt(), 0xfff97316.toInt(), 0xff38bdf8.toInt(),
        0xffec4899.toInt(), 0xffd9469e.toInt(), 0xfffbbf24.toInt()
    )
    @ColorInt fun healthColor(world: Int, enraged: Boolean) = if (enraged) phaseTwoHealthColors[world] else 0xff8bc34a.toInt()

    private fun scene(@DrawableRes art: Int, left: Float, top: Float, right: Float, bottom: Float) =
        BossScene(art, RectF(left, top, right, bottom))

    private val battles = arrayOf(
        arrayOf(scene(R.drawable.boss_battle_sumatron_phase1, .19f, .20f, .80f, .49f), scene(R.drawable.boss_battle_sumatron_phase2, .18f, .22f, .82f, .76f)),
        arrayOf(scene(R.drawable.boss_battle_minus_phase1, .23f, .18f, .78f, .57f), scene(R.drawable.boss_battle_minus_phase2, .20f, .15f, .80f, .73f)),
        arrayOf(scene(R.drawable.boss_battle_multiplex_phase1, .24f, .14f, .80f, .53f), scene(R.drawable.boss_battle_multiplex_phase2, .18f, .19f, .82f, .66f)),
        arrayOf(scene(R.drawable.boss_battle_divisor_phase1, .25f, .20f, .75f, .55f), scene(R.drawable.boss_battle_divisor_phase2, .24f, .14f, .80f, .66f)),
        arrayOf(scene(R.drawable.boss_battle_voltrix_phase1, .20f, .23f, .80f, .72f), scene(R.drawable.boss_battle_voltrix_phase2, .18f, .26f, .83f, .80f)),
        arrayOf(scene(R.drawable.boss_battle_caosion_phase1, .30f, .18f, .68f, .55f), scene(R.drawable.boss_battle_caosion_phase2, .27f, .13f, .75f, .62f)),
        arrayOf(scene(R.drawable.boss_battle_aureon_phase1, .28f, .22f, .70f, .58f), scene(R.drawable.boss_battle_aureon_phase2, .22f, .16f, .75f, .78f))
    )
    fun scene(world: Int, enraged: Boolean) = battles[world][if (enraged) 1 else 0]
}
