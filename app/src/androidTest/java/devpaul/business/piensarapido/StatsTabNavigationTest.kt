package devpaul.business.piensarapido

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.ui.shell.StatsFragment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class StatsTabNavigationTest {
    @Test
    fun statisticsReplaceNewsAndRestoreSelectionWithinTheMainShell() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val originalMode = AppCompatDelegate.getDefaultNightMode()
        try {
            for (mode in listOf(
                AppCompatDelegate.MODE_NIGHT_NO,
                AppCompatDelegate.MODE_NIGHT_YES
            )) {
                instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(mode) }
                ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                    scenario.onActivity { activity ->
                        val navigation =
                            activity.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                        assertEquals(4, navigation.menu.size())
                        for (index in 0 until navigation.menu.size()) {
                            assertFalse(navigation.menu.getItem(index).title.toString() == "Noticias")
                        }
                        navigation.selectedItemId = R.id.nav_stats
                    }
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { activity ->
                        assertStatsScreen(activity, R.id.sumar_data)
                        activity.findViewById<View>(R.id.restar_data).performClick()
                        assertTrue(activity.findViewById<View>(R.id.restar_data).isSelected)
                    }
                    scenario.recreate()
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { assertStatsScreen(it, R.id.restar_data) }
                    capture("stats-tab-$mode")
                    scenario.onActivity { activity ->
                        activity.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId =
                            R.id.nav_settings
                    }
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { activity ->
                        val content =
                            activity.supportFragmentManager.findFragmentById(R.id.shell_content)!!
                                .requireView()
                        val duplicateLinks = arrayListOf<View>()
                        content.findViewsWithText(
                            duplicateLinks,
                            activity.getString(R.string.stats_title),
                            View.FIND_VIEWS_WITH_TEXT
                        )
                        assertTrue(duplicateLinks.isEmpty())
                        activity.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId =
                            R.id.nav_stats
                    }
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { activity ->
                        assertStatsScreen(activity, R.id.sumar_data)
                        activity.onBackPressedDispatcher.onBackPressed()
                    }
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { activity ->
                        assertEquals(
                            R.id.nav_home,
                            activity.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId
                        )
                        assertFalse(activity.isFinishing)
                    }
                }
            }
        } finally {
            instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(originalMode) }
        }
    }

    private fun assertStatsScreen(activity: MainActivity, selected: Int) {
        assertEquals(
            R.id.nav_stats,
            activity.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId
        )
        assertEquals(
            activity.getString(R.string.stats_title),
            activity.findViewById<MaterialToolbar>(R.id.section_toolbar).title
        )
        assertTrue(activity.supportFragmentManager.findFragmentById(R.id.shell_content) is StatsFragment)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.stats_toolbar).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.stats_toolbar_divider).visibility)
        assertTrue(activity.findViewById<View>(selected).isSelected)
        assertTrue(activity.findViewById<View>(R.id.bottom_navigation).isShown)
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
