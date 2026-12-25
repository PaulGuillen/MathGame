package devpaul.business.piensarapido.activities.detaildashboard.game

import devpaul.business.piensarapido.activities.detaildashboard.game.division.DivisionQuestion
import kotlin.random.Random

enum class GameOperation(val symbol: String) {
    SUM("+"), REST("−"), MULT("×"), DIV("÷")
}

data class PracticeQuestion(
    val first: Int,
    val second: Int,
    val answer: Int,
    val options: List<Int>
) {
    companion object {
        fun generate(
            operation: GameOperation,
            level: Int,
            random: Random = Random
        ): PracticeQuestion {
            require(level in 0..3)
            if (operation == GameOperation.DIV) {
                val question = DivisionQuestion.generate(LEVEL_KEYS[level], random)
                return PracticeQuestion(
                    question.dividend,
                    question.divisor,
                    question.answer,
                    question.options
                )
            }
            val firstRanges = when (operation) {
                GameOperation.SUM -> listOf(10..44, 35..74, 65..119, 120..322)
                GameOperation.REST -> listOf(20..44, 50..98, 105..179, 199..309)
                else -> listOf(10..24, 25..44, 45..59, 62..119)
            }
            val secondRanges = when (operation) {
                GameOperation.SUM -> firstRanges
                GameOperation.REST -> listOf(5..18, 12..48, 30..103, 55..189)
                else -> listOf(1..8, 8..24, 20..43, 25..59)
            }
            val first = random.nextInt(firstRanges[level].first, firstRanges[level].last + 1)
            val second = random.nextInt(secondRanges[level].first, secondRanges[level].last + 1)
            val answer = when (operation) {
                GameOperation.SUM -> first + second
                GameOperation.REST -> first - second
                else -> first * second
            }
            val options = linkedSetOf(answer)
            val spread = maxOf(10, answer / 3)
            while (options.size < 4) options.add(
                random.nextInt(
                    maxOf(0, answer - spread),
                    answer + spread + 1
                )
            )
            return PracticeQuestion(first, second, answer, options.shuffled(random))
        }
    }
}

internal val LEVEL_KEYS = listOf("facil", "intermedio", "avanzado", "experto")
