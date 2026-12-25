package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.LevelActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.sum.SumActivity
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class StitchDesignTest {
    @Test
    fun nativeLayoutsAndNavigationRemainCompatible() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ContextThemeWrapper(instrumentation.targetContext, R.style.Theme_PiensaRapido)
        instrumentation.runOnMainSync {
            val inflater = LayoutInflater.from(context)
            val layouts = listOf(
                R.layout.activity_on_boarding,
                R.layout.onboarding_screen_layout,
                R.layout.activity_main,
                R.layout.activity_login,
                R.layout.activity_register,
                R.layout.activity_level,
                R.layout.activity_sum,
                R.layout.activity_rest,
                R.layout.activity_mult,
                R.layout.activity_game_over_suma,
                R.layout.activity_game_over_rest,
                R.layout.activity_game_over_multiplicacion,
                R.layout.activity_perfil,
                R.layout.activity_sum_detail,
                R.layout.activity_res_detail,
                R.layout.activity_mul_detail,
                R.layout.activity_view_historical_student,
                R.layout.activity_laderboard,
                R.layout.activity_news_game,
                R.layout.activity_settings,
                R.layout.dialog_logout,
                R.layout.charge_dialog,
                R.layout.connection_dialog,
                R.layout.item_sum_detail,
                R.layout.item_user_detail,
                R.layout.item_news
            )
            layouts.forEach { assertNotNull(inflater.inflate(it, null)) }
            val register = inflater.inflate(R.layout.activity_register, null)
            assertNotNull(register.findViewById<EditText>(R.id.edt_name))
            assertNotNull(register.findViewById<EditText>(R.id.edt_email))
            assertNotNull(register.findViewById<EditText>(R.id.edt_password))
            assertNotNull(register.findViewById<Button>(R.id.btn_registrar))
        }
        val levelMonitor = instrumentation.addMonitor(LevelActivity::class.java.name, null, false)
        val gameMonitor = instrumentation.addMonitor(SumActivity::class.java.name, null, false)
        ActivityScenario.launch<MainActivity>(
            Intent(
                instrumentation.targetContext,
                MainActivity::class.java
            )
        ).use { scenario ->
            instrumentation.waitForIdleSync()
            screenshot("inicio")
            scenario.onActivity { main ->
                main.findViewById<CardView>(R.id.cardview_suma).performClick()
            }
            val level =
                instrumentation.waitForMonitorWithTimeout(levelMonitor, 5000) as LevelActivity
            instrumentation.waitForIdleSync()
            screenshot("niveles")
            instrumentation.runOnMainSync {
                level.findViewById<CardView>(R.id.cardview_facil).performClick()
            }
            val game = instrumentation.waitForMonitorWithTimeout(gameMonitor, 5000) as SumActivity
            instrumentation.waitForIdleSync()
            screenshot("partida-suma")
            instrumentation.runOnMainSync {
                assertTrue(game.findViewById<TextView>(R.id.tvSum).text.isNotEmpty())
                game.findViewById<Button>(R.id.btn0).performClick()
                assertTrue(game.findViewById<TextView>(R.id.tvResult).text.isNotEmpty())
                game.countDownTimer?.cancel()
                game.finish()
                level.finish()
            }
        }
        instrumentation.removeMonitor(levelMonitor)
        instrumentation.removeMonitor(gameMonitor)
    }

    private fun screenshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        SystemClock.sleep(1500)
        instrumentation.waitForIdleSync()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        val folder = File(
            instrumentation.targetContext.getExternalFilesDir(null),
            "stitch-review"
        ).apply { mkdirs() }
        File(folder, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
