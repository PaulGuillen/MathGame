package devpaul.business.piensarapido.activities.detaildashboard.game

import android.content.res.Configuration
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import devpaul.business.piensarapido.R

internal object GameResultUi {
    fun bind(
        activity: AppCompatActivity,
        operation: GameOperation,
        replay: () -> Unit,
        home: () -> Unit
    ) {
        val name = when (operation) {
            GameOperation.SUM -> R.string.level_sum
            GameOperation.REST -> R.string.level_rest
            GameOperation.MULT -> R.string.level_mult
            GameOperation.DIV -> R.string.level_div
        }
        val level = when (activity.intent.getStringExtra("level")?.lowercase()) {
            "intermedio" -> R.string.game_medium
            "avanzado" -> R.string.game_advanced
            "experto" -> R.string.game_expert
            else -> R.string.game_easy
        }
        activity.findViewById<TextView>(R.id.result_operation).text = activity.getString(
            R.string.game_operation_level, activity.getString(name), activity.getString(level)
        )
        val correct = activity.intent.getIntExtra("points", 0)
        val total = activity.intent.getIntExtra("numberQuestions", 0)
        activity.findViewById<TextView>(R.id.result_accuracy).text = activity.getString(
            R.string.game_accuracy, correct, total, accuracyPercent(correct, total)
        )
        activity.findViewById<View>(R.id.result_back).setOnClickListener { home() }
        activity.findViewById<View>(R.id.ibRestart).setOnClickListener { replay() }
        activity.findViewById<View>(R.id.ibExit).setOnClickListener { home() }
        activity.window.statusBarColor = ContextCompat.getColor(activity, R.color.design_background)
        activity.window.navigationBarColor =
            ContextCompat.getColor(activity, R.color.design_background)
        WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
            val light =
                activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}

internal fun accuracyPercent(correct: Int, total: Int): Int =
    if (total <= 0) 0 else (correct.coerceIn(0, total).toLong() * 100 / total).toInt()
