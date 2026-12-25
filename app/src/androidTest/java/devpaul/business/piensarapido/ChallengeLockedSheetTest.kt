package devpaul.business.piensarapido

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.challenge.ChallengeMapView
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.ui.shell.LevelDetailSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class ChallengeLockedSheetTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val identity get() = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
    private fun withProgress(block: (ChallengeStore) -> Unit) {
        val preferences = context.getSharedPreferences("challenge_campaign_v1", Context.MODE_PRIVATE)
        val backup = preferences.all.toMap()
        try {
            preferences.edit().remove(identity).remove("scroll:$identity").commit()
            block(ChallengeStore(context, identity))
        } finally {
            preferences.edit().clear().apply { backup.forEach { (key, value) -> when (value) { is String -> putString(key, value); is Int -> putInt(key, value) } } }.commit()
        }
    }
    private fun openMap(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge }
        instrumentation.waitForIdleSync()
    }
    private fun tapLevel(scenario: ActivityScenario<MainActivity>, id: Int) {
        scenario.onActivity { activity ->
            val map = activity.findViewById<ChallengeMapView>(R.id.challenge_map)
            map.findViewWithTag<View>(id).performClick()
        }
        instrumentation.waitForIdleSync(); SystemClock.sleep(350)
    }
    @Test fun survivalUsesLockedDesignAndDismissesWithoutChangingProgress() = withProgress { store ->
        val before = store.load()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openMap(scenario); tapLevel(scenario, 7)
            scenario.onActivity {
                val sheet = it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) as LevelDetailSheet
                assertEquals("Supervivencia", sheet.requireView().findViewById<TextView>(R.id.locked_level_title).text.toString())
                assertTrue(sheet.requireView().findViewById<TextView>(R.id.locked_level_requirement).text.contains("nivel 7"))
                assertFalse(it.findViewById<ChallengeMapView>(R.id.challenge_map).findViewWithTag<View>(0).scaleX > 1f)
            }
            screenshot("challenge-locked-survival.png")
            scenario.recreate(); instrumentation.waitForIdleSync()
            scenario.onActivity {
                val sheet = it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) as LevelDetailSheet
                assertEquals("Supervivencia", sheet.requireView().findViewById<TextView>(R.id.locked_level_title).text.toString())
                sheet.requireView().findViewById<View>(R.id.locked_level_back).performClick()
            }
            instrumentation.waitForIdleSync()
            scenario.onActivity { assertEquals(null, it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG)) }
        }
        assertEquals(before, store.load())
    }
    @Test fun bossShowsActualNineteenStarsAndExactMissingRequirement() = withProgress { store ->
        repeat(9) { store.record(it, if (it == 0) 3 else 2, 100) }
        val before = store.load()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openMap(scenario); tapLevel(scenario, 9)
            scenario.onActivity {
                val sheet = it.supportFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) as LevelDetailSheet
                val view = sheet.requireView()
                assertEquals("Sumatron", view.findViewById<TextView>(R.id.locked_level_title).text.toString())
                assertEquals(19, view.findViewById<ProgressBar>(R.id.locked_level_progress).progress)
                assertEquals("Necesitas conseguir 1 estrella más.", view.findViewById<TextView>(R.id.locked_level_requirement).text.toString())
                assertNotNull(view.findViewById<View>(R.id.locked_level_back))
            }
            screenshot("challenge-locked-boss.png")
        }
        assertEquals(before, store.load())
    }
    @Test fun playNodePulsesOnlyWhileVisibleAndRespectsDisabledAnimations() = withProgress {
        val previous = Settings.Global.getString(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE)
        fun shell(command: String) { instrumentation.uiAutomation.executeShellCommand(command).use { descriptor -> FileInputStream(descriptor.fileDescriptor).use { it.readBytes() } } }
        try {
            shell("settings put global animator_duration_scale 1")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                openMap(scenario)
                SystemClock.sleep(350)
                scenario.onActivity { activity ->
                    val node = activity.findViewById<ChallengeMapView>(R.id.challenge_map).findViewWithTag<View>(0)
                    assertTrue("The available level should visibly pulse", node.scaleX > 1.001f)
                    assertEquals(node.width / 2f, node.pivotX, .5f)
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.onActivity { activity -> assertEquals(1f, activity.findViewById<ChallengeMapView>(R.id.challenge_map).findViewWithTag<View>(0).scaleX, .0001f) }
                shell("settings put global animator_duration_scale 0")
                scenario.moveToState(Lifecycle.State.RESUMED)
                SystemClock.sleep(350)
                scenario.onActivity { activity -> assertEquals(1f, activity.findViewById<ChallengeMapView>(R.id.challenge_map).findViewWithTag<View>(0).scaleX, .0001f) }
            }
        } finally {
            shell(if (previous == null) "settings delete global animator_duration_scale" else "settings put global animator_duration_scale ${previous.toFloatOrNull() ?: 1f}")
        }
    }
    private fun screenshot(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
