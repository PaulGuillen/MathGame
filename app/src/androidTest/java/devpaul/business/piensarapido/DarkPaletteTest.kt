package devpaul.business.piensarapido

import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.LevelActivity
import devpaul.business.piensarapido.ui.error.AppErrorDialog
import devpaul.business.piensarapido.ui.error.showAuthError
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DarkPaletteTest {
    @Test
    fun referencePaletteAppliesToHomeAuthLevelsAndErrors() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.setInTouchMode(true)
        val original = AppCompatDelegate.getDefaultNightMode()
        try {
            instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES) }
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity {
                    assertEquals(
                        Color.parseColor("#11150C"),
                        ContextCompat.getColor(it, R.color.design_background)
                    )
                    assertEquals(
                        Color.parseColor("#1D2118"),
                        it.findViewById<MaterialCardView>(R.id.cardview_suma).cardBackgroundColor.defaultColor
                    )
                    assertEquals(Color.parseColor("#11150C"), it.window.statusBarColor)
                }
                capture("home")
            }
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity {
                    it.setContentView(R.layout.activity_login)
                    val button = it.findViewById<MaterialButton>(R.id.btn_ingresar)
                    assertEquals(
                        Color.parseColor("#A5DF63"),
                        button.backgroundTintList!!.defaultColor
                    )
                    assertEquals(Color.parseColor("#1E3700"), button.currentTextColor)
                }
                capture("login")
            }
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { it.setContentView(R.layout.activity_register) }
                capture("registro")
                scenario.onActivity {
                    it.showAuthError(
                        FirebaseAuthUserCollisionException(
                            "ERROR_EMAIL_ALREADY_IN_USE",
                            "test"
                        ), registering = true
                    )
                }
                capture("error-registro")
                scenario.onActivity {
                    val dialog =
                        (it.supportFragmentManager.findFragmentByTag("app_error") as AppErrorDialog).requireDialog()
                    assertEquals(
                        Color.parseColor("#1E3700"),
                        dialog.findViewById<MaterialButton>(R.id.error_primary).currentTextColor
                    )
                }
            }
            ActivityScenario.launch(LevelActivity::class.java).use { capture("niveles") }
        } finally {
            instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(original) }
        }
    }

    private fun capture(name: String) {
        SystemClock.sleep(700)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        val folder = File(
            instrumentation.targetContext.getExternalFilesDir(null),
            "dark-palette"
        ).apply { mkdirs() }
        File(folder, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
