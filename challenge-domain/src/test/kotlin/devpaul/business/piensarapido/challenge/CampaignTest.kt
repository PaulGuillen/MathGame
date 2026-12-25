package devpaul.business.piensarapido.challenge

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampaignTest {
    @Test fun regularRoundsHaveThreeLivesAndCannotPassAfterLosingAllOfThem() {
        for (id in listOf(0, 1, 4, 8)) {
            val game = session(id)
            assertEquals(3, game.state.hearts)
            repeat(3) { index ->
                val token = game.state.token
                game.submit(-1, token); game.submit(-1, token)
                assertEquals(2 - index, game.state.hearts)
                assertEquals(index + 1, game.state.errors.size)
                if (index < 2) { assertEquals(Phase.FEEDBACK, game.state.phase); game.next() }
            }
            assertEquals(Phase.FINISHED, game.state.phase); assertEquals(0, game.state.stars)
        }
        val lateFailure = session(3)
        repeat(12) { lateFailure.submit(lateFailure.state.question.answer, lateFailure.state.token); lateFailure.next() }
        repeat(3) { lateFailure.submit(-1, lateFailure.state.token); lateFailure.next() }
        assertEquals(0, lateFailure.state.hearts); assertEquals(0, lateFailure.state.stars)
        val survival = session(7)
        assertEquals(1, survival.state.hearts)
        repeat(8) { survival.submit(survival.state.question.answer, survival.state.token); survival.next() }
        survival.submit(-1, survival.state.token)
        assertEquals(0, survival.state.hearts); assertEquals(1, survival.state.stars)
    }
    @Test fun aQuestionTimeoutConsumesOneLifeAndPauseConsumesNone() {
        val clock = Clock(); val game = session(1, clock)
        val staleToken = game.state.token
        clock.time += 15000; game.tick()
        assertEquals(2, game.state.hearts)
        game.submit(game.state.question.answer, staleToken)
        assertEquals(2, game.state.hearts); assertEquals(1, game.state.errors.size)
        game.next(); game.pause(); clock.time += 60000; game.tick()
        assertEquals(2, game.state.hearts)
        game.resume(); clock.time += 15000; game.tick()
        assertEquals(1, game.state.hearts)
    }
    private class Clock : MonotonicClock { var time = 0L; override fun now() = time }
    private fun session(id: Int, clock: Clock = Clock()) = Session(Campaign.levels[id], clock, Generator(Random(42))).also { it.resume() }
    @Test fun completeEntireOfflineCampaignUsingSharedConfigurations() {
        var progress = Progress()
        Campaign.levels.forEach { level ->
            assertNull(progress.missing(level))
            val clock = Clock(); val game = session(level.id, clock)
            var attempts = 0
            while (game.state.phase != Phase.FINISHED) {
                assertTrue("Campaign must terminate", attempts++ < 100)
                if (game.state.phase == Phase.MEMORY) { clock.time += 3000; game.tick() }
                game.submit(game.state.question.answer, game.state.token)
                if (level.mode == Mode.SPRINT && game.state.correct >= 16) { clock.time += 60000; game.tick() }
                game.next()
            }
            assertEquals(3, game.state.stars)
            progress = progress.record(level.id, game.state.stars, game.state.score).claim(level.id)
        }
        assertEquals(5250, progress.xp); assertEquals(560, progress.gems)
        assertEquals(210, progress.best.values.sumOf { it.stars })
    }
    @Test fun allSeventyConfigurations() {
        assertEquals(70, Campaign.levels.size)
        Campaign.levels.forEachIndexed { id, level ->
            assertEquals(id, level.id); assertEquals(id / 10, level.world); assertEquals(id % 10 + 1, level.number)
            assertEquals(Mode.values()[id % 10], level.mode)
            assertTrue(level.questions > 0)
            assertEquals(if (id % 10 == 0) 0 else 1, if (level.seconds == 0) 0 else 1)
        }
    }
    @Test fun newBossPhasesAndOptions() {
        val generator = Generator(Random(11))
        listOf(2000, 2400, 3000).forEachIndexed { offset, maximum ->
            val level = Campaign.levels[49 + offset * 10]
            assertEquals(maximum, session(level.id).state.hp)
            assertEquals(2, level.difficulty(0, maximum / 2 + 1))
            assertEquals(3, level.difficulty(1, maximum / 2))
            repeat(20) {
                val q = generator.encounter(level, it, maximum / 2)
                assertEquals(4, q.options.distinct().size)
                assertTrue(q.answer in q.options)
                assertTrue(q.text.contains("("))
            }
        }
    }
    @Test fun starBoundariesWithoutRounding() {
        for (world in Campaign.worlds.indices) {
            assertEquals(1, Campaign.stars(Campaign.levels[world * 10], 4, 1))
            assertEquals(2, Campaign.stars(Campaign.levels[world * 10 + 1], 9, 1))
            for (number in listOf(0, 1, 2, 3, 5, 6, 8)) {
                val level = Campaign.levels[world * 10 + number]
                for (correct in 0..level.questions) {
                    val expected = when { correct == level.questions -> 3; correct * 100 >= level.questions * 85 -> 2; correct * 100 >= level.questions * 70 -> 1; else -> 0 }
                    assertEquals(expected, Campaign.stars(level, correct, level.questions - correct))
                }
            }
        }
    }
    @Test fun sprintAndSurvivalThresholds() {
        val sprint = Campaign.levels[4]; val survival = Campaign.levels[7]
        listOf(0 to 0, 7 to 0, 8 to 1, 11 to 1, 12 to 2, 15 to 2, 16 to 3).forEach { (n, stars) -> assertEquals(stars, Campaign.stars(sprint, n, 0)) }
        assertEquals(0, Campaign.stars(sprint, 16, 20)); assertEquals(2, Campaign.stars(sprint, 16, 4))
        assertEquals(0, Campaign.stars(survival, 7, 1)); assertEquals(1, Campaign.stars(survival, 8, 1)); assertEquals(2, Campaign.stars(survival, 12, 1)); assertEquals(3, Campaign.stars(survival, 15, 0))
    }
    @Test fun rewardsAndChestsAreIdempotent() {
        val one = Progress().record(2, 1, 10)
        val three = one.record(2, 3, 100)
        assertEquals(50, three.xp - one.xp)
        assertEquals(three, three.record(2, 1, 10))
        val claimed = three.claim(2)
        assertEquals(10, claimed.gems); assertEquals(claimed, claimed.claim(2))
        assertEquals(Progress(), Progress().claim(2)); assertEquals(claimed, claimed.claim(1))
        assertEquals(80, claimed.record(6, 1, 10).claim(6).record(9, 1, 10).claim(9).gems)
    }
    @Test fun bossRequiresNinePassesAndTwentyStars() {
        assertEquals(listOf(0), Campaign.levels.filter { Progress().missing(it) == null }.map { it.id })
        var p = Progress()
        (0..8).forEach { p = p.record(it, 2, 10) }
        p = p.record(0, 3, 10)
        assertEquals(19, p.worldStars(0)); assertTrue(p.missing(Campaign.levels[9]) != null)
        p = p.record(1, 3, 10)
        assertNull(p.missing(Campaign.levels[9]))
        assertTrue(p.missing(Campaign.levels[10]) != null)
        assertNull(p.record(9, 1, 1).missing(Campaign.levels[10]))
        val onlyEight = Progress((0..7).associateWith { Best(3, 10) })
        assertTrue(onlyEight.missing(Campaign.levels[9]) != null)
    }
    @Test fun generatedOperationsAreValidAndOptionsUnique() {
        for (operation in Operation.values()) for (difficulty in 0..3) {
            val generator = Generator(Random(100 + difficulty))
            var previous = ""
            repeat(500) {
                val q = generator.next(operation, difficulty)
                assertNotEquals(previous, q.solution); previous = q.solution
                val fields = q.solution.split(" ")
                val a = fields[0].toInt(); val b = fields[2].toInt(); val result = fields[4].toInt()
                assertTrue(a > 0 && b > 0)
                val expected = when (operation) { Operation.SUM -> a + b; Operation.REST -> a - b; Operation.MULT -> a * b; Operation.DIV -> { assertEquals(0, a % b); a / b } }
                assertEquals(expected, result); assertEquals(result, q.answer)
                assertTrue(result >= 0); assertEquals(4, q.options.toSet().size); assertEquals(1, q.options.count { it == result })
                val calibration = Calibration()
                if (operation == Operation.SUM || operation == Operation.REST) assertTrue(a <= calibration.maximum[difficulty] && b <= calibration.maximum[difficulty])
                if (operation == Operation.MULT) assertTrue(a <= calibration.factorA[difficulty] && b <= calibration.factorB[difficulty])
                if (operation == Operation.DIV) assertTrue(b <= calibration.factorA[difficulty] && result <= calibration.factorB[difficulty])
            }
        }
    }
    @Test fun hiddenQuestionsHaveExactlyOneSolutionAndTruthIsCorrect() {
        val generator = Generator(Random(9))
        for (op in Operation.values()) repeat(100) {
            val q = generator.next(op, 1, hidden = true)
            val fields = q.text.split(" ")
            val a = if (fields[0] == "?") q.answer else fields[0].toInt()
            val b = if (fields[2] == "?") q.answer else fields[2].toInt()
            val result = fields[4].toInt()
            assertEquals(result, when (op) { Operation.SUM -> a + b; Operation.REST -> a - b; Operation.MULT -> a * b; Operation.DIV -> a / b })
            val truth = generator.next(op, 2, truth = true)
            assertEquals(if (truth.text == truth.solution) 1 else 0, truth.answer)
        }
    }
    @Test fun combosAndDoubleSubmissions() {
        val game = session(8)
        var score = 0
        repeat(20) { i ->
            val q = game.state
            game.submit(q.question.answer, q.token)
            game.submit(q.question.answer, q.token)
            score += (10 * Campaign.multiplier(i + 1)).toInt()
            assertEquals(i + 1, game.state.correct); assertEquals(score, game.state.score)
            game.next()
        }
        assertEquals(Phase.FINISHED, game.state.phase); assertEquals(3, game.state.stars)
        assertEquals(listOf(1.0, 1.2, 1.5, 2.0, 3.0, 5.0), listOf(0, 3, 5, 10, 15, 20).map { Campaign.multiplier(it) })
    }
    @Test fun failureResetsComboAndSurvivalEnds() {
        val game = session(7)
        repeat(8) { game.submit(game.state.question.answer, game.state.token); game.next() }
        game.submit(-1, game.state.token)
        assertEquals(0, game.state.combo); assertEquals(Phase.FINISHED, game.state.phase); assertEquals(1, game.state.stars)
    }
    @Test fun timerPauseExpirationAndStaleAnswer() {
        val clock = Clock(); val game = session(1, clock)
        clock.time += 5000; game.pause()
        assertEquals(10000L, game.state.remaining)
        clock.time += 100000; game.tick(); assertEquals(10000L, game.state.remaining)
        game.resume(); val token = game.state.token
        clock.time += 10000; game.submit(game.state.question.answer, token)
        assertEquals(1, game.state.errors.size); assertEquals(0, game.state.correct)
        game.next(); game.submit(game.state.question.answer, token)
        assertEquals(0, game.state.correct)
    }
    @Test fun memoryHidesThenExpiresAndBeginnerHasNoTimer() {
        val clock = Clock(); val game = session(5, clock)
        assertEquals(Phase.MEMORY, game.state.phase)
        game.submit(game.state.question.answer, game.state.token); assertEquals(0, game.state.correct)
        clock.time += 3000; game.tick(); assertEquals(Phase.QUESTION, game.state.phase); assertEquals(10000L, game.state.remaining)
        clock.time += 10000; game.tick(); assertEquals(1, game.state.errors.size)
        val beginner = session(0, clock); clock.time += 1000000; beginner.tick(); assertEquals(Phase.QUESTION, beginner.state.phase)
    }
    @Test fun globalTimerIncludesFeedbackAndTimeoutEnds() {
        val clock = Clock(); val game = session(4, clock)
        game.submit(game.state.question.answer, game.state.token)
        clock.time += 60000; game.tick()
        assertEquals(Phase.FINISHED, game.state.phase)
    }
    @Test fun sprintErrorsNeverCreateNegativeDebt() {
        val clock = Clock(); val game = session(4, clock)
        repeat(2) { game.submit(-1, game.state.token); game.next() }
        assertEquals(0, game.state.netCorrect)
        repeat(8) { game.submit(game.state.question.answer, game.state.token); game.next() }
        clock.time += 60000; game.tick()
        assertEquals(8, game.state.netCorrect); assertEquals(1, game.state.stars)
    }
    @Test fun bossDamageComboRageHeartsAndVictory() {
        val clock = Clock(); val game = session(9, clock)
        game.submit(game.state.question.answer, game.state.token); assertEquals(900, game.state.hp); game.next()
        clock.time += 3000; game.submit(game.state.question.answer, game.state.token); assertEquals(840, game.state.hp); game.next()
        repeat(3) { game.submit(game.state.question.answer, game.state.token); game.next() }
        assertEquals(390, game.state.hp); assertEquals(3, game.state.level.difficulty(game.state.index, game.state.hp))
        game.submit(-1, game.state.token); assertEquals(2, game.state.hearts); assertEquals(0, game.state.combo); game.next()
        while (game.state.phase != Phase.FINISHED) { game.submit(game.state.question.answer, game.state.token); game.next() }
        assertEquals(0, game.state.hp); assertEquals(2, game.state.stars)
        val loss = session(9); repeat(3) { loss.submit(-1, loss.state.token); loss.next() }; assertEquals(0, loss.state.stars)
    }
    @Test fun victoryOnLastValidAnswerAndQuestionLimitLoss() {
        val clock = Clock(); val game = session(9, clock)
        // First verify defeat at the question limit, then victory with exactly
        // enough questions to deliver the killing answer.
        val slowLevel = Campaign.levels[9].copy(questions = 1)
        val lastLoss = Session(slowLevel, clock, Generator(Random(1))); lastLoss.resume()
        lastLoss.submit(lastLoss.state.question.answer, lastLoss.state.token)
        assertEquals(Phase.FINISHED, lastLoss.state.phase); assertEquals(0, lastLoss.state.stars)
        var wonAt = 0
        while (game.state.phase != Phase.FINISHED) {
            game.submit(game.state.question.answer, game.state.token); wonAt++; game.next()
        }
        val exact = Session(Campaign.levels[9].copy(questions = wonAt), clock, Generator(Random(42)))
        exact.resume()
        repeat(wonAt) { exact.submit(exact.state.question.answer, exact.state.token); exact.next() }
        assertTrue(exact.state.won); assertEquals(3, exact.state.stars)
        val expired = session(9, clock); clock.time += 120000; expired.tick(); assertFalse(expired.state.won)
    }
    @Test fun frenzyDifficultyAndTimes() {
        val level = Campaign.levels[8]
        assertEquals(listOf(0, 1, 2, 3), listOf(0, 5, 10, 15).map { level.difficulty(it) })
        assertEquals(listOf(12000L, 10000L, 8000L, 6000L), listOf(0, 5, 10, 15).map { level.questionMillis(it) })
    }
}
