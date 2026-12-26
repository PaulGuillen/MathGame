package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeDefeatView
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class ChallengeDefeatViewTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun fixture(block: (ChallengeStore) -> Unit) {
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = preferences.all.toMap()
        val identity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val animations = listOf(Settings.Global.ANIMATOR_DURATION_SCALE, Settings.Global.WINDOW_ANIMATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE)
            .associateWith { Settings.Global.getString(context.contentResolver, it) }
        fun shell(command: String) { instrumentation.uiAutomation.executeShellCommand(command).use { fd -> FileInputStream(fd.fileDescriptor).use { it.readBytes() } } }
        try {
            animations.keys.forEach { shell("settings put global $it 0") }
            preferences.edit().remove(identity).remove("scroll:$identity").commit()
            block(ChallengeStore(context, identity))
        } finally {
            preferences.edit().clear().apply { backup.forEach { (key, value) -> when (value) {
                is String -> putString(key, value); is Int -> putInt(key, value); is Long -> putLong(key, value)
                is Float -> putFloat(key, value); is Boolean -> putBoolean(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } } }.commit()
            animations.forEach { (key, value) -> shell(if (value == null) "settings delete global $key" else "settings put global $key ${value.toFloatOrNull() ?: 1f}") }
        }
    }
    private fun launch(level: Int) = ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", level))
    private fun model(activity: ChallengeActivity) = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
    private fun result(activity: ChallengeActivity): ChallengeDefeatView {
        val page = activity.findViewById<ChallengeDefeatView>(R.id.challenge_defeat)
        assertEquals(View.VISIBLE, page.visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.quest_game_scroll).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.challenge_victory).visibility)
        val container = page.parent as View
        assertEquals(container.width, page.width)
        assertEquals(container.height, page.height)
        return page
    }
    private fun lose(activity: ChallengeActivity) {
        val vm = model(activity)
        repeat(vm.state.value!!.hearts) { vm.answer(-1, vm.state.value!!.token); vm.next() }
        assertEquals(Phase.FINISHED, vm.state.value!!.phase)
        assertEquals(0, vm.state.value!!.stars)
    }
    private fun capture(name: String) {
        instrumentation.waitForIdleSync(); SystemClock.sleep(180)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()!!
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
    }

    @Test fun fullPageDefeatSurvivesRotationAndRetriesWithoutRewards() = fixture { store ->
        store.record(0, 3, 100)
        val before = store.load()
        launch(0).use { scenario ->
            scenario.onActivity { lose(it) }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val dialog = result(activity)
                assertEquals("¡Vamos de nuevo!", dialog.findViewById<TextView>(R.id.challenge_defeat_title).text.toString())
                assertEquals("3", dialog.findViewById<TextView>(R.id.challenge_defeat_errors).text.toString())
                assertEquals("0", dialog.findViewById<TextView>(R.id.challenge_defeat_correct).text.toString())
                val map = dialog.findViewById<MaterialButton>(R.id.challenge_defeat_map)
                assertEquals(0f, map.elevation); assertEquals(0f, map.translationZ); assertEquals(null, map.stateListAnimator)
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            capture("challenge-defeat-beginner.png")
            scenario.recreate(); instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                assertEquals("3", result(activity).findViewById<TextView>(R.id.challenge_defeat_errors).text.toString())
            }
            onView(withId(R.id.challenge_defeat_retry)).perform(scrollTo(), click())
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val state = model(activity).state.value!!
                assertEquals(Phase.QUESTION, state.phase); assertEquals(0, state.level.id)
                assertEquals(3, state.hearts); assertEquals(0, state.correct); assertEquals(0, state.score)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.challenge_defeat).visibility)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.challenge_options).visibility)
            }
        }
        assertEquals(before, store.load())
    }

    @Test fun bossDefeatRestoresSystemBarsAndReviewReturnsToTheResult() = fixture { store ->
        repeat(9) { store.record(it, 3, 100) }
        val before = store.load()
        launch(9).use { scenario ->
            var answer = ""
            scenario.onActivity { activity ->
                val vm = model(activity)
                while (vm.state.value!!.hp > vm.state.value!!.level.maxHp / 2) {
                    vm.answer(vm.state.value!!.question.answer, vm.state.value!!.token)
                    vm.completeBossTransition(); vm.next()
                }
                answer = vm.state.value!!.question.answer.toString()
                lose(activity)
            }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val dialog = result(activity)
                assertTrue(dialog.findViewById<TextView>(R.id.challenge_defeat_reason).text.contains("sin vidas"))
                assertTrue(activity.window.statusBarColor != 0)
                assertEquals(0, model(activity).rewardXp)
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            capture("challenge-defeat-boss.png")
            onView(withId(R.id.challenge_defeat_review)).perform(scrollTo(), click())
            onView(withText(answer)).perform(click())
            onView(withText("Continuar")).perform(click())
            onView(withText("Volver al resultado")).perform(click())
            scenario.onActivity { result(it) }
            onView(withId(R.id.challenge_defeat_map)).perform(scrollTo(), click())
            scenario.moveToState(Lifecycle.State.DESTROYED)
        }
        val after = store.load()
        assertEquals(before.xp, after.xp); assertEquals(before.gems, after.gems); assertEquals(before.chests, after.chests)
        before.best.forEach { (id, best) -> assertEquals(best, after.best[id]) }
    }

    @Test fun survivalAndInsufficientAccuracyUseTheSameStyledResult() = fixture { store ->
        launch(0).use { scenario ->
            repeat(5) { index -> scenario.onActivity { activity ->
                val vm = model(activity)
                vm.answer(if (index < 3) vm.state.value!!.question.answer else -1, vm.state.value!!.token); vm.next()
            } }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                assertEquals(1, model(activity).state.value!!.hearts)
                assertTrue(result(activity).findViewById<TextView>(R.id.challenge_defeat_reason).text.contains("faltaron aciertos"))
            }
        }
        repeat(7) { store.record(it, 3, 100) }
        val xp = store.load().xp
        launch(7).use { scenario ->
            scenario.onActivity { lose(it) }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                assertEquals("1", result(activity).findViewById<TextView>(R.id.challenge_defeat_errors).text.toString())
                assertEquals(0, model(activity).rewardXp)
            }
            onView(withId(R.id.challenge_defeat_map)).perform(scrollTo(), click())
            scenario.moveToState(Lifecycle.State.DESTROYED)
        }
        assertEquals(xp, store.load().xp)
    }
}
