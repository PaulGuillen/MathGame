package devpaul.business.piensarapido

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ScrollView
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class ChallengeVictoryTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun fixture(block: (ChallengeStore) -> Unit) {
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val before = preferences.all.toMap()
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
            preferences.edit().clear().apply { before.forEach { (key, value) -> when (value) {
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
    private inline fun <reified T : Activity> resumed(): T {
        repeat(30) {
            var found: T? = null
            instrumentation.runOnMainSync {
                found = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<T>().firstOrNull { it.hasWindowFocus() }
            }
            found?.let { return it }
            SystemClock.sleep(100)
        }
        error("${T::class.java.simpleName} did not resume")
    }
    private fun model(activity: ChallengeActivity) = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
    private fun win(activity: ChallengeActivity) {
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val model = model(activity)
        var count = 0
        while (model.state.value!!.phase != Phase.FINISHED) {
            assertTrue(count++ < 100)
            val state = model.state.value!!
            model.answer(state.question.answer, state.token); model.completeBossTransition(); model.next()
        }
        assertEquals(3, model.state.value!!.stars)
    }
    private fun capture(name: String) {
        SystemClock.sleep(400)
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    @Test fun levelOneIsLegibleAndItsCelebrationSurvivesRotationWithoutDuplicateXp() = fixture { store ->
        ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 0)).use { scenario ->
            onView(withId(R.id.challenge_question)).check(matches(isDisplayed()))
            scenario.onActivity {
                it.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                val badge = it.findViewById<TextView>(R.id.quest_level_badge)
                assertEquals(1, badge.lineCount)
                assertEquals(0, badge.layout.getEllipsisCount(0))
            }
            capture("level-one-play.png")
            scenario.onActivity { win(it) }
            onView(withId(R.id.challenge_victory)).check(matches(isDisplayed()))
            scenario.onActivity {
                assertEquals("Nivel 1 completado", it.findViewById<TextView>(R.id.victory_badge).text.toString())
                assertEquals("+75 XP", it.findViewById<TextView>(R.id.victory_xp).text.toString())
                assertEquals("100%", it.findViewById<TextView>(R.id.victory_accuracy).text.toString())
                assertEquals("×5", it.findViewById<TextView>(R.id.victory_streak).text.toString())
                assertEquals("0", it.findViewById<TextView>(R.id.victory_gems).text.toString())
            }
            capture("victory-level-one.png")
            val completed = store.load()
            scenario.recreate()
            onView(withId(R.id.challenge_victory)).check(matches(isDisplayed()))
            scenario.onActivity { assertEquals("+75 XP", it.findViewById<TextView>(R.id.victory_xp).text.toString()); model(it).retry() }
            onView(withId(R.id.challenge_question)).check(matches(isDisplayed()))
            scenario.onActivity { win(it) }
            scenario.onActivity { assertEquals("+0 XP", it.findViewById<TextView>(R.id.victory_xp).text.toString()) }
            assertEquals(completed.xp, store.load().xp)
            assertEquals(completed.gems, store.load().gems)
        }
    }

    @Test fun bossVictoryShowsPendingChestAndOpensTheNextWorldInTheExistingMap() = fixture { store ->
        repeat(9) { store.record(it, 3, 100) }
        val before = store.load()
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java).putExtra("tab", R.id.nav_challenge)).use { scenario ->
            scenario.onActivity { it.startActivity(Intent(it, ChallengeActivity::class.java).putExtra("level", 9)) }
            val battle = resumed<ChallengeActivity>()
            instrumentation.runOnMainSync { win(battle) }
            onView(withId(R.id.challenge_victory)).check(matches(isDisplayed()))
            instrumentation.runOnMainSync {
                assertEquals("Mundo 1 completado", battle.findViewById<TextView>(R.id.victory_badge).text.toString())
                assertEquals("¡Jefe Sumatron derrotado!", battle.findViewById<TextView>(R.id.victory_title).text.toString())
                assertEquals("+75 XP", battle.findViewById<TextView>(R.id.victory_xp).text.toString())
                assertEquals("+50", battle.findViewById<TextView>(R.id.victory_gems).text.toString())
                assertNotNull(battle.findViewById<View>(R.id.victory_pending))
                assertEquals("Explorar Mundo 2", battle.findViewById<View>(R.id.victory_primary).contentDescription.toString())
            }
            assertEquals(before.gems, store.load().gems)
            assertFalse(9 in store.load().chests)
            capture("victory-boss-world-one.png")
            onView(withId(R.id.victory_primary)).perform(scrollTo(), click())
            resumed<MainActivity>()
            onView(withId(R.id.challenge_map)).check(matches(isDisplayed()))
            scenario.onActivity {
                val header = it.findViewById<ViewGroup>(R.id.challenge_map_header)
                fun labels(view: View): List<String> = when (view) {
                    is TextView -> listOf(view.text.toString())
                    is ViewGroup -> (0 until view.childCount).flatMap { labels(view.getChildAt(it)) }
                    else -> emptyList()
                }
                assertTrue(labels(header).contains("MUNDO 2 · RESTA"))
            }
        }
        assertEquals(before.xp + 75, store.load().xp)
        assertEquals(before.gems, store.load().gems)
    }

    @Test fun replayOfAClaimedBossChestNeverAdvertisesNewGemsOrDuplicateXp() = fixture { store ->
        repeat(10) { store.record(it, 3, 100) }; store.claim(9)
        val before = store.load()
        ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 9)).use { scenario ->
            scenario.onActivity { win(it) }
            onView(withId(R.id.challenge_victory)).check(matches(isDisplayed()))
            scenario.onActivity {
                assertEquals("+0 XP", it.findViewById<TextView>(R.id.victory_xp).text.toString())
                assertEquals("0", it.findViewById<TextView>(R.id.victory_gems).text.toString())
                assertEquals("Abierto", it.findViewById<TextView>(R.id.victory_chest).text.toString())
            }
            onView(withId(R.id.victory_pending)).check(doesNotExist())
        }
        assertEquals(before.xp, store.load().xp)
        assertEquals(before.gems, store.load().gems)
        assertEquals(before.chests, store.load().chests)
    }

    @Test fun firstLevelMapLabelKeepsAllLettersInsideTheViewport() = fixture {
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java).putExtra("tab", R.id.nav_challenge)).use { scenario ->
            onView(withId(R.id.challenge_map)).check(matches(isDisplayed()))
            scenario.onActivity { it.findViewById<ScrollView>(R.id.challenge_scroll).scrollTo(0, 0) }
            instrumentation.waitForIdleSync()
            scenario.onActivity {
                val map = it.findViewById<ViewGroup>(R.id.challenge_map)
                val label = (0 until map.childCount).map { index -> map.getChildAt(index) }
                    .filterIsInstance<TextView>().first { text -> text.text.toString() == "1. Principiante" }
                assertTrue(label.left >= 0 && label.right <= map.width)
                assertEquals(label.text.length, label.layout.getLineEnd(label.lineCount - 1))
                repeat(label.lineCount) { line -> assertEquals(0, label.layout.getEllipsisCount(line)) }
            }
            capture("level-one-map.png")
        }
    }

    @Test fun partialVictoryShowsTheEarnedStarAndBestStreakInsteadOfTheLastStreak() = fixture { store ->
        ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 0)).use { scenario ->
            scenario.onActivity {
                val game = model(it)
                repeat(3) { game.answer(game.state.value!!.question.answer, game.state.value!!.token); game.next() }
                game.answer(-1, game.state.value!!.token); game.next()
                game.answer(game.state.value!!.question.answer, game.state.value!!.token)
                assertEquals(1, game.state.value!!.stars)
                assertEquals(1, game.state.value!!.combo)
                assertEquals("1 de 3 estrellas obtenidas", it.findViewById<View>(R.id.victory_stars).contentDescription.toString())
                assertEquals("+25 XP", it.findViewById<TextView>(R.id.victory_xp).text.toString())
                assertEquals("×3", it.findViewById<TextView>(R.id.victory_streak).text.toString())
                assertEquals("80%", it.findViewById<TextView>(R.id.victory_accuracy).text.toString())
                assertNotNull(it.findViewById<View>(R.id.victory_review))
            }
        }
        assertEquals(25, store.load().xp)
    }
}
