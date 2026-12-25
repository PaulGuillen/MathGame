package devpaul.business.piensarapido

import android.os.SystemClock
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoadingAnimationTest {
    @Test
    fun spinnerChangesBetweenRenderedFramesAndRestarts() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var loading: CompactLoadingDialog
            scenario.onActivity { activity -> loading = CompactLoadingDialog(activity) }
            repeat(2) {
                scenario.onActivity { loading.show() }
                instrumentation.waitForIdleSync()
                SystemClock.sleep(500)
                val location = IntArray(2)
                var width = 0
                var height = 0
                scenario.onActivity {
                    val spinner = loading.findViewById<View>(R.id.loading_spinner)
                    spinner.getLocationOnScreen(location)
                    width = spinner.width
                    height = spinner.height
                }
                fun pixels(): IntArray {
                    val screenshot = instrumentation.uiAutomation.takeScreenshot()
                    return IntArray(width * height).also { pixels ->
                        screenshot.getPixels(
                            pixels,
                            0,
                            width,
                            location[0],
                            location[1],
                            width,
                            height
                        )
                        screenshot.recycle()
                    }
                }

                val first = pixels()
                SystemClock.sleep(300)
                val second = pixels()
                scenario.onActivity { loading.dismiss() }
                assertTrue(
                    "The loading indicator must animate, including after reopening",
                    first.indices.count { first[it] != second[it] } > 25)
            }
        }
    }
}
