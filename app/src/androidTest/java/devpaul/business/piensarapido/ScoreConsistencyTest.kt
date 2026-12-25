package devpaul.business.piensarapido

import android.os.Bundle
import android.os.SystemClock
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsOperation
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.scoreText
import devpaul.business.piensarapido.model.bestRecordedScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/** Read-only check against the signed-in account; never creates or changes game results. */
@RunWith(AndroidJUnit4::class)
class ScoreConsistencyTest {
    @Test
    fun playerCardAndOwnRankingMatchTheHistoricalMaximum() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val user = Firebase.auth.currentUser
            assumeNotNull(user)
            val operation = StatsOperation.SUM
            val latest = Tasks.await(
                Firebase.firestore.collection(operation.pointsPath)
                    .document(user!!.uid).get(Source.SERVER), 20, TimeUnit.SECONDS
            )
            val history = Tasks.await(
                Firebase.firestore.collection(operation.resultsPath)
                    .whereEqualTo("userId", user.uid).get(Source.SERVER), 20, TimeUnit.SECONDS
            )
            val expectedBest = maxOf(
                bestRecordedScore(latest.data),
                history.documents.maxOfOrNull { bestRecordedScore(it.data) } ?: 0L)
            val expectedLast = scoreText(latest.get("lastTry"))
            scenario.onActivity {
                it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId =
                    R.id.nav_stats
            }
            instrumentation.waitForIdleSync()
            var cardBest = ""
            var lastAttempt = ""
            var rankingBest: String? = null
            val deadline = SystemClock.uptimeMillis() + 15_000L
            do {
                scenario.onActivity { activity ->
                    cardBest = activity.findViewById<TextView>(R.id.stats_best).text.toString()
                    lastAttempt = activity.findViewById<TextView>(R.id.stats_last).text.toString()
                    val ranking = activity.findViewById<RecyclerView>(R.id.stats_ranking)
                    for (index in 0 until ranking.childCount) {
                        val row = ranking.getChildAt(index)
                        if (row.findViewById<TextView>(R.id.ranking_name).text.toString()
                                .endsWith("(Tú)")
                        ) {
                            rankingBest =
                                row.findViewById<TextView>(R.id.ranking_points).text.toString()
                        }
                    }
                }
                if (cardBest == expectedBest.toString() && (rankingBest == expectedBest.toString() || !latest.exists())) break
                SystemClock.sleep(100)
            } while (SystemClock.uptimeMillis() < deadline)
            assertEquals(expectedLast, lastAttempt)
            assertEquals(expectedBest.toString(), cardBest)
            if (latest.exists()) assertEquals(expectedBest.toString(), rankingBest)
            assertTrue(expectedBest >= 0L)
            instrumentation.sendStatus(0, Bundle().apply {
                putString(
                    "score_consistency",
                    "history_records=${history.size()}, latest=$lastAttempt, best=$cardBest, ranking=$rankingBest"
                )
            })
        }
    }
}
