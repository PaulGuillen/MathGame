package devpaul.business.piensarapido

import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.DialogFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.card.MaterialCardView
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.laderboard.LaderboardActivity
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.mul.MulDetailActivity
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.res.ResDetailActivity
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.sum.SumDetailActivity
import devpaul.business.piensarapido.activities.detaildashboard.perfil.PerfilActivity
import devpaul.business.piensarapido.ui.loading.StatsSkeletonLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OperationStatsTest {
    @Test
    fun skeletonsPreserveMeasuredCardAndButtonDimensions() {
        ActivityScenario.launch(PerfilActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                // Detached layouts exercise loading without depending on network timing.
                for ((layout, ids) in listOf(
                    R.layout.activity_perfil to listOf(
                        R.id.stats_player_skeleton,
                        R.id.stats_ranking_skeleton,
                        R.id.stats_history_skeleton
                    ),
                    R.layout.activity_stats_summary to listOf(R.id.summary_skeleton)
                )) {
                    val root = activity.layoutInflater.inflate(layout, null)
                    val width = activity.resources.displayMetrics.widthPixels
                    val height = activity.resources.displayMetrics.heightPixels
                    fun measure() {
                        root.measure(
                            View.MeasureSpec.makeMeasureSpec(
                                width,
                                View.MeasureSpec.EXACTLY
                            ), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
                        )
                        root.layout(0, 0, width, height)
                    }
                    ids.forEach { root.findViewById<StatsSkeletonLayout>(it).setLoading(false) }
                    measure()
                    val dimensions = ids.map {
                        root.findViewById<View>(it).let { view -> view.width to view.height }
                    }
                    ids.forEach { id ->
                        root.findViewById<StatsSkeletonLayout>(id).apply {
                            setLoading(true)
                            assertTrue(isLoading)
                            assertEquals(View.INVISIBLE, getChildAt(0).visibility)
                        }
                    }
                    measure()
                    assertEquals(
                        dimensions,
                        ids.map {
                            root.findViewById<View>(it).let { view -> view.width to view.height }
                        })
                    val folder =
                        File(activity.getExternalFilesDir(null), "stats-review").apply { mkdirs() }
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    root.draw(Canvas(bitmap))
                    File(
                        folder,
                        "skeleton-${if (layout == R.layout.activity_perfil) "profile" else "summary"}.png"
                    ).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bitmap.recycle()
                    ids.forEach { id ->
                        root.findViewById<StatsSkeletonLayout>(id).apply {
                            setLoading(false)
                            assertFalse(isLoading)
                            assertEquals(View.VISIBLE, getChildAt(0).visibility)
                        }
                    }
                    measure()
                    assertEquals(
                        dimensions,
                        ids.map {
                            root.findViewById<View>(it).let { view -> view.width to view.height }
                        })
                }
            }
        }
    }

    @Test
    fun profileShowsSelectableRowsAndScoresWithoutOpeningAnotherActivity() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(PerfilActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertTrue(activity.findViewById<View>(R.id.sumar_data).isSelected)
                val rows = listOf(
                    R.id.sumar_data,
                    R.id.restar_data,
                    R.id.multiplicar_data,
                    R.id.division_data
                )
                val cards = rows.map { activity.findViewById<View>(it) }
                assertEquals(1, cards.map { it.top }.distinct().size)
                cards.zipWithNext()
                    .forEach { (previous, next) -> assertTrue(next.left >= previous.right) }
                assertTrue(cards.first().width < activity.resources.displayMetrics.widthPixels / 2)
                assertTrue(activity.findViewById<View>(R.id.stats_user_name).top >= 0)
                val hero = activity.findViewById<View>(R.id.stats_score_card)
                val filter = cards.first().parent.parent as View
                assertTrue(filter.top >= hero.bottom)
                assertTrue(activity.findViewById<View>(R.id.stats_metrics).visibility == View.VISIBLE)
                assertTrue(cards.last().right <= (cards.last().parent as View).width)
                assertEquals(0, (cards.first() as MaterialCardView).strokeWidth)
                for (id in rows) {
                    activity.findViewById<View>(id).performClick()
                    assertTrue(activity.findViewById<View>(id).isSelected)
                    rows.filter { it != id }
                        .forEach { assertFalse(activity.findViewById<View>(it).isSelected) }
                    assertFalse(activity.isFinishing)
                }
                assertTrue(activity.findViewById<TextView>(R.id.stats_user_name).text.isNotBlank())
                assertEquals(null, activity.findViewById<View>(R.id.stats_player))
            }
            scenario.recreate()
            scenario.onActivity { assertTrue(it.findViewById<View>(R.id.division_data).isSelected) }
            scenario.onActivity { it.showHistoryResult(false) }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val dialog =
                    (activity.supportFragmentManager.findFragmentByTag("app_error") as DialogFragment).requireDialog()
                assertEquals(
                    activity.getString(R.string.stats_history_empty_title),
                    dialog.findViewById<TextView>(R.id.error_title).text
                )
                assertTrue(
                    dialog.findViewById<TextView>(R.id.error_message).text.contains(
                        activity.getString(
                            R.string.division_title
                        )
                    )
                )
                dialog.findViewById<View>(R.id.error_primary).performClick()
                assertFalse(activity.isFinishing)
            }
            capture("profile-rows")
            val monitor =
                Instrumentation.ActivityMonitor(LaderboardActivity::class.java.name, null, false)
            instrumentation.addMonitor(monitor)
            try {
                scenario.onActivity { it.showHistoryResult(true) }
                val summary =
                    instrumentation.waitForMonitorWithTimeout(monitor, 5000) as LaderboardActivity
                instrumentation.runOnMainSync {
                    assertEquals("Division", summary.intent.getStringExtra("type"))
                    summary.onBackPressedDispatcher.onBackPressed()
                }
                scenario.onActivity { assertTrue(it.findViewById<View>(R.id.division_data).isSelected) }
            } finally {
                instrumentation.removeMonitor(monitor)
            }
        }
    }

    @Test
    fun operationsSwitchInPlaceAndHistoryKeepsSelectionAcrossRecreation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val originalMode = AppCompatDelegate.getDefaultNightMode()
        try {
            for (mode in listOf(
                AppCompatDelegate.MODE_NIGHT_NO,
                AppCompatDelegate.MODE_NIGHT_YES
            )) {
                instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(mode) }
                ActivityScenario.launch(SumDetailActivity::class.java).use { scenario ->
                    scenario.onActivity { activity ->
                        assertTrue(activity.findViewById<View>(R.id.stats_sum).isSelected)
                        val tabs =
                            listOf(R.id.stats_sum, R.id.stats_rest, R.id.stats_mult, R.id.stats_div)
                        for (id in tabs) {
                            activity.findViewById<View>(id).performClick()
                            assertTrue(activity.findViewById<View>(id).isSelected)
                            tabs.filter { it != id }
                                .forEach { assertFalse(activity.findViewById<View>(it).isSelected) }
                        }
                        // All four cards fit on the same row, without horizontal scrolling.
                        val cards = tabs.map { activity.findViewById<View>(it) }
                        assertEquals(1, cards.map { it.top }.distinct().size)
                        assertTrue(cards.last().right <= (cards.last().parent as View).width)
                        assertEquals(
                            activity.getString(R.string.division_title),
                            activity.findViewById<TextView>(R.id.stats_operation_name).text
                        )
                    }
                    scenario.recreate()
                    scenario.onActivity { assertTrue(it.findViewById<View>(R.id.stats_div).isSelected) }
                    capture("operations-$mode")
                    val monitor = Instrumentation.ActivityMonitor(
                        LaderboardActivity::class.java.name,
                        null,
                        false
                    )
                    instrumentation.addMonitor(monitor)
                    try {
                        scenario.onActivity { it.showHistoryResult(true) }
                        val summary = instrumentation.waitForMonitorWithTimeout(
                            monitor,
                            5000
                        ) as LaderboardActivity
                        instrumentation.runOnMainSync {
                            assertEquals("Division", summary.intent.getStringExtra("type"))
                            assertEquals(
                                summary.getString(R.string.division_title),
                                summary.findViewById<MaterialToolbar>(R.id.summary_toolbar).subtitle
                            )
                        }
                        capture("summary-$mode")
                        instrumentation.runOnMainSync { summary.onBackPressedDispatcher.onBackPressed() }
                        scenario.onActivity { assertTrue(it.findViewById<View>(R.id.stats_div).isSelected) }
                    } finally {
                        instrumentation.removeMonitor(monitor)
                    }
                }
            }
            ActivityScenario.launch(ResDetailActivity::class.java).use { scenario ->
                scenario.onActivity { assertTrue(it.findViewById<View>(R.id.stats_rest).isSelected) }
            }
            val division = Intent(
                instrumentation.targetContext,
                MulDetailActivity::class.java
            ).putExtra("type", "Division")
            ActivityScenario.launch<MulDetailActivity>(division).use { scenario ->
                scenario.onActivity { assertTrue(it.findViewById<View>(R.id.stats_div).isSelected) }
            }
        } finally {
            instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(originalMode) }
        }
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        SystemClock.sleep(600)
        val folder = File(
            instrumentation.targetContext.getExternalFilesDir(null),
            "stats-review"
        ).apply { mkdirs() }
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
