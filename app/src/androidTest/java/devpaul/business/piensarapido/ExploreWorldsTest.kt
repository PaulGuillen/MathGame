package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ExploreWorldsActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class ExploreWorldsTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    private fun fixture(block: (ChallengeStore) -> Unit) {
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = preferences.all.toMap()
        val identity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val animationSettings = listOf(Settings.Global.WINDOW_ANIMATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE, Settings.Global.ANIMATOR_DURATION_SCALE)
            .associateWith { Settings.Global.getString(context.contentResolver, it) }
        fun shell(command: String) {
            instrumentation.uiAutomation.executeShellCommand(command).use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).use { it.readBytes() }
            }
        }
        try {
            animationSettings.keys.forEach { shell("settings put global $it 0") }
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
            animationSettings.forEach { (key, value) ->
                shell(if (value == null) "settings delete global $key" else "settings put global $key ${value.toFloatOrNull() ?: 1f}")
            }
        }
    }

    private fun texts(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun explorer(): ExploreWorldsActivity {
        repeat(30) {
            var activity: ExploreWorldsActivity? = null
            instrumentation.runOnMainSync {
                activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<ExploreWorldsActivity>().firstOrNull { it.hasWindowFocus() }
            }
            activity?.let { return it }
            SystemClock.sleep(100)
        }
        error("The full-screen world explorer was not opened")
    }

    private fun waitForMap() {
        repeat(30) {
            var ready = false
            instrumentation.runOnMainSync {
                ready = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<MainActivity>().any { it.hasWindowFocus() && it.findViewById<View>(R.id.challenge_map)?.isShown == true }
            }
            if (ready) return
            SystemClock.sleep(100)
        }
        error("The selected world's level map was not resumed")
    }

    private fun capture(name: String) {
        SystemClock.sleep(400)
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    @Test fun changeOpensACompleteStitchDestinationWithRealProgressAndLockedWorlds() = fixture { store ->
        repeat(4) { store.record(it, 3, 100) }
        val before = store.load()
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java).putExtra("tab", R.id.nav_challenge)).use { scenario ->
            onView(withId(R.id.challenge_change_world_button)).perform(click())
            onView(withId(R.id.explore_worlds_root)).check(matches(isDisplayed()))
            onView(withId(R.id.bottom_navigation)).check(doesNotExist())
            val activity = explorer()
            instrumentation.runOnMainSync {
                val root = activity.findViewById<View>(R.id.explore_worlds_root)
                assertEquals(activity.findViewById<View>(android.R.id.content).height, root.height)
                val cards = activity.findViewById<ViewGroup>(R.id.explore_worlds_list)
                assertEquals(7, cards.childCount)
                assertTrue(texts(cards.getChildAt(0)).contains("MUNDO 1 · SUMA"))
                assertTrue(texts(cards.getChildAt(1)).contains("MUNDO 2 · RESTA"))
                assertTrue(texts(cards.getChildAt(2)).contains("MUNDO 3 · MULTIPLICACIÓN"))
                assertTrue(texts(cards.getChildAt(3)).contains("MUNDO 4 · DIVISIÓN"))
                for (world in 4..6) assertTrue(texts(cards.getChildAt(world)).any { it.endsWith("OPERACIONES MIXTAS") })
                assertTrue(texts(cards.getChildAt(0)).contains("4/10 niveles"))
                assertTrue(texts(cards.getChildAt(0)).contains("12/30 estrellas"))
                assertTrue(texts(activity.findViewById(R.id.explore_worlds_stars)).contains("12 / 210"))
                assertFalse(cards.getChildAt(1).isEnabled)
                assertFalse(cards.getChildAt(1).performClick())
                assertTrue(texts(cards.getChildAt(1)).contains("Vence a Sumatron"))
                assertFalse(texts(cards).any { it.contains("Próximamente") })
                assertTrue(cards.getChildAt(0).height < 300 * activity.resources.displayMetrics.density)
            }
            capture("world-explorer-top.png")
            onView(withId(R.id.explore_worlds_back)).perform(click())
            waitForMap()
            onView(withId(R.id.challenge_map)).check(matches(isDisplayed()))
            scenario.onActivity { assertEquals(R.id.nav_challenge, it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId) }
        }
        assertEquals(before, store.load())
    }

    @Test fun rotationRestoresExplorerScrollAndSelectedWorldWithoutGrantingResources() = fixture { store ->
        repeat(10) { store.record(it, 3, 100) }
        val before = store.load()
        ActivityScenario.launch<ExploreWorldsActivity>(Intent(context, ExploreWorldsActivity::class.java)
            .putExtra(ExploreWorldsActivity.EXTRA_WORLD, 1)).use { scenario ->
            onView(withId(R.id.explore_worlds_root)).check(matches(isDisplayed()))
            var position = 0
            scenario.onActivity {
                val cards = it.findViewById<ViewGroup>(R.id.explore_worlds_list)
                assertTrue(cards.getChildAt(1).isSelected)
                val scroll = it.findViewById<ScrollView>(R.id.explore_worlds_scroll)
                scroll.scrollTo(0, scroll.getChildAt(0).height)
            }
            instrumentation.waitForIdleSync()
            scenario.onActivity { position = it.findViewById<ScrollView>(R.id.explore_worlds_scroll).scrollY; assertTrue(position > 0) }
            capture("world-explorer-mixed.png")
            scenario.recreate()
            instrumentation.waitForIdleSync()
            scenario.onActivity {
                assertEquals(position, it.findViewById<ScrollView>(R.id.explore_worlds_scroll).scrollY)
                assertTrue(it.findViewById<ViewGroup>(R.id.explore_worlds_list).getChildAt(1).isSelected)
            }
        }
        assertEquals(before, store.load())
    }

    @Test fun selectingAnUnlockedWorldReturnsToItsMapAndCancelPreservesMapScroll() = fixture { store ->
        repeat(20) { store.record(it, 3, 100) }
        val before = store.load()
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java).putExtra("tab", R.id.nav_challenge)).use { scenario ->
            onView(withId(R.id.challenge_change_world_button)).perform(click())
            val activity = explorer()
            instrumentation.runOnMainSync { activity.findViewById<ViewGroup>(R.id.explore_worlds_list).getChildAt(0).performClick() }
            waitForMap()
            onView(withId(R.id.challenge_map)).check(matches(isDisplayed()))
            var position = 0
            scenario.onActivity {
                assertTrue(texts(it.findViewById(R.id.challenge_map_header)).contains("MUNDO 1 · SUMA"))
                it.findViewById<ScrollView>(R.id.challenge_scroll).scrollTo(0, 300)
                position = it.findViewById<ScrollView>(R.id.challenge_scroll).scrollY
            }
            scenario.onActivity { it.findViewById<View>(R.id.challenge_change_world_button).performClick() }
            explorer()
            onView(withId(R.id.explore_worlds_back)).perform(click())
            waitForMap()
            onView(withId(R.id.challenge_map)).check(matches(isDisplayed()))
            scenario.onActivity { assertEquals(position, it.findViewById<ScrollView>(R.id.challenge_scroll).scrollY) }
        }
        assertEquals(before, store.load())
    }
}
