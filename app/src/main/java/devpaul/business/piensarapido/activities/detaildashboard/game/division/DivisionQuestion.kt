package devpaul.business.piensarapido.activities.detaildashboard.game.division

import kotlin.random.Random

data class DivisionQuestion(
    val dividend: Int,
    val divisor: Int,
    val answer: Int,
    val options: List<Int>
) {
    companion object {
        fun generate(level: String, random: Random = Random): DivisionQuestion {
            val max = when (level) {
                "intermedio" -> 20; "avanzado" -> 50; "experto" -> 100; else -> 10
            }
            val answer = random.nextInt(1, max + 1)
            val divisor = random.nextInt(2, if (level == "experto") 21 else 11)
            val options = linkedSetOf(answer)
            while (options.size < 4) options.add(random.nextInt(1, max * 2 + 5))
            return DivisionQuestion(answer * divisor, divisor, answer, options.shuffled(random))
        }
    }
}
