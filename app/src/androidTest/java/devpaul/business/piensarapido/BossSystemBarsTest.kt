package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import android.widget.ProgressBar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.BossSceneView
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Mode
import devpaul.business.piensarapido.challenge.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class BossSystemBarsTest {
    @Test fun everyBossIsCenteredInBothPhasesWithSafeControlsAndRestoredResults() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = preferences.all.toMap()
        val originalAnimation = Settings.Global.getString(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE)
        fun shell(command: String) { instrumentation.uiAutomation.executeShellCommand(command).use { fd -> FileInputStream(fd.fileDescriptor).use { it.readBytes() } } }
        fun capture(name: String) {
            SystemClock.sleep(350)
            repeat(10) {
                val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
                val contentIsVisible = (1..3).any { x -> (1..3).any { y ->
                    val pixel = bitmap.getPixel(bitmap.width * x / 4, bitmap.height * y / 4)
                    Color.red(pixel) + Color.green(pixel) + Color.blue(pixel) > 60
                } }
                if (contentIsVisible) {
                    File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bitmap.recycle()
                    return
                }
                bitmap.recycle()
                SystemClock.sleep(250)
            }
            error("The emulator did not present the game surface for $name")
        }
        try {
            shell("settings put global animator_duration_scale 0")
            var normalStatus = 0; var normalNavigation = 0
            ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 0)).use { scenario ->
                scenario.onActivity {
                    normalStatus = it.window.statusBarColor; normalNavigation = it.window.navigationBarColor
                    assertNotEquals(Color.TRANSPARENT, normalStatus)
                    val location = IntArray(2); it.findViewById<View>(R.id.quest_stage).getLocationOnScreen(location)
                    assertTrue("Regular gameplay should retain its original status bar", location[1] > 0)
                }
            }
            val identity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
            val store = ChallengeStore(context, identity)
            repeat(Campaign.levels.lastIndex) { store.record(it, 3, 100) }
            Campaign.levels.filter { it.mode == Mode.BOSS }.forEach { level ->
                ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", level.id)).use { scenario ->
                    lateinit var model: ChallengeViewModel
                    scenario.onActivity {
                        it.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        model = ViewModelProvider(it).get(ChallengeViewModel::class.java)
                    }
                    instrumentation.waitForIdleSync()
                    capture("boss-${level.world + 1}-phase-1.png")
                    scenario.onActivity { assertBossBounds(it) }
                    scenario.onActivity { assertHealthColor(it, 0xff8bc34a.toInt()) }
                    scenario.onActivity {
                        while (model.state.value!!.hp > level.maxHp / 2) {
                            val state = model.state.value!!; model.answer(state.question.answer, state.token)
                            model.completeBossTransition(); model.next()
                        }
                    }
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { assertBossBounds(it) }
                    scenario.onActivity {
                        val expected = intArrayOf(0xffef4444.toInt(), 0xffd99b24.toInt(), 0xfff97316.toInt(), 0xff38bdf8.toInt(),
                            0xffec4899.toInt(), 0xffd9469e.toInt(), 0xfffbbf24.toInt())
                        assertHealthColor(it, expected[level.world])
                    }
                    capture("boss-${level.world + 1}-phase-2.png")
                    scenario.onActivity {
                        repeat(3) { model.answer(-1, model.state.value!!.token); model.next() }
                        assertEquals(Phase.FINISHED, model.state.value!!.phase)
                    }
                    instrumentation.waitForIdleSync()
                    scenario.onActivity {
                        assertEquals(normalStatus, it.window.statusBarColor)
                        assertEquals(normalNavigation, it.window.navigationBarColor)
                        val location = IntArray(2); it.findViewById<View>(R.id.quest_stage).getLocationOnScreen(location)
                        assertTrue("Results should return to the normal content bounds", location[1] > 0)
                        assertEquals(0, it.findViewById<View>(R.id.quest_game_scroll).paddingTop)
                        model.retry()
                    }
                    instrumentation.waitForIdleSync()
                    scenario.onActivity { assertBossBounds(it) }
                    scenario.onActivity { assertHealthColor(it, 0xff8bc34a.toInt()) }
                }
            }
        } finally {
            preferences.edit().clear().apply { backup.forEach { (key, value) -> when (value) {
                is String -> putString(key, value)
                is Int -> putInt(key, value)
                is Long -> putLong(key, value)
                is Float -> putFloat(key, value)
                is Boolean -> putBoolean(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } } }.commit()
            shell(if (originalAnimation == null) "settings delete global animator_duration_scale" else "settings put global animator_duration_scale ${originalAnimation.toFloatOrNull() ?: 1f}")
        }
    }
    private fun assertHealthColor(activity: ChallengeActivity, expected: Int) {
        val bar = activity.findViewById<ProgressBar>(R.id.challenge_progress)
        val image = Bitmap.createBitmap(bar.width, bar.height, Bitmap.Config.ARGB_8888)
        bar.draw(Canvas(image))
        assertEquals("The rendered HP bar must match the current boss phase", expected, image.getPixel(bar.width / 20, bar.height / 2))
        image.recycle()
    }
    private fun assertBossBounds(activity: ChallengeActivity) {
        assertEquals(Color.TRANSPARENT, activity.window.statusBarColor)
        assertEquals(Color.TRANSPARENT, activity.window.navigationBarColor)
        val root = activity.findViewById<View>(R.id.quest_stage)
        val origin = IntArray(2); root.getLocationOnScreen(origin)
        assertEquals("The game canvas should reach the top of the display", 0, origin[1])
        val background = activity.findViewById<BossSceneView>(R.id.challenge_boss)
        val backgroundPosition = IntArray(2); background.getLocationOnScreen(backgroundPosition)
        assertEquals(View.VISIBLE, background.visibility)
        assertEquals(0, backgroundPosition[0]); assertEquals(0, backgroundPosition[1])
        assertEquals(root.width, background.width); assertEquals(root.height, background.height)
        val insets = ViewCompat.getRootWindowInsets(root)!!.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val close = activity.findViewById<View>(R.id.challenge_back)
        val closePosition = IntArray(2); close.getLocationOnScreen(closePosition)
        assertTrue(closePosition[1] >= insets.top)
        val options = activity.findViewById<ViewGroup>(R.id.challenge_options)
        val lastRow = options.getChildAt(options.childCount - 1)
        val rowPosition = IntArray(2); lastRow.getLocationOnScreen(rowPosition)
        assertTrue("Answers must stay above system navigation: bottom=${rowPosition[1] + lastRow.height}, safe=${root.height - insets.bottom}, heightDp=${activity.resources.configuration.screenHeightDp}", rowPosition[1] + lastRow.height <= root.height - insets.bottom)
        val arena = activity.findViewById<View>(R.id.quest_space)
        val arenaPosition = IntArray(2); arena.getLocationOnScreen(arenaPosition)
        val artwork = background.characterBounds()
        val banner = activity.findViewById<View>(R.id.quest_banner)
        val bannerPosition = IntArray(2); banner.getLocationOnScreen(bannerPosition)
        val questionPosition = IntArray(2); activity.findViewById<View>(R.id.quest_question_card).getLocationOnScreen(questionPosition)
        assertTrue("The boss body must stay below the HUD", artwork.top >= bannerPosition[1] + banner.height)
        assertTrue("The question card must never cover the boss body", artwork.bottom <= questionPosition[1])
        assertTrue("The boss body must fit horizontally", artwork.left >= 0 && artwork.right <= root.width)
        assertTrue("The boss must remain prominent in the arena", artwork.height() >= arena.height * .60f)
        assertEquals("The boss must be horizontally centered", root.width / 2f, artwork.centerX(), 1f)
        assertEquals("The boss must be vertically centered in its own arena", arenaPosition[1] + arena.height / 2f, artwork.centerY(), 1f)
        background.cameraZoom = 1.035f
        val pulsing = background.characterBounds()
        assertTrue("The pulse must not put the boss behind the HUD or question card", pulsing.top >= bannerPosition[1] + banner.height && pulsing.bottom <= questionPosition[1])
        background.cameraZoom = 1f
        val question = activity.findViewById<TextView>(R.id.challenge_question)
        assertTrue("The operation must remain legible", question.textSize / activity.resources.displayMetrics.scaledDensity >= 28f)
        val answer = (lastRow as ViewGroup).getChildAt(0) as ViewGroup
        assertTrue("Answer buttons must retain accessible touch targets", answer.getChildAt(0).height >= 48 * activity.resources.displayMetrics.density)
        assertFalse(WindowInsetsControllerCompat(activity.window, activity.window.decorView).isAppearanceLightStatusBars)
        if (Build.VERSION.SDK_INT >= 29) assertFalse(activity.window.isNavigationBarContrastEnforced)
    }
}
