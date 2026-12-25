package devpaul.business.piensarapido.model

internal fun scoreValue(value: Any?): Long = when (value) {
    is Number -> value.toLong()
    is String -> value.substringBefore('\r').substringBefore('\n')
        .trim().removeSuffix("puntos").trim().toLongOrNull() ?: 0L

    else -> 0L
}.coerceAtLeast(0L)

internal fun bestRecordedScore(data: Map<String, Any>?): Long = maxOf(
    scoreValue(data?.get("bestPoints")),
    scoreValue(data?.get("correctAnswers")),
    scoreValue(data?.get("lastTry"))
)

internal data class ScoreRecord(val best: Long, val isNewRecord: Boolean)

internal fun nextScoreRecord(roundScore: Long, storedBest: Long, historyBest: Long): ScoreRecord {
    val previous = maxOf(0L, storedBest, historyBest)
    return ScoreRecord(maxOf(previous, roundScore), roundScore > previous)
}
