package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsDifficulty
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.laderboard.LaderboardActivity
import devpaul.business.piensarapido.ui.loading.StatsSkeletonLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.TimeUnit

/** Verifies the visible filters against existing records without writing scores. */
@RunWith(AndroidJUnit4::class)
class SummaryDifficultyTest {
    @Test
    fun filtersUpdateTotalsRecordsAndKeepSelectionAcrossRecreation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val user = Firebase.auth.currentUser
        assumeNotNull(user)
        val history = Tasks.await(
            Firebase.firestore.collection("AllResultsSum")
                .whereEqualTo("userId", user!!.uid).get(Source.SERVER), 20, TimeUnit.SECONDS
        )
            .documents.mapNotNull { it.data }
        val tabs = listOf(
            R.id.summary_level_all, R.id.summary_level_easy, R.id.summary_level_medium,
            R.id.summary_level_advanced, R.id.summary_level_expert
        )
        ActivityScenario.launch<LaderboardActivity>(
            Intent(instrumentation.targetContext, LaderboardActivity::class.java)
                .putExtra("type", "Suma")
        ).use { scenario ->
            waitForSummary(scenario)
            scenario.onActivity { assertTrue(it.findViewById<View>(R.id.summary_level_all).isSelected) }
            StatsDifficulty.values().forEachIndexed { index, level ->
                val attempts =
                    history.filter { level == StatsDifficulty.ALL || StatsDifficulty.fromStored(it["level"]) == level }

                fun count(key: String) = attempts.sumOf {
                    (it[key] as? Number)?.toLong() ?: it[key]?.toString()?.toLongOrNull() ?: 0L
                }
                scenario.onActivity { activity ->
                    activity.findViewById<View>(tabs[index]).performClick()
                    assertTrue(activity.findViewById<View>(tabs[index]).isSelected)
                    assertEquals(
                        count("correctAnswers").toString(),
                        activity.findViewById<TextView>(R.id.summary_correct).text.toString()
                    )
                    assertEquals(
                        count("incorrectAnswers").toString(),
                        activity.findViewById<TextView>(R.id.summary_incorrect).text.toString()
                    )
                    assertEquals(
                        count("numberofQuestions").toString(),
                        activity.findViewById<TextView>(R.id.summary_questions).text.toString()
                    )
                    assertEquals(
                        activity.getString(R.string.stats_seconds, count("timePlayed")),
                        activity.findViewById<TextView>(R.id.summary_seconds).text.toString()
                    )
                    if (level != StatsDifficulty.ALL) {
                        val best = attempts.maxOfOrNull {
                            (it["correctAnswers"] as? Number)?.toLong() ?: 0L
                        } ?: 0L
                        assertEquals(
                            activity.getString(R.string.stats_points, best),
                            activity.findViewById<TextView>(R.id.summary_best).text.toString()
                        )
                    }
                    assertEquals(
                        if (attempts.isEmpty()) View.VISIBLE else View.GONE,
                        activity.findViewById<View>(R.id.summary_state).visibility
                    )
                }
            }
            scenario.onActivity { it.findViewById<View>(R.id.summary_level_medium).performClick() }
            scenario.recreate()
            waitForSummary(scenario)
            scenario.onActivity { assertTrue(it.findViewById<View>(R.id.summary_level_medium).isSelected) }
            SystemClock.sleep(500)
            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            val folder = File(
                instrumentation.targetContext.getExternalFilesDir(null),
                "stats-review"
            ).apply { mkdirs() }
            File(folder, "summary-medium.png").outputStream()
                .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }

    private fun waitForSummary(scenario: ActivityScenario<LaderboardActivity>) {
        val deadline = SystemClock.uptimeMillis() + 15_000
        var loading = true
        do {
            scenario.onActivity {
                loading = it.findViewById<StatsSkeletonLayout>(R.id.summary_skeleton).isLoading
            }
            if (!loading) break
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < deadline)
        assertTrue("Summary did not finish loading", !loading)
    }
}
