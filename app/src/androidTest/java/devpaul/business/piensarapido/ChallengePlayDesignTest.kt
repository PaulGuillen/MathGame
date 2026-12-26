package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeMapView
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Phase
import devpaul.business.piensarapido.ui.shell.LevelDetailSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ChallengePlayDesignTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val identity get() = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
    private fun fixture(block: (ChallengeStore) -> Unit) {
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val before = preferences.all.toMap()
        try {
            preferences.edit().remove(identity).remove("scroll:$identity").commit()
            block(ChallengeStore(context, identity))
        } finally {
            preferences.edit().clear().apply { before.forEach { (key, value) -> when (value) { is String -> putString(key, value); is Int -> putInt(key, value) } } }.commit()
        }
    }
    private fun buttons(root: ViewGroup): List<MaterialButton> = (0 until root.childCount).flatMap { index ->
        when (val view = root.getChildAt(index)) { is MaterialButton -> listOf(view); is ViewGroup -> buttons(view); else -> emptyList() }
    }
    private fun noTextInput(view: View): Boolean = view !is EditText &&
        (view !is ViewGroup || (0 until view.childCount).all { noTextInput(view.getChildAt(it)) })
    @Test fun advancedAndExpertUseSelectableAnswersInEveryWorld() = fixture { store ->
        repeat(64) { store.record(it, 3, 100) }
        for (level in Campaign.levels.filter { it.number == 3 || it.number == 4 }) {
            ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", level.id)).use { scenario ->
                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
                    val choices = buttons(activity.findViewById(R.id.challenge_options))
                    assertTrue(noTextInput(activity.window.decorView))
                    assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.challenge_options).visibility)
                    assertEquals(4, choices.size)
                    assertEquals(4, choices.map { it.text.toString() }.distinct().size)
                    choices.single { it.text.toString() == vm.state.value!!.question.answer.toString() }.performClick()
                    assertEquals(1, vm.state.value!!.correct)
                    assertEquals(Phase.FEEDBACK, vm.state.value!!.phase)
                    activity.findViewById<View>(R.id.challenge_next).performClick()
                }
                scenario.recreate()
                instrumentation.waitForIdleSync()
                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
                    val choices = buttons(activity.findViewById(R.id.challenge_options))
                    assertEquals(4, choices.size)
                    assertTrue(noTextInput(activity.window.decorView))
                    choices.first { it.text.toString() != vm.state.value!!.question.answer.toString() }.performClick()
                    assertEquals(2, vm.state.value!!.hearts)
                    assertEquals(1, vm.state.value!!.errors.size)
                    activity.findViewById<View>(R.id.challenge_next).performClick()
                }
                if (level.world == 0) {
                    SystemClock.sleep(250)
                    scenario.onActivity { capture(it.window.decorView, "challenge-select-${level.number}.png") }
                }
            }
        }
    }
    @Test fun livesAreVisibleAndThreeWrongAnswersEndTheAttempt() = fixture {
        ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 0)).use { scenario ->
            repeat(3) { index -> scenario.onActivity { activity ->
                val vm = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
                val answer = vm.state.value!!.question.answer.toString()
                buttons(activity.findViewById(R.id.challenge_options)).first { it.text.toString() != answer }.performClick()
                assertEquals(2 - index, vm.state.value!!.hearts)
                val lives = activity.findViewById<ViewGroup>(R.id.quest_lives)
                assertEquals(3, lives.childCount)
                if (index == 1) {
                    assertTrue(activity.findViewById<TextView>(R.id.challenge_status).text.contains("Última vida"))
                    capture(activity.window.decorView, "challenge-play-last-life.png")
                }
                if (index < 2) activity.findViewById<View>(R.id.challenge_next).performClick()
                else { assertEquals(Phase.FINISHED, vm.state.value!!.phase); assertEquals(0, vm.state.value!!.stars) }
            } }
        }
    }
    @Test fun survivalUsesStitchCardTimerAndFourAnswers() = fixture { store ->
        repeat(7) { store.record(it, 3, 100) }
        ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 7)).use { scenario ->
            SystemClock.sleep(350)
            scenario.onActivity {
                val state = ViewModelProvider(it).get(ChallengeViewModel::class.java).state.value!!
                assertEquals(1, state.hearts)
                assertEquals(4, buttons(it.findViewById(R.id.challenge_options)).size)
                assertEquals(View.VISIBLE, it.findViewById<View>(R.id.quest_timer_group).visibility)
                assertTrue(it.findViewById<TextView>(R.id.quest_hint).text.contains("15 preguntas"))
                capture(it.window.decorView, "challenge-play-survival.png")
            }
        }
    }
    @Test fun availableDetailRestoresAndFirstPlayLabelHasTopMargin() = fixture { store ->
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge }
            instrumentation.waitForIdleSync()
            scenario.onActivity {
                val map = it.findViewById<ChallengeMapView>(R.id.challenge_map)
                val play = (0 until map.childCount).map { index -> map.getChildAt(index) }.filterIsInstance<TextView>().single { view -> view.text.contains("JUGAR") }
                assertTrue(play.top >= 24 * it.resources.displayMetrics.density)
                capture(it.window.decorView, "challenge-map-first-spacing.png")
            }
        }
        repeat(4) { store.record(it, 3, 100) }; store.record(4, 2, 140)
        val before = store.load()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge }
            instrumentation.waitForIdleSync()
            scenario.onActivity { it.findViewById<ChallengeMapView>(R.id.challenge_map).findViewWithTag<View>(4).performClick() }
            instrumentation.waitForIdleSync(); SystemClock.sleep(350)
            scenario.onActivity {
                val sheet = it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) as LevelDetailSheet
                assertEquals("Contrarreloj", sheet.requireView().findViewById<TextView>(R.id.locked_level_title).text.toString())
                assertEquals(View.VISIBLE, sheet.requireView().findViewById<View>(R.id.level_detail_start).visibility)
            }
            val bitmap = instrumentation.uiAutomation.takeScreenshot()!!
            File(context.getExternalFilesDir(null), "challenge-detail-sprint.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
            scenario.recreate(); instrumentation.waitForIdleSync()
            scenario.onActivity {
                val sheet = it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) as LevelDetailSheet
                assertEquals("Contrarreloj", sheet.requireView().findViewById<TextView>(R.id.locked_level_title).text.toString())
                sheet.requireView().findViewById<View>(R.id.locked_level_back).performClick()
            }
        }
        assertEquals(before, store.load())
    }
    @Test fun firstThreeLevelsOpenTheSharedStitchDetail() = fixture { store ->
        repeat(2) { store.record(it, 3, 100) }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge }
            instrumentation.waitForIdleSync()
            listOf("Principiante", "Intermedio", "Avanzado").forEachIndexed { index, title ->
                scenario.onActivity { it.findViewById<ChallengeMapView>(R.id.challenge_map).findViewWithTag<View>(index).performClick() }
                instrumentation.waitForIdleSync(); SystemClock.sleep(350)
                scenario.onActivity {
                    val sheet = it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) as LevelDetailSheet
                    assertEquals(title, sheet.requireView().findViewById<TextView>(R.id.locked_level_title).text.toString())
                    assertEquals(View.VISIBLE, sheet.requireView().findViewById<View>(R.id.level_detail_start).visibility)
                }
                val bitmap = instrumentation.uiAutomation.takeScreenshot()!!
                File(context.getExternalFilesDir(null), "challenge-detail-level-${index + 1}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
                scenario.onActivity {
                    val sheet = it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) as LevelDetailSheet
                    sheet.requireView().findViewById<View>(R.id.locked_level_back).performClick()
                }
                instrumentation.waitForIdleSync()
            }
        }
    }
    private fun capture(view: View, name: String) {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
    }
}
