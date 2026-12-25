package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations

import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.model.bestRecordedScore
import devpaul.business.piensarapido.model.scoreValue
import java.text.Normalizer
import java.util.Locale

enum class StatsDifficulty(val title: Int) {
    ALL(R.string.stats_all_levels), EASY(R.string.game_easy), MEDIUM(R.string.game_medium),
    ADVANCED(R.string.game_advanced), EXPERT(R.string.game_expert);

    companion object {
        fun fromStored(value: Any?): StatsDifficulty? {
            val normalized = Normalizer.normalize(value?.toString().orEmpty(), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}"), "").lowercase(Locale.ROOT).trim().removePrefix("nivel ")
            return when (normalized) {
                "facil" -> EASY
                "intermedio", "medio" -> MEDIUM
                "avanzado" -> ADVANCED
                "experto" -> EXPERT
                else -> null
            }
        }
    }
}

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
        fun fromResults(
            results: List<Map<String, Any>>,
            difficulty: StatsDifficulty = StatsDifficulty.ALL
        ): StatsSummary {
            val filtered = if (difficulty == StatsDifficulty.ALL) results else
                results.filter { StatsDifficulty.fromStored(it["level"]) == difficulty }

            fun Map<String, Any>.count(key: String): Long =
                ((get(key) as? Number)?.toLong() ?: get(key)?.toString()?.toLongOrNull()
                ?: 0).coerceAtLeast(0)
            return StatsSummary(
                questions = filtered.sumOf { it.count("numberofQuestions") },
                correct = filtered.sumOf { it.count("correctAnswers") },
                incorrect = filtered.sumOf { it.count("incorrectAnswers") },
                seconds = filtered.sumOf { it.count("timePlayed") },
                // bestPoints is the record across all difficulties, not the score of this attempt.
                best = filtered.maxOfOrNull {
                    if (difficulty == StatsDifficulty.ALL) bestRecordedScore(it)
                    else maxOf(scoreValue(it["correctAnswers"]), scoreValue(it["lastTry"]))
                } ?: 0
            )
        }
    }
}

internal fun scoreText(value: Any?): String = value?.toString()
    ?.substringBefore('\r')?.substringBefore('\n')?.trim()?.takeIf { it.isNotEmpty() } ?: "0"
