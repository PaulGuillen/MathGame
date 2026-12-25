package devpaul.business.piensarapido

import android.app.Dialog
import android.animation.ValueAnimator
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ScrollView
import android.widget.FrameLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.filters.SdkSuppress
import devpaul.business.piensarapido.activities.detaildashboard.perfil.PerfilActivity
import devpaul.business.piensarapido.ui.loading.StatsSkeletonLayout
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Collections

/** Repeatable rendering workload; no sample scores are written to Firebase. */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 24)
class UiPerformanceTest {
    @Test
    fun measureStatsRendering() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val label = InstrumentationRegistry.getArguments().getString("perfLabel", "run")
        val handlerThread = HandlerThread("frame-measurements").apply { start() }
        val phases = JSONArray()
        try {
            ActivityScenario.launch(PerfilActivity::class.java).use { scenario ->
                SystemClock.sleep(1200)
                lateinit var activityWindow: Window
                var refreshRate = 60f
                scenario.onActivity {
                    activityWindow = it.window
                    refreshRate = it.windowManager.defaultDisplay.refreshRate
                }
                val budget = 1000.0 / refreshRate
                val switching = Frames(activityWindow, Handler(handlerThread.looper), budget)
                instrumentation.runOnMainSync { switching.start() }
                val inputTimes = mutableListOf<Double>()
                repeat(24) { index ->
                    scenario.onActivity { activity ->
                        val start = System.nanoTime()
                        activity.findViewById<View>(
                            listOf(
                                R.id.sumar_data,
                                R.id.restar_data,
                                R.id.multiplicar_data,
                                R.id.division_data
                            )[index % 4]
                        ).performClick()
                        inputTimes += (System.nanoTime() - start) / 1_000_000.0
                    }
                    SystemClock.sleep(180)
                }
                instrumentation.runOnMainSync { switching.stop() }
                SystemClock.sleep(120)
                phases.put(
                    switching.report("operation_switching")
                        .put("click_handler_p95_ms", percentile(inputTimes, .95))
                )

                for ((layout, ids, phase) in listOf(
                    Triple(
                        R.layout.activity_perfil,
                        listOf(R.id.stats_player_skeleton, R.id.stats_ranking_skeleton),
                        "profile_skeleton"
                    ),
                    Triple(
                        R.layout.activity_stats_summary,
                        listOf(R.id.summary_skeleton),
                        "summary_skeleton"
                    )
                )) {
                    lateinit var preview: Dialog
                    lateinit var root: View
                    lateinit var frames: Frames
                    scenario.onActivity { activity ->
                        root = activity.layoutInflater.inflate(layout, null)
                        ids.forEach { root.findViewById<StatsSkeletonLayout>(it).setLoading(true) }
                        preview = Dialog(activity).apply {
                            setContentView(root)
                            show()
                            window!!.setLayout(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            window!!.setDimAmount(0f)
                        }
                        frames = Frames(preview.window!!, Handler(handlerThread.looper), budget)
                    }
                    SystemClock.sleep(700)
                    instrumentation.runOnMainSync { frames.start() }
                    SystemClock.sleep(2400)
                    val scroll = findScroll(root)
                    repeat(8) { index ->
                        instrumentation.runOnMainSync {
                            scroll?.smoothScrollTo(
                                0,
                                if (index % 2 == 0) root.height else 0
                            )
                        }
                        SystemClock.sleep(180)
                    }
                    instrumentation.runOnMainSync { frames.stop() }
                    SystemClock.sleep(120)
                    val phaseReport = frames.report(phase)
                    assertTrue(
                        "No render frames collected for $phase",
                        phaseReport.getInt("frames") >= 10
                    )
                    phaseReport.put("process_pss_kb", Debug.getPss())
                    phases.put(phaseReport)
                    instrumentation.runOnMainSync { preview.dismiss() }
                }

                // A tiny animated view provides a control for the emulator's rendering overhead.
                lateinit var control: Dialog
                lateinit var controlAnimation: ValueAnimator
                lateinit var controlFrames: Frames
                scenario.onActivity { activity ->
                    val box = View(activity).apply { setBackgroundColor(0xff8bc34a.toInt()) }
                    val content = FrameLayout(activity).apply {
                        setBackgroundColor(0xffffffff.toInt())
                        addView(box, FrameLayout.LayoutParams(100, 100))
                    }
                    control = Dialog(activity).apply {
                        setContentView(content)
                        show()
                        window!!.setLayout(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        window!!.setDimAmount(0f)
                    }
                    controlAnimation = ValueAnimator.ofFloat(0f, 200f).apply {
                        duration = 1400
                        repeatCount = ValueAnimator.INFINITE
                        addUpdateListener { box.translationX = it.animatedValue as Float }
                        start()
                    }
                    controlFrames = Frames(control.window!!, Handler(handlerThread.looper), budget)
                }
                SystemClock.sleep(700)
                instrumentation.runOnMainSync { controlFrames.start() }
                SystemClock.sleep(3000)
                instrumentation.runOnMainSync {
                    controlFrames.stop()
                    controlAnimation.cancel()
                    control.dismiss()
                }
                SystemClock.sleep(120)
                phases.put(controlFrames.report("simple_animated_control"))
                val report = JSONObject().put("label", label).put("device", Build.MODEL)
                    .put("sdk", Build.VERSION.SDK_INT).put("refresh_hz", refreshRate)
                    .put("build", "debug, emulator").put("phases", phases)
                val folder = File(
                    instrumentation.targetContext.getExternalFilesDir(null),
                    "performance"
                ).apply { mkdirs() }
                File(folder, "$label.json").writeText(report.toString(2))
                instrumentation.sendStatus(
                    0,
                    Bundle().apply { putString("performance", report.toString()) })
            }
        } finally {
            handlerThread.quitSafely()
        }
    }

    private fun findScroll(view: View): ScrollView? {
        if (view is ScrollView) return view
        if (view is ViewGroup) for (index in 0 until view.childCount) {
            findScroll(view.getChildAt(index))?.let { return it }
        }
        return null
    }

    private class Frames(
        private val window: Window,
        private val handler: Handler,
        private val budget: Double
    ) {
        private val total = Collections.synchronizedList(mutableListOf<Double>())
        private val draw = Collections.synchronizedList(mutableListOf<Double>())
        private val layout = Collections.synchronizedList(mutableListOf<Double>())
        private var dropped = 0
        private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, lost ->
            if (metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 0L) {
                total += metrics.getMetric(FrameMetrics.TOTAL_DURATION) / 1_000_000.0
                draw += metrics.getMetric(FrameMetrics.DRAW_DURATION) / 1_000_000.0
                layout += metrics.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION) / 1_000_000.0
                dropped += lost
            }
        }

        fun start() {
            window.addOnFrameMetricsAvailableListener(listener, handler)
        }

        fun stop() {
            window.removeOnFrameMetricsAvailableListener(listener)
        }

        fun report(name: String): JSONObject {
            val samples = synchronized(total) { total.toList() }
            return JSONObject().put("phase", name).put("frames", samples.size)
                .put("frame_budget_ms", budget).put("p50_ms", percentile(samples, .50))
                .put("p95_ms", percentile(samples, .95)).put("max_ms", samples.maxOrNull() ?: 0)
                .put(
                    "over_budget_percent",
                    if (samples.isEmpty()) 0.0 else 100.0 * samples.count { it > budget } / samples.size)
                .put("draw_p95_ms", synchronized(draw) { percentile(draw.toList(), .95) })
                .put("layout_p95_ms", synchronized(layout) { percentile(layout.toList(), .95) })
                .put("dropped_metric_reports", dropped)
        }
    }

    companion object {
        private fun percentile(values: List<Double>, fraction: Double): Double =
            values.sorted()
                .let { if (it.isEmpty()) 0.0 else it[((it.size - 1) * fraction).toInt()] }
    }
}
