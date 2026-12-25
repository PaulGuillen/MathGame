package devpaul.business.piensarapido

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.LevelActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.division.DivisionActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.division.DivisionQuestion
import devpaul.business.piensarapido.ui.shell.EditNameDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class ShellNavigationTest {
    @Test
    fun navigationLogoutAndNameEditor() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var editorHost: MainActivity
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var statusBackground = 0
            scenario.onActivity {
                statusBackground = ContextCompat.getColor(it, R.color.design_surface)
            }
            SystemClock.sleep(500); capture("home", statusBackground)
            scenario.onActivity {
                assertEquals(
                    it.getString(R.string.nav_home),
                    it.findViewById<MaterialToolbar>(R.id.section_toolbar).title
                )
                val root = it.findViewById<View>(R.id.shell_root)
                val location = IntArray(2)
                root.getLocationOnScreen(location)
                val statusId = it.resources.getIdentifier("status_bar_height", "dimen", "android")
                val statusHeight =
                    if (statusId == 0) 0 else it.resources.getDimensionPixelSize(statusId)
                assertTrue(
                    "Home content must stay below native status bar",
                    location[1] + root.paddingTop >= statusHeight
                )
                it.onBackPressedDispatcher.onBackPressed()
            }
            SystemClock.sleep(500)
            scenario.onActivity { activity ->
                val dialog =
                    (activity.supportFragmentManager.findFragmentByTag("logout") as DialogFragment).requireDialog()
                dialog.findViewById<Button>(R.id.button_cancel_logout).performClick()
                activity.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId =
                    R.id.nav_challenge
            }
            SystemClock.sleep(500)
            scenario.onActivity { activity ->
                assertEquals(
                    R.id.nav_challenge,
                    activity.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId
                )
                assertEquals(
                    activity.getString(R.string.nav_challenge),
                    activity.findViewById<MaterialToolbar>(R.id.section_toolbar).title
                )
                activity.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId =
                    R.id.nav_settings
            }
            SystemClock.sleep(500); capture("ajustes")
            scenario.onActivity { activity ->
                assertEquals(
                    activity.getString(R.string.nav_settings),
                    activity.findViewById<MaterialToolbar>(R.id.section_toolbar).title
                )
                editorHost = activity
                EditNameDialog.create("Ana", "ana@example.com")
                    .showNow(activity.supportFragmentManager, "test_edit")
            }
            SystemClock.sleep(500); capture("editar-nombre")
            instrumentation.runOnMainSync {
                val activity = editorHost
                val dialog =
                    (activity.supportFragmentManager.findFragmentByTag("test_edit") as DialogFragment).requireDialog()
                val name = dialog.findViewById<EditText>(R.id.edit_profile_name)
                val save = dialog.findViewById<MaterialButton>(R.id.edit_profile_save)
                assertFalse(save.isEnabled)
                name.setText("   "); assertFalse(save.isEnabled)
                name.setText("Ana Maria"); assertTrue(save.isEnabled)
                assertFalse(dialog.findViewById<TextView>(R.id.edit_profile_email) is EditText)
                dialog.findViewById<MaterialButton>(R.id.edit_profile_cancel).performClick()
            }
        }
    }

    @Test
    fun appearanceSurvivesActivityRecreation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val prefs = instrumentation.targetContext.getSharedPreferences("appearance", 0)
        val original = prefs.getInt("mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                SystemClock.sleep(500)
                scenario.onActivity {
                    it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId =
                        R.id.nav_settings
                }
                SystemClock.sleep(500)
                scenario.onActivity {
                    prefs.edit().putInt("mode", AppCompatDelegate.MODE_NIGHT_YES).commit()
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                }
                SystemClock.sleep(500); SystemClock.sleep(700)
                scenario.onActivity { activity ->
                    assertEquals(
                        Configuration.UI_MODE_NIGHT_YES,
                        activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                    )
                }
                capture("ajustes-oscuro")
            }
        } finally {
            prefs.edit().putInt("mode", original).commit(); instrumentation.runOnMainSync {
                AppCompatDelegate.setDefaultNightMode(
                    original
                )
            }
        }
    }

    @Test
    fun divisionQuestionsAreExactAndPracticeAcceptsCorrectAnswer() {
        for (level in listOf("facil", "intermedio", "avanzado", "experto")) repeat(100) { seed ->
            val q = DivisionQuestion.generate(level, Random(seed))
            assertTrue(q.divisor > 0); assertEquals(0, q.dividend % q.divisor)
            assertEquals(q.answer, q.dividend / q.divisor); assertEquals(
            4,
            q.options.distinct().size
        ); assertTrue(q.options.contains(q.answer))
        }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val levels = instrumentation.addMonitor(LevelActivity::class.java.name, null, false)
        val games = instrumentation.addMonitor(DivisionActivity::class.java.name, null, false)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            SystemClock.sleep(500)
            scenario.onActivity { it.findViewById<View>(R.id.cardview_division).performClick() }
            val level = instrumentation.waitForMonitorWithTimeout(levels, 5000) as LevelActivity
            capture("niveles")
            instrumentation.runOnMainSync {
                level.findViewById<View>(R.id.cardview_facil).performClick()
            }
            val game = instrumentation.waitForMonitorWithTimeout(games, 5000) as DivisionActivity
            SystemClock.sleep(500); capture("division")
            instrumentation.runOnMainSync {
                val numbers = Regex("\\d+").findAll(game.findViewById<TextView>(R.id.tvSum).text)
                    .map { it.value.toInt() }.toList()
                val answer = numbers[0] / numbers[1]
                listOf(R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3).map {
                    game.findViewById<Button>(
                        it
                    )
                }.first { it.text.toString().toInt() == answer }.performClick()
                assertEquals("1/1", game.findViewById<TextView>(R.id.tvPoints).text.toString())
                game.finish(); level.finish()
            }
        }
        instrumentation.removeMonitor(levels); instrumentation.removeMonitor(games)
    }

    private fun capture(name: String, expectedStatusBackground: Int? = null) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        SystemClock.sleep(1500)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        if (expectedStatusBackground != null) {
            assertEquals(
                "Status bar must share the Home background instead of a black cutout band",
                expectedStatusBackground.toInt(), bitmap.getPixel(bitmap.width / 4, 10)
            )
        }
        val folder = File(
            instrumentation.targetContext.getExternalFilesDir(null),
            "shell-review"
        ).apply { mkdirs() }
        File(folder, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
    }
}
