package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.laderboard

import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsOperation
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsSummary
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.StatsDifficulty
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.applyStatsSystemBars
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.ui.loading.StatsSkeletonLayout
import devpaul.business.piensarapido.model.bestRecordedScore

class LaderboardActivity : AppCompatActivity() {
    private val listeners = mutableListOf<ListenerRegistration>()
    private lateinit var operation: StatsOperation
    private var summary = StatsSummary()
    private var bestScore = 0L
    private var active = false
    private var difficulty = StatsDifficulty.ALL
    private var results = emptyList<Map<String, Any>>()
    private var historyLoaded = false
    private var historyError = false
    private val levelIds = listOf(
        R.id.summary_level_all, R.id.summary_level_easy,
        R.id.summary_level_medium, R.id.summary_level_advanced, R.id.summary_level_expert
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats_summary)
        operation = StatsOperation.fromType(intent.getStringExtra("type"))
        difficulty = StatsDifficulty.values()
            .firstOrNull { it.name == savedInstanceState?.getString("difficulty") }
            ?: StatsDifficulty.ALL
        levelIds.forEachIndexed { index, id ->
            findViewById<View>(id).setOnClickListener {
                difficulty = StatsDifficulty.values()[index]
                filterResults()
            }
        }
        findViewById<MaterialToolbar>(R.id.summary_toolbar).apply {
            subtitle = getString(operation.title)
            setNavigationOnClickListener { finish() }
        }
        findViewById<PieChart>(R.id.summary_chart).apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawEntryLabels(false)
            setTouchEnabled(false)
            setDrawHoleEnabled(true)
            holeRadius = 68f
            transparentCircleRadius = 68f
            setHoleColor(Color.TRANSPARENT)
            setCenterTextColor(ContextCompat.getColor(this@LaderboardActivity, R.color.design_ink))
            setCenterTextSize(15f)
            setExtraOffsets(8f, 8f, 8f, 8f)
        }
        filterResults()
        applyStatsSystemBars()
    }

    override fun onStart() {
        super.onStart()
        active = true
        val user = Firebase.auth.currentUser
        findViewById<StatsSkeletonLayout>(R.id.summary_skeleton).setLoading(true)
        text(
            R.id.summary_student,
            user?.displayName.orEmpty().ifBlank { getString(R.string.settings_user) })
        if (user == null) {
            findViewById<StatsSkeletonLayout>(R.id.summary_skeleton).setLoading(false)
            findViewById<View>(R.id.summary_state).visibility = View.VISIBLE
            text(R.id.summary_state, getString(R.string.stats_sign_in))
            return
        }
        findViewById<View>(R.id.summary_state).visibility = View.GONE
        listeners += Firebase.firestore.collection(Constants.PATH_USERS).document(user.uid)
            .addSnapshotListener { document, _ ->
                if (!active) return@addSnapshotListener
                val name =
                    listOfNotNull(document?.getString("name"), document?.getString("lastname"))
                        .filter { it.isNotBlank() }.joinToString(" ")
                if (name.isNotBlank()) text(R.id.summary_student, name)
            }
        listeners += Firebase.firestore.collection(operation.pointsPath).document(user.uid)
            .addSnapshotListener { document, _ ->
                if (!active) return@addSnapshotListener
                bestScore = bestRecordedScore(document?.data)
                text(
                    R.id.summary_best,
                    getString(R.string.stats_points, visibleBest())
                )
            }
        listeners += Firebase.firestore.collection(operation.resultsPath)
            .whereEqualTo("userId", user.uid)
            .addSnapshotListener { result, error ->
                if (!active) return@addSnapshotListener
                findViewById<StatsSkeletonLayout>(R.id.summary_skeleton).setLoading(false)
                if (error != null) {
                    historyError = true
                    text(R.id.summary_state, getString(R.string.stats_summary_error))
                    findViewById<View>(R.id.summary_state).visibility = View.VISIBLE
                    showAppError(error)
                } else {
                    historyError = false
                    results = result?.documents.orEmpty().mapNotNull { it.data }
                    historyLoaded = true
                    filterResults()
                }
            }
    }

    override fun onStop() {
        active = false
        listeners.forEach { it.remove() }
        listeners.clear()
        super.onStop()
    }

    private fun render() {
        text(R.id.summary_correct, summary.correct.toString())
        text(R.id.summary_incorrect, summary.incorrect.toString())
        text(R.id.summary_questions, summary.questions.toString())
        text(R.id.summary_seconds, getString(R.string.stats_seconds, summary.seconds))
        text(R.id.summary_best, getString(R.string.stats_points, visibleBest()))
        val chart = findViewById<PieChart>(R.id.summary_chart)
        val empty = summary.correct + summary.incorrect == 0L
        val entries = if (empty) listOf(PieEntry(1f)) else listOf(
            PieEntry(summary.correct.toFloat()), PieEntry(summary.incorrect.toFloat())
        )
        val dataset = PieDataSet(entries, "").apply {
            colors = if (empty) listOf(
                ContextCompat.getColor(
                    this@LaderboardActivity,
                    R.color.design_outline
                )
            ) else listOf(
                ContextCompat.getColor(this@LaderboardActivity, R.color.design_success),
                ContextCompat.getColor(this@LaderboardActivity, R.color.design_error_container)
            )
            setDrawValues(false)
            sliceSpace = 0f
        }
        val percentage = getString(R.string.stats_accuracy_value, summary.accuracy)
        chart.centerText =
            SpannableString(percentage + "\n" + getString(R.string.stats_accuracy)).apply {
                setSpan(
                    RelativeSizeSpan(2f),
                    0,
                    percentage.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        chart.contentDescription = getString(
            R.string.stats_chart_accessibility,
            summary.accuracy,
            summary.correct,
            summary.incorrect
        )
        chart.data = PieData(dataset)
        chart.invalidate()
    }

    private fun text(id: Int, value: String) {
        findViewById<TextView>(id).text = value
    }

    private fun visibleBest() =
        if (difficulty == StatsDifficulty.ALL) maxOf(bestScore, summary.best) else summary.best

    private fun filterResults() {
        levelIds.forEachIndexed { index, id ->
            findViewById<TextView>(id).apply {
                isSelected = StatsDifficulty.values()[index] == difficulty
                setTextColor(
                    ContextCompat.getColor(
                        this@LaderboardActivity,
                        if (isSelected) R.color.design_on_primary else R.color.design_muted
                    )
                )
            }
        }
        summary = StatsSummary.fromResults(results, difficulty)
        if (historyError) {
            text(R.id.summary_state, getString(R.string.stats_summary_error))
            findViewById<View>(R.id.summary_state).visibility = View.VISIBLE
        } else if (historyLoaded) {
            val empty =
                results.none { difficulty == StatsDifficulty.ALL || StatsDifficulty.fromStored(it["level"]) == difficulty }
            text(
                R.id.summary_state,
                getString(if (difficulty == StatsDifficulty.ALL) R.string.stats_summary_empty else R.string.stats_summary_level_empty)
            )
            findViewById<View>(R.id.summary_state).visibility =
                if (empty) View.VISIBLE else View.GONE
        }
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("difficulty", difficulty.name)
        super.onSaveInstanceState(outState)
    }
}
