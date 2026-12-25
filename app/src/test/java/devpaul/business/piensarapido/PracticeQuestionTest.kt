package devpaul.business.piensarapido

import devpaul.business.piensarapido.activities.detaildashboard.game.GameOperation
import devpaul.business.piensarapido.activities.detaildashboard.game.PracticeQuestion
import devpaul.business.piensarapido.activities.detaildashboard.game.accuracyPercent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PracticeQuestionTest {
    @Test
    fun everyOperationAndDifficultyHasOneCorrectOption() {
        GameOperation.values().forEach { operation ->
            (0..3).forEach { level ->
                repeat(100) { seed ->
                    val question = PracticeQuestion.generate(operation, level, Random(seed))
                    val answer = when (operation) {
                        GameOperation.SUM -> question.first + question.second
                        GameOperation.REST -> question.first - question.second
                        GameOperation.MULT -> question.first * question.second
                        GameOperation.DIV -> question.first / question.second
                    }
                    assertEquals(answer, question.answer)
                    assertEquals(4, question.options.distinct().size)
                    assertEquals(1, question.options.count { it == answer })
                    assertTrue(question.options.all { it >= 0 })
                    if (operation == GameOperation.DIV) assertEquals(
                        0,
                        question.first % question.second
                    )
                }
            }
        }
    }

    @Test
    fun accuracyUsesAnsweredQuestionsAndHandlesAnEmptyRound() {
        assertEquals(80, accuracyPercent(4, 5))
        assertEquals(0, accuracyPercent(0, 0))
        assertEquals(100, accuracyPercent(3, 3))
        assertEquals(0, accuracyPercent(0, 7))
    }
}
