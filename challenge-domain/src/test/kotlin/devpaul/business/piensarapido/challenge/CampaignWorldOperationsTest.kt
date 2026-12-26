package devpaul.business.piensarapido.challenge

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampaignWorldOperationsTest {
    @Test fun firstFourWorldsKeepOneUniqueOperationAcrossEveryModeAndBossPhase() {
        val operations = listOf(Operation.SUM, Operation.REST, Operation.MULT, Operation.DIV)
        val generator = Generator(Random(82))
        operations.forEachIndexed { world, operation ->
            assertEquals(operation, Campaign.worlds[world].operation)
            Campaign.levels.filter { it.world == world }.forEach { level ->
                for (hp in listOf(level.maxHp, level.maxHp / 2)) repeat(40) { index ->
                    val solution = generator.encounter(level, index % 20, hp).solution
                    assertTrue(solution, solution.matches(Regex("\\d+ ${Regex.escape(operation.symbol)} \\d+ = \\d+")))
                }
            }
        }
    }

    @Test fun lastThreeWorldsAreMixedAndUseAllFourOperations() {
        val generator = Generator(Random(73))
        for (world in 4..6) {
            assertNull(Campaign.worlds[world].operation)
            val seen = mutableSetOf<Operation>()
            Campaign.levels.filter { it.world == world }.forEach { level ->
                repeat(40) { index ->
                    val solution = generator.encounter(level, index % 20, level.maxHp / 2).solution
                    seen += Operation.values().filter { solution.contains(" ${it.symbol} ") }
                }
            }
            assertEquals(Operation.values().toSet(), seen)
        }
    }
}
