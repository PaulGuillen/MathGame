package devpaul.business.piensarapido.challenge

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BossHitTest {
    private class Clock : MonotonicClock {
        var time = 0L
        override fun now() = time
    }
    @Test fun allBossesReportActualDamageAndTheCriticalBoundary() {
        for (level in Campaign.levels.filter { it.mode == Mode.BOSS }) {
            for (delay in listOf(2999L, 3000L)) {
                val clock = Clock()
                val game = Session(level, clock, Generator(Random(31)))
                game.resume(); clock.time += delay
                val hp = game.state.hp
                game.submit(game.state.question.answer, game.state.token)
                val hit = game.state.bossHit!!
                assertEquals(hp - game.state.hp, hit.damage)
                assertEquals(delay < 3000, hit.critical)
                assertEquals(if (delay < 3000) level.critical else level.hit, hit.damage)
                assertEquals(1, hit.combo)
                assertEquals(0, hit.bonusDamage)
            }
        }
    }
    @Test fun fifthCorrectAnswerExplainsBonusWithoutChangingDamageRules() {
        val game = Session(Campaign.levels[9], Clock(), Generator(Random(33)))
        game.resume()
        repeat(5) { index ->
            game.submit(game.state.question.answer, game.state.token)
            assertEquals(index + 1, game.state.bossHit!!.combo)
            assertEquals(if (index == 4) 150 else 0, game.state.bossHit!!.bonusDamage)
            assertEquals(if (index == 4) 250 else 100, game.state.bossHit!!.damage)
            game.next(); assertNull(game.state.bossHit)
        }
    }
    @Test fun lethalHitIsCappedAndMissesResetTheStreak() {
        val game = Session(Campaign.levels[9], Clock(), Generator(Random(34)))
        game.resume()
        game.submit(game.state.question.answer, game.state.token); game.next()
        game.submit(-1, game.state.token)
        assertFalse(game.state.bossHit!!.correct)
        assertFalse(game.state.bossHit!!.critical)
        assertEquals(0, game.state.bossHit!!.damage)
        assertEquals(0, game.state.bossHit!!.combo)
        game.next()
        while (game.state.phase != Phase.FINISHED) {
            val hp = game.state.hp
            game.submit(game.state.question.answer, game.state.token)
            assertEquals(hp - game.state.hp, game.state.bossHit!!.damage)
            game.next()
        }
        assertTrue(game.state.won)
        assertEquals(50, game.state.bossHit!!.damage)
        val last = game.state.bossHit
        game.submit(0, game.state.token); game.pause(); game.resume(); game.tick()
        assertEquals(last, game.state.bossHit)
    }
    @Test fun ordinaryLevelsDoNotEmitCombatHitsAndDuplicateSubmissionsDoNotEmitAgain() {
        val ordinary = Session(Campaign.levels[0], Clock(), Generator(Random(35)))
        ordinary.resume(); ordinary.submit(ordinary.state.question.answer, ordinary.state.token)
        assertNull(ordinary.state.bossHit)
        val boss = Session(Campaign.levels[9], Clock(), Generator(Random(36)))
        boss.resume()
        val token = boss.state.token
        boss.submit(boss.state.question.answer, token)
        val hit = boss.state.bossHit
        boss.submit(0, token)
        assertEquals(hit, boss.state.bossHit)
    }
}
