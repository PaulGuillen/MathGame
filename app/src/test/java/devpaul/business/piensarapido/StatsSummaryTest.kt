package devpaul.business.piensarapido

import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsOperation
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsSummary
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsDifficulty
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.scoreText
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsSummaryTest {
    @Test
    fun difficultyFiltersLegacyNamesAndKeepsRecordsSeparate() {
        val attempts = listOf(
            mapOf(
                "level" to "Facil",
                "numberofQuestions" to 5,
                "correctAnswers" to 4,
                "incorrectAnswers" to 1,
                "timePlayed" to 30,
                "bestPoints" to 50
            ),
            mapOf(
                "level" to "Nivel Fácil",
                "numberofQuestions" to 10,
                "correctAnswers" to 8,
                "incorrectAnswers" to 2,
                "timePlayed" to 30,
                "bestPoints" to 50
            ),
            mapOf(
                "level" to "Intermedio",
                "numberofQuestions" to 4,
                "correctAnswers" to 2,
                "incorrectAnswers" to 2,
                "timePlayed" to 30,
                "bestPoints" to 50
            ),
            mapOf(
                "level" to "medio",
                "numberofQuestions" to 3,
                "correctAnswers" to 3,
                "incorrectAnswers" to 0,
                "timePlayed" to 30,
                "bestPoints" to 50
            ),
            mapOf(
                "level" to "Avanzado",
                "numberofQuestions" to 2,
                "correctAnswers" to 1,
                "incorrectAnswers" to 1,
                "timePlayed" to 30,
                "bestPoints" to 50
            ),
            mapOf(
                "level" to "Experto",
                "numberofQuestions" to 1,
                "correctAnswers" to 0,
                "incorrectAnswers" to 1,
                "timePlayed" to 30,
                "bestPoints" to 50
            )
        )
        assertEquals(
            StatsSummary(15, 12, 3, 60, 8),
            StatsSummary.fromResults(attempts, StatsDifficulty.EASY)
        )
        assertEquals(
            StatsSummary(7, 5, 2, 60, 3),
            StatsSummary.fromResults(attempts, StatsDifficulty.MEDIUM)
        )
        assertEquals(
            StatsSummary(2, 1, 1, 30, 1),
            StatsSummary.fromResults(attempts, StatsDifficulty.ADVANCED)
        )
        assertEquals(
            StatsSummary(1, 0, 1, 30, 0),
            StatsSummary.fromResults(attempts, StatsDifficulty.EXPERT)
        )
        assertEquals(StatsSummary(25, 18, 7, 180, 50), StatsSummary.fromResults(attempts))
    }

    @Test
    fun unknownDifficultyStaysInTheOverallSummaryAndEmptyLevelsHaveNoRecord() {
        val attempts =
            listOf(mapOf("correctAnswers" to 7, "lastTry" to "7\rpuntos", "bestPoints" to 10))
        assertEquals(10, StatsSummary.fromResults(attempts).best.toInt())
        assertEquals(StatsSummary(), StatsSummary.fromResults(attempts, StatsDifficulty.EASY))
        assertEquals(StatsDifficulty.EASY, StatsDifficulty.fromStored("  FÁCIL  "))
        assertEquals(StatsDifficulty.ADVANCED, StatsDifficulty.fromStored("nivel avanzado"))
        assertEquals(null, StatsDifficulty.fromStored(null))
    }

    @Test
    fun summaryTotalsAllAttemptsAndKeepsTheHighestScore() {
        val summary = StatsSummary.fromResults(
            listOf(
                mapOf(
                    "numberofQuestions" to 10L,
                    "correctAnswers" to 8L,
                    "incorrectAnswers" to 2L,
                    "timePlayed" to 30L,
                    "bestPoints" to 12L
                ),
                mapOf(
                    "numberofQuestions" to 10L,
                    "correctAnswers" to 4L,
                    "incorrectAnswers" to 6L,
                    "timePlayed" to 30L,
                    "bestPoints" to 9L
                )
            )
        )
        assertEquals(StatsSummary(20, 12, 8, 60, 12), summary)
        assertEquals(60, summary.accuracy)
    }

    @Test
    fun emptyAndLegacyResultsAreSafe() {
        assertEquals(0, StatsSummary.fromResults(emptyList()).accuracy)
        val summary = StatsSummary.fromResults(
            listOf(
                mapOf(
                    "correctAnswers" to "8", "incorrectAnswers" to "2", "timePlayed" to -1,
                    "numberofQuestions" to "invalid"
                )
            )
        )
        assertEquals(80, summary.accuracy)
        assertEquals(0L, summary.seconds)
        assertEquals(0L, summary.questions)
        assertEquals("8", scoreText("8\rpuntos"))
        assertEquals("0", scoreText(null))
    }

    @Test
    fun divisionAndOtherSelectionsUseTheirOwnCollections() {
        assertEquals(StatsOperation.DIV, StatsOperation.fromType("Division"))
        assertEquals(Constants.PATH_POINTS_DIV, StatsOperation.DIV.pointsPath)
        assertEquals("AllResultsDiv", StatsOperation.DIV.resultsPath)
        assertEquals(StatsOperation.REST, StatsOperation.fromType(null, StatsOperation.REST))
        assertEquals(4, StatsOperation.values().map { it.pointsPath }.distinct().size)
        assertEquals(4, StatsOperation.values().map { it.resultsPath }.distinct().size)
    }
}
