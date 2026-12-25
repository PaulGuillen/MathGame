package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations

import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.model.bestRecordedScore
import devpaul.business.piensarapido.R

enum class StatsOperation(
    val type: String,
    val title: Int,
    val pointsPath: String,
    val resultsPath: String
) {
    SUM("Suma", R.string.design_102, Constants.PATH_POINTS_SUM, "AllResultsSum"),
    REST("Resta", R.string.design_103, Constants.PATH_POINTS_RES, "AllResultsRest"),
    MULT("Multiplicacion", R.string.design_104, Constants.PATH_POINTS_MUL, "AllResultsMul"),
    DIV("Division", R.string.division_title, Constants.PATH_POINTS_DIV, "AllResultsDiv");

    companion object {
        fun fromType(type: String?, fallback: StatsOperation = SUM): StatsOperation =
            values().firstOrNull { it.type.equals(type, ignoreCase = true) } ?: fallback
    }
}

data class StatsSummary(
    val questions: Long = 0,
    val correct: Long = 0,
    val incorrect: Long = 0,
    val seconds: Long = 0,
    val best: Long = 0
) {
    val accuracy: Int
        get() = if (correct + incorrect == 0L) 0 else
            (100.0 * correct / (correct + incorrect)).toInt()

    companion object {
        fun fromResults(results: List<Map<String, Any>>): StatsSummary {
            fun Map<String, Any>.count(key: String): Long =
                ((get(key) as? Number)?.toLong() ?: get(key)?.toString()?.toLongOrNull()
                ?: 0).coerceAtLeast(0)
            return StatsSummary(
                questions = results.sumOf { it.count("numberofQuestions") },
                correct = results.sumOf { it.count("correctAnswers") },
                incorrect = results.sumOf { it.count("incorrectAnswers") },
                seconds = results.sumOf { it.count("timePlayed") },
                best = results.maxOfOrNull { bestRecordedScore(it) } ?: 0
            )
        }
    }
}

internal fun scoreText(value: Any?): String = value?.toString()
    ?.substringBefore('\r')?.substringBefore('\n')?.trim()?.takeIf { it.isNotEmpty() } ?: "0"
