package devpaul.business.piensarapido.challenge

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class BestComboTest {
    @Test fun finalSummaryKeepsTheBestStreakAfterALaterMistake() {
        val game = Session(Campaign.levels[0], object : MonotonicClock { override fun now() = 0L }, Generator(Random(12)))
        game.resume()
        repeat(3) { game.submit(game.state.question.answer, game.state.token); game.next() }
        game.submit(-1, game.state.token); game.next()
        assertEquals(0, game.state.combo)
        assertEquals(3, game.state.bestCombo)
        game.submit(game.state.question.answer, game.state.token)
        assertEquals(Phase.FINISHED, game.state.phase)
        assertEquals(1, game.state.combo)
        assertEquals(3, game.state.bestCombo)
        game.pause(); game.resume()
        assertEquals(3, game.state.bestCombo)
    }

    @Test fun longerStreakReplacesEarlierBestAndANewAttemptStartsAtZero() {
        fun game() = Session(Campaign.levels[1], object : MonotonicClock { override fun now() = 0L }, Generator(Random(15)))
        val session = game().also { it.resume() }
        repeat(2) { session.submit(session.state.question.answer, session.state.token); session.next() }
        session.submit(-1, session.state.token); session.next()
        repeat(4) { session.submit(session.state.question.answer, session.state.token); session.next() }
        assertEquals(4, session.state.bestCombo)
        assertEquals(0, game().state.bestCombo)
    }
}
