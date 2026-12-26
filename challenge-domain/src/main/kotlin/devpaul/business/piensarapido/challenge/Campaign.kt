package devpaul.business.piensarapido.challenge

import kotlin.random.Random

private const val MAX_CHALLENGE_OPERAND = 99

enum class Operation(val symbol: String) { SUM("+"), REST("−"), MULT("×"), DIV("÷") }
enum class Mode { BEGINNER, INTERMEDIATE, ADVANCED, EXPERT, SPRINT, MEMORY, HIDDEN, SURVIVAL, FRENZY, BOSS }
data class World(val name: String, val boss: String, val operation: Operation? = null)
data class Level(val id: Int, val world: Int, val number: Int, val mode: Mode, val questions: Int, val seconds: Int) {
    val startingHearts get() = if (mode == Mode.SURVIVAL) 1 else 3
    val maxHp get() = when (world) { 1 -> 1200; 2 -> 1500; 3 -> 1800; 4 -> 2000; 5 -> 2400; 6 -> 3000; else -> 1000 }
    val hit get() = when (world) { 1 -> 75; 2 -> 90; 3 -> 110; 4 -> 120; 5 -> 145; 6 -> 180; else -> 60 }
    val critical get() = when (world) { 1 -> 120; 2 -> 150; 3 -> 180; 4 -> 200; 5 -> 240; 6 -> 300; else -> 100 }
    val globalTimer get() = mode == Mode.SPRINT || mode == Mode.BOSS
    fun difficulty(index: Int, hp: Int = maxHp) = when (mode) {
        Mode.BEGINNER -> 0
        Mode.ADVANCED, Mode.SURVIVAL -> 2
        Mode.EXPERT -> 3
        Mode.FRENZY -> (index / 5).coerceAtMost(3)
        Mode.BOSS -> if (hp <= maxHp / 2) 3 else 2
        else -> 1
    }
    fun questionMillis(index: Int): Long = (if (mode == Mode.FRENZY) listOf(12, 10, 8, 6)[index / 5] else seconds) * 1000L
}
object Campaign {
    val worlds = listOf(World("Valle de los números", "Sumatron", Operation.SUM), World("Desierto perdido", "Minus", Operation.REST), World("Volcán matemático", "Multiplex", Operation.MULT), World("Reino de hielo", "Divisor", Operation.DIV),
        World("Tormenta numérica", "Voltrix"), World("Reino del caos", "Caosión"),
        World("Olimpo matemático", "Áureon"))
    val levels = worlds.indices.flatMap { world -> Mode.values().mapIndexed { i, mode ->
        Level(world * 10 + i, world, i + 1, mode, listOf(5, 10, 10, 15, Int.MAX_VALUE, 10, 10, 15, 20, 20)[i], listOf(0, 15, 12, 10, 60, 10, 12, 8, 12, 120)[i])
    } }
    fun stars(level: Level, correct: Int, errors: Int, hearts: Int = 0, won: Boolean = false, sprintNet: Int = (correct - errors).coerceAtLeast(0)): Int = when (level.mode) {
        Mode.BOSS -> if (won) hearts else 0
        Mode.SPRINT -> thresholds(sprintNet, 8, 12, 16)
        Mode.SURVIVAL -> thresholds(correct, 8, 12, 15)
        else -> thresholds(correct * 100, level.questions * 70, level.questions * 85, level.questions * 100)
    }
    private fun thresholds(value: Int, one: Int, two: Int, three: Int) = when { value >= three -> 3; value >= two -> 2; value >= one -> 1; else -> 0 }
    fun multiplier(combo: Int) = when { combo >= 20 -> 5.0; combo >= 15 -> 3.0; combo >= 10 -> 2.0; combo >= 5 -> 1.5; combo >= 3 -> 1.2; else -> 1.0 }
    fun nextCombo(combo: Int) = listOf(3, 5, 10, 15, 20).firstOrNull { it > combo }
}
data class Best(val stars: Int = 0, val score: Int = 0)
data class Progress(val best: Map<Int, Best> = emptyMap(), val chests: Set<Int> = emptySet()) {
    val xp get() = best.values.sumOf { it.stars } * 25
    val gems get() = chests.sumOf { chestReward(it) }
    fun worldStars(world: Int) = (world * 10 until world * 10 + 10).sumOf { best[it]?.stars ?: 0 }
    fun missing(level: Level): String? {
        if (level.world > 0 && (best[level.world * 10 - 1]?.stars ?: 0) == 0) return "Derrota a ${Campaign.worlds[level.world - 1].boss} en el mundo anterior."
        if (level.number == 10) {
            val passed = (level.world * 10 until level.id).count { (best[it]?.stars ?: 0) > 0 }
            val stars = (level.world * 10 until level.id).sumOf { best[it]?.stars ?: 0 }
            if (passed < 9 || stars < 20) return "Necesitas aprobar ${9 - passed} niveles más y conseguir ${(20 - stars).coerceAtLeast(0)} estrellas más (20 de 27)."
        } else if (level.number > 1 && (best[level.id - 1]?.stars ?: 0) == 0) return "Aprueba el nivel ${level.number - 1} de este mundo con al menos una estrella."
        return null
    }
    fun record(id: Int, stars: Int, score: Int): Progress {
        val old = best[id] ?: Best()
        return copy(best = best + (id to Best(maxOf(old.stars, stars), maxOf(old.score, score))))
    }
    fun claim(id: Int): Progress = if ((best[id]?.stars ?: 0) > 0 && chestReward(id) > 0) copy(chests = chests + id) else this
    companion object { fun chestReward(id: Int) = when (id % 10 + 1) { 3 -> 10; 7 -> 20; 10 -> 50; else -> 0 } }
}
data class Question(val text: String, val answer: Int, val options: List<Int>, val solution: String, val boolean: Boolean = false)
data class Calibration(val maximum: List<Int> = listOf(9, 99, 999, 9999), val factorA: List<Int> = listOf(5, 10, 25, 99), val factorB: List<Int> = listOf(5, 10, 12, 25))
class Generator(private val random: Random = Random.Default, private val calibration: Calibration = Calibration()) {
    private var previous = ""
    fun encounter(level: Level, index: Int, hp: Int): Question {
        val difficulty = level.difficulty(index, hp)
        val boss = level.mode == Mode.BOSS
        val hidden = level.mode == Mode.HIDDEN
        val fixed = Campaign.worlds[level.world].operation
        if (fixed != null) return next(fixed, difficulty, hidden || (boss && index % 3 == 2), boss && index % 3 == 1)
        val operation = Operation.values()[(index + level.id) % 4]
        if (hidden || (level.world == 4 && !boss) || (level.world == 6 && !boss && index % 2 == 0)) {
            return next(operation, difficulty, hidden)
        }
        return combined(level.world, difficulty, index)
    }

    // Bound evaluated factors too: parentheses must not create a three-digit multiplier.
    private fun combined(world: Int, difficulty: Int, index: Int): Question {
        val kind = (index + world - 4) % 4
        val limitA = calibration.factorA[difficulty].coerceAtMost(MAX_CHALLENGE_OPERAND)
        val limitB = calibration.factorB[difficulty].coerceAtMost(MAX_CHALLENGE_OPERAND)
        while (true) {
            val aLimit = when (kind) {
                0 -> limitA.coerceAtMost(MAX_CHALLENGE_OPERAND - 2)
                1, 3 -> limitA.coerceAtMost(MAX_CHALLENGE_OPERAND / 2)
                else -> limitA
            }
            val a = random.nextInt(2, aLimit + 1)
            val bLimit = when (kind) {
                0 -> limitB.coerceAtMost(MAX_CHALLENGE_OPERAND - a)
                1 -> limitB.coerceAtMost(MAX_CHALLENGE_OPERAND / a)
                else -> limitB
            }
            val b = random.nextInt(2, bLimit + 1)
            val cLimit = (5 + difficulty * 2).coerceAtMost(if (kind == 3) MAX_CHALLENGE_OPERAND / a else MAX_CHALLENGE_OPERAND)
            val c = random.nextInt(2, cLimit + 1)
            val (expression, answer) = when (kind) {
                0 -> "($a + $b) × $c" to (a + b) * c
                1 -> "(${a * b} ÷ $b) + $c" to a + c
                2 -> "(${a + b} − $b) × $c" to a * c
                else -> "(${a * c} ÷ $c) × $b" to a * b
            }
            val solution = "$expression = $answer"
            if (solution == previous) continue
            previous = solution
            val options = listOf(answer, answer + 1, answer + c, answer - 1).shuffled(random)
            return Question("$expression = ?", answer, options, solution)
        }
    }

    fun next(operation: Operation, difficulty: Int, hidden: Boolean = false, truth: Boolean = false): Question {
        var q: Question
        do {
            val additive = operation == Operation.SUM || operation == Operation.REST
            val limitA = if (additive) calibration.maximum[difficulty] else calibration.factorA[difficulty].coerceAtMost(MAX_CHALLENGE_OPERAND)
            val limitB = if (additive) calibration.maximum[difficulty] else calibration.factorB[difficulty].coerceAtMost(MAX_CHALLENGE_OPERAND)
            var (a, b) = if (operation == Operation.DIV) {
                // Build an exact division whose displayed dividend also fits in two digits.
                val quotient = random.nextInt(1, limitB + 1)
                val divisor = random.nextInt(1, limitA.coerceAtMost(MAX_CHALLENGE_OPERAND / quotient) + 1)
                divisor * quotient to divisor
            } else random.nextInt(1, limitA + 1) to random.nextInt(1, limitB + 1)
            if (operation == Operation.REST && b > a) { val temp = a; a = b; b = temp }
            val result = when (operation) { Operation.SUM -> a + b; Operation.REST -> a - b; Operation.MULT -> a * b; Operation.DIV -> a / b }
            val expression = "$a ${operation.symbol} $b"
            val missingFirst = random.nextBoolean()
            val answer = if (hidden) { if (missingFirst) a else b } else result
            val solution = "$expression = $result"
            val candidates = mutableSetOf(answer)
            while (candidates.size < 4) candidates.add((answer + random.nextInt(-10, 11)).coerceAtLeast(0))
            q = if (truth) {
                val trueStatement = random.nextBoolean()
                Question("$expression = ${if (trueStatement) result else result + random.nextInt(1, 10)}", if (trueStatement) 1 else 0, listOf(1, 0), solution, true)
            } else Question(if (hidden) "${if (missingFirst) "?" else a} ${operation.symbol} ${if (missingFirst) b else "?"} = $result" else "$expression = ?", answer, candidates.shuffled(random), solution)
        } while (q.solution == previous)
        previous = q.solution
        return q
    }
}
