package devpaul.business.piensarapido.challenge

import android.content.Context
import devpaul.business.piensarapido.R
import java.util.Locale

/** Operation names come from the same world configuration used by the question generator. */
internal fun Context.worldOperationLabel(world: Int): String = getString(when (Campaign.worlds[world].operation) {
    Operation.SUM -> R.string.challenge_operation_sum
    Operation.REST -> R.string.challenge_operation_rest
    Operation.MULT -> R.string.challenge_operation_mult
    Operation.DIV -> R.string.challenge_operation_div
    null -> R.string.challenge_operation_mixed
})

internal fun Context.worldBadge(world: Int): String = getString(R.string.challenge_explore_badge,
    world + 1, worldOperationLabel(world).uppercase(Locale.getDefault()))
