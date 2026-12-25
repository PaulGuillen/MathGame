package devpaul.business.piensarapido

import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsOperation
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsSummary
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.scoreText
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsSummaryTest {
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
