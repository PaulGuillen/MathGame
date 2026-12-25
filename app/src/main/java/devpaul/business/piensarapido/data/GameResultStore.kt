package devpaul.business.piensarapido.data

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import devpaul.business.piensarapido.model.Points
import devpaul.business.piensarapido.model.ScoreRecord
import devpaul.business.piensarapido.model.bestRecordedScore
import devpaul.business.piensarapido.model.nextScoreRecord
import devpaul.business.piensarapido.model.scoreValue

/** Saves the latest attempt and its history entry together without reducing the account record. */
internal object GameResultStore {
    fun save(
        database: FirebaseFirestore,
        pointsPath: String,
        historyPath: String,
        result: Points
    ): Task<ScoreRecord> {
        val userId = requireNotNull(result.userId).also { require(it.isNotBlank()) }
        val latest = database.collection(pointsPath).document(userId)
        val history = database.collection(historyPath)
        val attempt = history.document()
        val roundScore = result.correctAnswers?.toLong() ?: scoreValue(result.lastTry)
        // Recover records from older versions that overwrote bestPoints with a lower local value.
        return history.whereEqualTo("userId", userId).get().continueWithTask { task ->
            if (!task.isSuccessful) throw (task.exception
                ?: IllegalStateException("History could not be loaded"))
            val historyBest = task.result.documents.maxOfOrNull { bestRecordedScore(it.data) } ?: 0L
            database.runTransaction { transaction ->
                val stored = transaction.get(latest)
                val score = nextScoreRecord(roundScore, bestRecordedScore(stored.data), historyBest)
                result.bestPoints = score.best.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                transaction.set(latest, result)
                transaction.set(attempt, result)
                score
            }
        }
    }
}
