package devpaul.business.piensarapido

import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsSummary
import devpaul.business.piensarapido.model.bestRecordedScore
import devpaul.business.piensarapido.model.nextScoreRecord
import devpaul.business.piensarapido.model.scoreValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreRecordTest {
    @Test
    fun aZeroAttemptDoesNotReplaceTheHistoricalRecordOfFour() {
        val history = listOf(
            mapOf<String, Any>(
                "bestPoints" to 4L,
                "correctAnswers" to 4L,
                "lastTry" to "4\rpuntos"
            ),
            mapOf<String, Any>("bestPoints" to 0L, "correctAnswers" to 0L, "lastTry" to "0\rpuntos")
        )
        val historyBest = StatsSummary.fromResults(history).best
        assertEquals(4L, historyBest)
        val saved = nextScoreRecord(roundScore = 0L, storedBest = 0L, historyBest = historyBest)
        assertEquals(4L, saved.best)
        assertFalse(saved.isNewRecord)
    }

    @Test
    fun anExistingServerRecordSurvivesLowerScoresAndConcurrentSaves() {
        val first = nextScoreRecord(roundScore = 7L, storedBest = 4L, historyBest = 4L)
        assertEquals(7L, first.best)
        assertTrue(first.isNewRecord)
        val later = nextScoreRecord(roundScore = 2L, storedBest = first.best, historyBest = 4L)
        assertEquals(7L, later.best)
        assertFalse(later.isNewRecord)
        assertFalse(nextScoreRecord(7L, 7L, 4L).isNewRecord)
    }

    @Test
    fun legacyAttemptsCanRecoverARecordEvenWhenBestPointsWasReset() {
        assertEquals(4L, bestRecordedScore(mapOf("bestPoints" to 0L, "correctAnswers" to 4L)))
        assertEquals(4L, bestRecordedScore(mapOf("lastTry" to "4\rpuntos")))
        assertEquals(
            8L,
            bestRecordedScore(mapOf("bestPoints" to "8 puntos", "correctAnswers" to 4L))
        )
        assertEquals(0L, bestRecordedScore(null))
        assertEquals(0L, scoreValue(-3))
        assertEquals(0L, scoreValue("invalid"))
    }

    @Test
    fun eachAttemptContributesItsOwnMaximumRatherThanTheSumOfAttempts() {
        val summary = StatsSummary.fromResults(
            listOf(
                mapOf("bestPoints" to 0L, "correctAnswers" to 4L),
                mapOf("bestPoints" to 0L, "correctAnswers" to 3L)
            )
        )
        assertEquals(7L, summary.correct)
        assertEquals(4L, summary.best)
    }
}
