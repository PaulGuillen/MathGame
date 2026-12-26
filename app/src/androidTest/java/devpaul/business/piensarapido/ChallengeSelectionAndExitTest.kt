package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.google.android.material.button.MaterialButton
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.challenge.ChallengeMapView
import devpaul.business.piensarapido.challenge.ChallengeMapHeader
import devpaul.business.piensarapido.challenge.Progress
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.LeaveChallengeDialog
import devpaul.business.piensarapido.challenge.Mode
import devpaul.business.piensarapido.challenge.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class ChallengeSelectionAndExitTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun fixture(block: (ChallengeStore) -> Unit) {
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = preferences.all.toMap()
        val identity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val animations = listOf(Settings.Global.ANIMATOR_DURATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE, Settings.Global.WINDOW_ANIMATION_SCALE)
            .associateWith { Settings.Global.getString(context.contentResolver, it) }
        fun shell(command: String) {
            instrumentation.uiAutomation.executeShellCommand(command).use { descriptor -> FileInputStream(descriptor.fileDescriptor).use { it.readBytes() } }
        }
        try {
            animations.keys.forEach { shell("settings put global $it 0") }
            preferences.edit().remove(identity).remove("scroll:$identity").commit()
            block(ChallengeStore(context, identity))
        } finally {
            preferences.edit().clear().apply { backup.forEach { (key, value) -> when (value) {
                is String -> putString(key, value)
                is Int -> putInt(key, value)
                is Long -> putLong(key, value)
                is Float -> putFloat(key, value)
                is Boolean -> putBoolean(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } } }.commit()
            animations.forEach { (key, value) -> shell(if (value == null) "settings delete global $key" else "settings put global $key ${value.toFloatOrNull() ?: 1f}") }
        }
    }
    private fun model(activity: ChallengeActivity) = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
    private fun descendants(view: View): List<View> = listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { descendants(view.getChildAt(it)) } else emptyList()
    private fun choices(activity: ChallengeActivity) = descendants(activity.findViewById(R.id.challenge_options)).filterIsInstance<MaterialButton>()
    private fun launch(level: Int) = ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", level))
    private fun confirmation(activity: ChallengeActivity) = activity.supportFragmentManager.findFragmentByTag(LeaveChallengeDialog.TAG) as LeaveChallengeDialog
    private fun capture(name: String) {
        instrumentation.waitForIdleSync()
        SystemClock.sleep(150)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()!!
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    @Test fun specialNodesKeepModeColorsAndSurvivalPlayStaysClear() = fixture { store ->
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge }
            instrumentation.waitForIdleSync()
            val palette = mapOf(4 to 0xfffacc15.toInt(), 5 to 0xff3b5bdb.toInt(), 6 to 0xff6741d9.toInt(), 7 to 0xff7dd3fc.toInt(), 8 to 0xffef4444.toInt())
            for (passed in 4..9) {
                repeat(passed) { store.record(it, 3, 100) }
                scenario.onActivity { activity ->
                    val progress = (0 until passed).fold(Progress()) { current, id -> current.record(id, 3, 100) }
                    activity.findViewById<ChallengeMapHeader>(R.id.challenge_map_header).bind(0, progress) {}
                    activity.findViewById<ChallengeMapView>(R.id.challenge_map).apply {
                        setPulseActive(false)
                        bind(0, progress, {}, {})
                    }
                }
                instrumentation.waitForIdleSync()
                scenario.onActivity { activity ->
                    val map = activity.findViewById<ChallengeMapView>(R.id.challenge_map)
                    fun fill(index: Int): Int {
                        val node = map.findViewWithTag<View>(index)
                        val bitmap = Bitmap.createBitmap(node.width, node.height, Bitmap.Config.ARGB_8888)
                        node.draw(Canvas(bitmap))
                        val color = bitmap.getPixel(node.width * 3 / 4, node.height / 2)
                        bitmap.recycle()
                        return color
                    }
                    palette.forEach { (index, color) ->
                        assertEquals("Mode $index with $passed completed levels", if (index > passed) activity.getColor(R.color.challenge_map_locked) else color, fill(index))
                    }
                    val play = map.findViewWithTag<View>("challenge_map_play")
                    // Check the largest frame of the pulse, not only its resting bounds.
                    play.scaleX = 1.055f; play.scaleY = 1.055f
                    if (passed == 7) {
                        val hiddenLabel = (0 until map.childCount).map { map.getChildAt(it) }.filterIsInstance<TextView>().single { it.text.startsWith("7.") }
                        val pulseTop = play.top - play.height * .055f / 2
                        assertTrue("Survival's play label must clear Hidden Number", pulseTop - hiddenLabel.bottom >= 16 * activity.resources.displayMetrics.density)
                        val hidden = RectF(hiddenLabel.left.toFloat(), hiddenLabel.top.toFloat(), hiddenLabel.right.toFloat(), hiddenLabel.bottom.toFloat())
                        val pulsing = RectF(play.left - play.width * .055f / 2, pulseTop, play.right + play.width * .055f / 2, play.bottom + play.height * .055f / 2)
                        assertFalse(RectF.intersects(hidden, pulsing))
                    }
                    activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    activity.findViewById<ScrollView>(R.id.challenge_scroll).scrollTo(0, map.findViewWithTag<View>(if (passed == 4) 4 else 5).top - (140 * activity.resources.displayMetrics.density).toInt())
                }
                if (passed in listOf(4, 7, 8, 9)) capture("challenge-map-mode-colors-$passed.png")
            }
        }
    }

    @Test fun allSeventyLevelsUseChoicesAndMemoryKeepsItsPreview() = fixture { store ->
        repeat(70) { store.record(it, 3, 100) }
        for (level in Campaign.levels) {
            launch(level.id).use { scenario ->
                scenario.onActivity { activity ->
                    assertTrue(descendants(activity.window.decorView).none { it is EditText })
                    if (level.mode == Mode.MEMORY) {
                        assertEquals(Phase.MEMORY, model(activity).state.value!!.phase)
                        assertEquals(View.GONE, activity.findViewById<View>(R.id.challenge_options).visibility)
                    }
                }
                if (level.mode == Mode.MEMORY) SystemClock.sleep(3200)
                scenario.onActivity { activity ->
                    val state = model(activity).state.value!!
                    assertEquals(Phase.QUESTION, state.phase)
                    assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.challenge_options).visibility)
                    assertEquals(4, choices(activity).size)
                    assertEquals(state.question.options.toSet(), choices(activity).map { it.text.toString().toInt() }.toSet())
                    if (level.mode == Mode.MEMORY) assertEquals("¿Cuál era el resultado?", activity.findViewById<TextView>(R.id.challenge_question).text.toString())
                    if (level.mode == Mode.HIDDEN) assertTrue(state.question.text.contains("?"))
                    choices(activity).single { it.text.toString() == state.question.answer.toString() }.performClick()
                    assertEquals(1, model(activity).state.value!!.correct)
                    activity.findViewById<View>(R.id.challenge_next).performClick()
                    if (level.mode == Mode.MEMORY) {
                        assertEquals(Phase.MEMORY, model(activity).state.value!!.phase)
                        assertEquals(View.GONE, activity.findViewById<View>(R.id.challenge_options).visibility)
                    }
                    if (level.mode == Mode.BOSS && level.world < 4) {
                        assertTrue(model(activity).state.value!!.question.boolean)
                        assertEquals(setOf("Verdadero", "Falso"), choices(activity).map { it.text.toString() }.toSet())
                        val correctLabel = if (model(activity).state.value!!.question.answer == 1) "Verdadero" else "Falso"
                        choices(activity).single { it.text.toString() == correctLabel }.performClick()
                        assertEquals(2, model(activity).state.value!!.correct)
                    }
                }
            }
        }
    }

    @Test fun exitConfirmationPausesRestoresAndResumesWithoutChangingTheQuestion() = fixture { store ->
        store.record(0, 3, 100)
        val before = store.load()
        launch(1).use { scenario ->
            var remaining = 0L; var token = 0; var expression = ""
            scenario.onActivity { activity ->
                activity.findViewById<View>(R.id.challenge_back).performClick()
                val state = model(activity).state.value!!
                remaining = state.remaining; token = state.token; expression = state.question.text
                assertTrue(state.paused)
                assertEquals(View.GONE, activity.findViewById<View>(R.id.challenge_options).visibility)
            }
            scenario.recreate()
            scenario.moveToState(Lifecycle.State.CREATED)
            SystemClock.sleep(600)
            scenario.moveToState(Lifecycle.State.RESUMED)
            scenario.onActivity { activity ->
                val state = model(activity).state.value!!
                assertTrue(state.paused)
                assertEquals(remaining, state.remaining)
                assertEquals(expression, state.question.text)
                val dialog = confirmation(activity).requireDialog()
                assertTrue(dialog.isShowing)
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                dialog.window!!.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                assertTrue(descendants(dialog.window!!.decorView).none { it is EditText })
            }
            capture("challenge-exit-confirmation.png")
            scenario.onActivity { activity -> confirmation(activity).requireDialog().findViewById<View>(R.id.challenge_exit_continue).performClick() }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val state = model(activity).state.value!!
                assertFalse(state.paused)
                assertEquals(token, state.token)
                assertEquals(expression, state.question.text)
                assertEquals(3, state.hearts)
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.challenge_options).visibility)
                activity.onBackPressedDispatcher.onBackPressed()
                assertTrue(model(activity).state.value!!.paused)
                confirmation(activity).requireDialog().cancel()
            }
            instrumentation.waitForIdleSync()
            scenario.onActivity { assertFalse(model(it).state.value!!.paused) }
        }
        assertEquals(before, store.load())
    }

    @Test fun abandoningDoesNotGrantRewardsOrErasePreviousProgress() = fixture { store ->
        store.record(0, 3, 100)
        val before = store.load()
        launch(1).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<View>(R.id.challenge_back).performClick()
            }
            onView(withId(R.id.challenge_exit_leave)).perform(click())
            scenario.moveToState(Lifecycle.State.DESTROYED)
            assertEquals(Lifecycle.State.DESTROYED, scenario.state)
        }
        assertEquals(before, store.load())
    }

    @Test fun reviewingMistakesUsesSelectableAnswersWithoutChangingRewards() = fixture { store ->
        launch(0).use { scenario ->
            var answer = ""
            repeat(5) { index -> scenario.onActivity { activity ->
                val state = model(activity).state.value!!
                if (index == 0) {
                    answer = state.question.answer.toString()
                    choices(activity).first { it.text.toString() != answer }.performClick()
                } else choices(activity).single { it.text.toString() == state.question.answer.toString() }.performClick()
                if (index < 4) activity.findViewById<View>(R.id.challenge_next).performClick()
            } }
            val before = store.load()
            onView(withId(R.id.victory_review)).perform(scrollTo(), click())
            onView(isAssignableFrom(EditText::class.java)).check(doesNotExist())
            // AlertDialog lists are outside the activity view hierarchy, so choose through Espresso.
            onView(withText(answer)).perform(click())
            onView(withText("¡Correcto!")).check { view, error -> if (error != null) throw error; assertTrue(view is TextView) }
            onView(withText("Continuar")).perform(click())
            assertEquals(before, store.load())
        }
    }
}
