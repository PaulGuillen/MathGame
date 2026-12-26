package devpaul.business.piensarapido.challenge

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeOperandLimitsTest {
    private val oversized = Calibration(factorA = listOf(250, 500, 1000, 5000), factorB = listOf(200, 400, 800, 2000))

    @Test fun basicHiddenAndBooleanQuestionsRespectTwoDigitOperandsAtEveryDifficulty() {
        for (calibration in listOf(Calibration(), oversized)) {
            val generator = Generator(Random(717), calibration)
            for (operation in listOf(Operation.MULT, Operation.DIV)) for (difficulty in 0..3) {
                for ((hidden, truth) in listOf(false to false, true to false, false to true)) {
                    repeat(200) {
                        val question = generator.next(operation, difficulty, hidden, truth)
                        audit(question)
                        assertTrue(question.answer in question.options)
                        if (!truth) assertEquals(4, question.options.distinct().size)
                    }
                }
            }
        }
    }

    @Test fun allSeventyLevelsAndBothBossPhasesKeepCombinedOperandsWithinTwoDigits() {
        for (calibration in listOf(Calibration(), oversized)) {
            val generator = Generator(Random(903), calibration)
            for (level in Campaign.levels) {
                val phases = if (level.mode == Mode.BOSS) listOf(level.maxHp, level.maxHp / 2) else listOf(level.maxHp)
                for (hp in phases) repeat(60) { index ->
                    val question = generator.encounter(level, index % 20, hp)
                    audit(question)
                    assertTrue(question.answer in question.options)
                }
            }
        }
    }

    @Test fun twoDigitFactorsAndLargeMultiplicationResultsRemainAvailable() {
        val generator = Generator(Random(12))
        var twoDigitMultiplication = false
        var twoDigitDivision = false
        repeat(1000) {
            val multiplication = generator.next(Operation.MULT, 3).solution.split(" ")
            twoDigitMultiplication = twoDigitMultiplication ||
                (multiplication[0].toInt() >= 10 && multiplication[2].toInt() >= 10 && multiplication[4].toInt() > 99)
            val division = generator.next(Operation.DIV, 3).solution.split(" ")
            twoDigitDivision = twoDigitDivision || (division[0].toInt() >= 10 && division[2].toInt() >= 10)
        }
        assertTrue("The limit must still allow multiplication with two-digit factors", twoDigitMultiplication)
        assertTrue("Exact divisions must still allow two-digit dividends and divisors", twoDigitDivision)
    }

    @Test fun additionAndSubtractionKeepTheirExistingCalibratedRanges() {
        for (operation in listOf(Operation.SUM, Operation.REST)) {
            val generator = Generator(Random(87))
            var largerOperands = false
            repeat(500) {
                val fields = generator.next(operation, 2).solution.split(" ")
                val a = fields[0].toInt(); val b = fields[2].toInt()
                assertTrue(a in 1..999 && b in 1..999)
                largerOperands = largerOperands || a > 99 || b > 99
                assertEquals(if (operation == Operation.SUM) a + b else a - b, fields[4].toInt())
            }
            assertTrue("The multiplication/division limit must not reduce additive difficulty", largerOperands)
        }
    }

    private fun audit(question: Question) {
        val expression = question.solution.substringBefore(" = ")
        val result = question.solution.substringAfter(" = ").toInt()
        assertEquals(question.solution, result, ArithmeticAudit(expression).evaluate())
    }

    /** Independent arithmetic evaluator checks the actual operands, including bracket results. */
    private class ArithmeticAudit(private val expression: String) {
        private val input = expression.replace(" ", "")
        private var position = 0

        fun evaluate(): Int {
            val result = sum()
            assertEquals("Unexpected expression suffix: $expression", input.length, position)
            return result
        }

        private fun sum(): Int {
            var value = product()
            while (position < input.length && (input[position] == '+' || input[position] == '−')) {
                val operator = input[position++]
                val right = product()
                value = if (operator == '+') value + right else value - right
            }
            return value
        }

        private fun product(): Int {
            var value = atom()
            while (position < input.length && (input[position] == '×' || input[position] == '÷')) {
                val operator = input[position++]
                val right = atom()
                assertTrue("Left operand exceeds two digits in $expression: $value", value in 0..99)
                assertTrue("Right operand exceeds two digits in $expression: $right", right in 1..99)
                value = if (operator == '×') value * right else {
                    assertEquals("Division must be exact in $expression", 0, value % right)
                    value / right
                }
            }
            return value
        }

        private fun atom(): Int {
            if (input[position] == '(') {
                position++
                val value = sum()
                assertEquals(')', input[position++])
                return value
            }
            val start = position
            while (position < input.length && input[position].isDigit()) position++
            return input.substring(start, position).toInt()
        }
    }
}
