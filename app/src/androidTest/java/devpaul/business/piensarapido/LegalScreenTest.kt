package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.appbar.MaterialToolbar
import devpaul.business.piensarapido.activities.detaildashboard.settings.LegalActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class LegalScreenTest {
    @Test
    fun legalDocumentsRenderNativelyInBothThemesAfterRecreation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val originalMode = AppCompatDelegate.getDefaultNightMode()
        try {
            for (mode in listOf(
                AppCompatDelegate.MODE_NIGHT_NO,
                AppCompatDelegate.MODE_NIGHT_YES
            )) {
                instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(mode) }
                for (privacy in listOf(false, true)) {
                    val intent = Intent(
                        instrumentation.targetContext,
                        LegalActivity::class.java
                    ).putExtra("privacy", privacy)
                    ActivityScenario.launch<LegalActivity>(intent).use { scenario ->
                        scenario.recreate()
                        scenario.onActivity { activity ->
                            assertEquals(
                                activity.getString(if (privacy) R.string.settings_privacy else R.string.settings_terms),
                                activity.findViewById<MaterialToolbar>(R.id.legal_toolbar).title
                            )
                            assertEquals(
                                activity.getString(if (privacy) R.string.legal_privacy_intro_title else R.string.legal_terms_intro_title),
                                activity.findViewById<TextView>(R.id.legal_intro_title).text
                            )
                            val sections = activity.findViewById<LinearLayout>(R.id.legal_sections)
                            assertEquals(7, sections.childCount)
                            assertEquals(
                                activity.resources.getStringArray(if (privacy) R.array.legal_privacy_bodies else R.array.legal_terms_bodies)
                                    .last(),
                                sections.getChildAt(6)
                                    .findViewById<TextView>(R.id.legal_section_body).text.toString()
                            )
                        }
                        instrumentation.waitForIdleSync()
                        SystemClock.sleep(1000)
                        val folder = File(
                            instrumentation.targetContext.getExternalFilesDir(null),
                            "legal-review"
                        ).apply { mkdirs() }
                        val bitmap = instrumentation.uiAutomation.takeScreenshot()
                        File(
                            folder,
                            "${if (privacy) "privacy" else "terms"}-$mode.png"
                        ).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        bitmap.recycle()
                    }
                }
            }
        } finally {
            instrumentation.runOnMainSync { AppCompatDelegate.setDefaultNightMode(originalMode) }
        }
    }
}
