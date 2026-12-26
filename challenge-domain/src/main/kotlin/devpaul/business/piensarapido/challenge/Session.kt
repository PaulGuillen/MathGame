package devpaul.business.piensarapido.challenge

interface MonotonicClock { fun now(): Long }
enum class Phase { QUESTION, MEMORY, FEEDBACK, FINISHED }
data class Mistake(val question: Question, val submitted: Int?)
data class BossHit(val id: Int, val damage: Int, val critical: Boolean, val combo: Int, val bonusDamage: Int, val correct: Boolean)
data class RoundState(
    val level: Level, val question: Question, val index: Int = 0, val correct: Int = 0,
    val errors: List<Mistake> = emptyList(), val combo: Int = 0, val score: Int = 0,
    val hp: Int = if (level.mode == Mode.BOSS) level.maxHp else 1000, val hearts: Int = level.startingHearts, val phase: Phase = Phase.QUESTION,
    val remaining: Long = 0, val elapsed: Long = 0, val questionElapsed: Long = 0,
    val paused: Boolean = true, val feedback: String = "", val token: Int = 0, val netCorrect: Int = 0,
    val bestCombo: Int = 0, val bossHit: BossHit? = null
) {
    val won get() = level.mode == Mode.BOSS && hp == 0
    val stars get() = if (hearts == 0 && level.mode != Mode.SURVIVAL) 0 else Campaign.stars(level, correct, errors.size, hearts, won, netCorrect)
}
/** All events run on the caller's serialized dispatcher. Views never own deadlines. */
class Session(private val level: Level, private val clock: MonotonicClock, private val generator: Generator) {
    private var last = clock.now()
    var state = RoundState(level, question(0, level.maxHp), remaining = if (level.mode == Mode.MEMORY) 3000 else level.questionMillis(0), phase = if (level.mode == Mode.MEMORY) Phase.MEMORY else Phase.QUESTION)
        private set
    private fun question(index: Int, hp: Int) = generator.encounter(level, index, hp)
    fun resume() { last = clock.now(); state = state.copy(paused = false) }
    fun pause() { tick(); state = state.copy(paused = true) }
    fun tick() {
        val now = clock.now()
        val delta = (now - last).coerceAtLeast(0); last = now
        if (state.paused || state.phase == Phase.FINISHED || (state.phase == Phase.FEEDBACK && !level.globalTimer)) return
        state = state.copy(elapsed = state.elapsed + delta, questionElapsed = state.questionElapsed + if (state.phase == Phase.FEEDBACK) 0 else delta)
        if (level.seconds == 0) return
        state = state.copy(remaining = (state.remaining - delta).coerceAtLeast(0))
        if (state.remaining == 0L) {
            if (state.phase == Phase.MEMORY) state = state.copy(phase = Phase.QUESTION, remaining = 10000, questionElapsed = 0)
            else if (level.globalTimer) finish() else resolve(null)
        }
    }
    fun submit(answer: Int?, token: Int) {
        tick()
        if (state.paused || state.phase != Phase.QUESTION || state.token != token) return
        resolve(answer)
    }
    private fun resolve(answer: Int?) {
        val right = answer == state.question.answer
        val combo = if (right) state.combo + 1 else 0
        val damage = if (right) (if (state.questionElapsed < 3000) level.critical else level.hit) + (if (combo % 5 == 0) 150 else 0) else 0
        val actualDamage = damage.coerceAtMost(state.hp)
        val baseDamage = if (state.questionElapsed < 3000) level.critical else level.hit
        val hit = if (level.mode == Mode.BOSS) BossHit(state.token + 1, actualDamage, right && state.questionElapsed < 3000,
            combo, if (right) (actualDamage - baseDamage).coerceAtLeast(0) else 0, right) else null
        state = state.copy(correct = state.correct + if (right) 1 else 0,
            errors = if (right) state.errors else state.errors + Mistake(state.question, answer), combo = combo,
            bestCombo = maxOf(state.bestCombo, combo), bossHit = hit,
            score = state.score + if (right) (10 * Campaign.multiplier(combo)).toInt() else 0,
            hp = if (level.mode == Mode.BOSS) (state.hp - damage).coerceAtLeast(0) else state.hp,
            hearts = (state.hearts - if (!right) 1 else 0).coerceAtLeast(0),
            phase = Phase.FEEDBACK, feedback = if (right && level.mode == Mode.BOSS) "¡Correcto!  −${damage} HP" else if (right) "¡Correcto!" else "Solución: ${state.question.solution}", token = state.token + 1,
            netCorrect = if (right) state.netCorrect + 1 else (state.netCorrect - 1).coerceAtLeast(0))
        if (state.hearts == 0 || (level.mode == Mode.BOSS && state.hp == 0) || state.index + 1 >= level.questions) finish()
    }
    fun next() {
        if (state.paused || state.phase != Phase.FEEDBACK) return
        val index = state.index + 1
        state = state.copy(index = index, question = question(index, state.hp), questionElapsed = 0,
            phase = if (level.mode == Mode.MEMORY) Phase.MEMORY else Phase.QUESTION,
            remaining = if (level.globalTimer) state.remaining else if (level.mode == Mode.MEMORY) 3000 else level.questionMillis(index), token = state.token + 1, bossHit = null)
        last = clock.now()
    }
    private fun finish() { state = state.copy(phase = Phase.FINISHED, token = state.token + 1) }
}
