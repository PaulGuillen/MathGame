package devpaul.business.piensarapido

import android.graphics.Bitmap
import android.os.SystemClock
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.viewpager.widget.ViewPager
import com.google.android.material.button.MaterialButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OnboardingDesignTest {
    @Test
    fun indicatorsAndNativeBarsFollowEachPage() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val preferences = context.getSharedPreferences("pref", 0)
        val existed = preferences.contains("isFirstTImeRun")
        val original = preferences.getBoolean("isFirstTImeRun", false)
        preferences.edit().putBoolean("isFirstTImeRun", false).commit()
        try {
            ActivityScenario.launch(OnBoardingActivity::class.java).use { scenario ->
                for (position in 0..2) {
                    scenario.onActivity { activity ->
                        activity.findViewById<ViewPager>(R.id.screenViewPager)
                            .setCurrentItem(position, false)
                        val dots = activity.findViewById<LinearLayout>(R.id.tab_indicator)
                        assertEquals(3, dots.childCount)
                        val density = activity.resources.displayMetrics.density
                        repeat(3) { index ->
                            assertEquals(
                                ((if (index == position) 24 else 10) * density).toInt(),
                                dots.getChildAt(index).layoutParams.width
                            )
                        }
                        assertTrue(
                            WindowInsetsControllerCompat(
                                activity.window,
                                activity.window.decorView
                            ).isAppearanceLightStatusBars
                        )
                        assertEquals(
                            activity.getString(R.string.design_step, position + 1),
                            activity.findViewById<TextView>(R.id.onboarding_step).text
                        )
                    }
                    SystemClock.sleep(1200)
                    instrumentation.waitForIdleSync()
                    val folder = File(
                        context.getExternalFilesDir(null),
                        "onboarding-review"
                    ).apply { mkdirs() }
                    val bitmap = instrumentation.uiAutomation.takeScreenshot()
                    File(folder, "paso-${position + 1}.png").outputStream()
                        .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bitmap.recycle()
                }
                scenario.onActivity { activity ->
                    activity.findViewById<TextView>(R.id.onboarding_skip).performClick()
                    assertEquals(
                        1,
                        activity.findViewById<ViewPager>(R.id.screenViewPager).currentItem
                    )
                    activity.findViewById<MaterialButton>(R.id.next).performClick()
                    assertEquals(
                        2,
                        activity.findViewById<ViewPager>(R.id.screenViewPager).currentItem
                    )
                }
            }
        } finally {
            val editor = preferences.edit()
            if (existed) editor.putBoolean(
                "isFirstTImeRun",
                original
            ) else editor.remove("isFirstTImeRun")
            editor.commit()
        }
    }
}
