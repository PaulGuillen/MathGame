package devpaul.business.piensarapido

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.android.material.button.MaterialButton
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.LevelActivity
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ChallengeFlowTest {
    private fun answerButtons(group: ViewGroup): List<MaterialButton> = (0 until group.childCount).flatMap { index ->
        when (val child = group.getChildAt(index)) {
            is MaterialButton -> listOf(child)
            is ViewGroup -> answerButtons(child)
            else -> emptyList()
        }
    }
    @Test fun rotationBackgroundAndFullBeginnerRound() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Preserve existing real progress, including guests, after the test.
        val prefs = context.getSharedPreferences("challenge_campaign_v1", Context.MODE_PRIVATE)
        val backup = prefs.all.toMap()
        try {
            ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 0)).use { scenario ->
                var expression = ""; var correct = 0
                scenario.onActivity {
                    val vm = ViewModelProvider(it).get(ChallengeViewModel::class.java)
                    expression = vm.state.value!!.question.text
                }
                scenario.recreate()
                scenario.onActivity {
                    val vm = ViewModelProvider(it).get(ChallengeViewModel::class.java)
                    assertEquals(expression, vm.state.value!!.question.text)
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.moveToState(Lifecycle.State.RESUMED)
                repeat(5) { index ->
                    scenario.onActivity {
                        val vm = ViewModelProvider(it).get(ChallengeViewModel::class.java)
                        val answer = vm.state.value!!.question.answer.toString()
                        val options = it.findViewById<LinearLayout>(R.id.challenge_options)
                        answerButtons(options).first { b -> b.text.toString() == answer }.performClick()
                        assertEquals(index + 1, vm.state.value!!.correct)
                        if (index < 4) it.findViewById<MaterialButton>(R.id.challenge_next).performClick()
                        else { correct = vm.state.value!!.correct; assertEquals(Phase.FINISHED, vm.state.value!!.phase); assertEquals(3, vm.state.value!!.stars) }
                    }
                }
                scenario.recreate()
                scenario.onActivity { assertEquals(correct, ViewModelProvider(it).get(ChallengeViewModel::class.java).state.value!!.correct) }
            }
        } finally {
            prefs.edit().clear().apply {
                backup.forEach { (key, value) -> when (value) { is String -> putString(key, value); is Int -> putInt(key, value) } }
            }.commit()
        }
    }
    @Test fun localStorageIdentityIsolationAndReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "instrumentation-profile-${System.nanoTime()}"
        val first = ChallengeStore(context, key)
        val second = ChallengeStore(context, "$key-other")
        try {
            first.record(2, 1, 50); first.claim(2); first.claim(2)
            val reloaded = ChallengeStore(context, key).load()
            assertEquals(25, reloaded.xp); assertEquals(10, reloaded.gems); assertEquals(0, second.load().xp)
            first.record(2, 3, 10)
            assertEquals(75, first.load().xp); assertEquals(50, first.load().best[2]!!.score)
        } finally { context.getSharedPreferences("challenge_campaign_v1", 0).edit().remove(key).remove("$key-other").commit() }
    }
    @Test fun timedQuestionSurvivesRotationAndBackground() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val prefs = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = prefs.all.toMap()
        val identity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        try {
            ChallengeStore(context, identity).record(0, 1, 10)
            ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 1)).use { scenario ->
                var question = ""; var remaining = 0L
                SystemClock.sleep(1100)
                scenario.onActivity {
                    val state = ViewModelProvider(it).get(ChallengeViewModel::class.java).state.value!!
                    question = state.question.text; assertTrue(state.remaining < 15000)
                }
                scenario.recreate()
                scenario.onActivity { assertEquals(question, ViewModelProvider(it).get(ChallengeViewModel::class.java).state.value!!.question.text) }
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.onActivity {
                    val state = ViewModelProvider(it).get(ChallengeViewModel::class.java).state.value!!
                    remaining = state.remaining; assertTrue(state.paused)
                    assertEquals("Partida en pausa", it.findViewById<TextView>(R.id.challenge_question).text.toString())
                }
                SystemClock.sleep(1200)
                scenario.moveToState(Lifecycle.State.RESUMED)
                scenario.onActivity {
                    val state = ViewModelProvider(it).get(ChallengeViewModel::class.java).state.value!!
                    assertEquals(question, state.question.text)
                    assertTrue(remaining - state.remaining < 500)
                }
            }
        } finally {
            prefs.edit().clear().apply { backup.forEach { (key, value) -> when (value) { is String -> putString(key, value); is Int -> putInt(key, value) } } }.commit()
        }
    }
    @Test fun shellMapAndPracticeShortcut() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            scenario.onActivity {
                val map = it.findViewById<ViewGroup>(R.id.challenge_map)
                assertEquals(10, (0 until map.childCount).count { index -> map.getChildAt(index).contentDescription?.startsWith("Nivel ") == true })
                val view = it.window.decorView
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(it.getExternalFilesDir(null), "challenge-map.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
                it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_home
            }
        }
    }
    @Test fun practiceShortcutOpensChallengeTab() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        context.startActivity(Intent(context, LevelActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        SystemClock.sleep(800)
        instrumentation.runOnMainSync {
            val level = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<LevelActivity>().single()
            level.findViewById<MaterialButton>(R.id.game_challenge).performClick()
        }
        SystemClock.sleep(800)
        instrumentation.runOnMainSync {
            val main = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<MainActivity>().single()
            assertEquals(R.id.nav_challenge, main.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId)
            val map = main.findViewById<ViewGroup>(R.id.challenge_map)
            assertEquals(10, (0 until map.childCount).count { index -> map.getChildAt(index).contentDescription?.startsWith("Nivel ") == true })
            main.finish()
        }
    }
}
