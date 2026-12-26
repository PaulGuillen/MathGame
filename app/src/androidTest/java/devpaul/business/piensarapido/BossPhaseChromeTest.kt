package devpaul.business.piensarapido

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.LayoutInflater
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Mode
import devpaul.business.piensarapido.challenge.Phase
import devpaul.business.piensarapido.challenge.BossPhaseChrome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class BossPhaseChromeTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun buttons(view: View): List<MaterialButton> = when (view) {
        is MaterialButton -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { buttons(view.getChildAt(it)) }
        else -> emptyList()
    }
    private fun model(activity: ChallengeActivity) = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
    private fun capture(name: String) {
        instrumentation.waitForIdleSync(); SystemClock.sleep(180)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()!!
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
    }
    private fun numericColors(activity: ChallengeActivity) = listOf(R.id.challenge_question, R.id.quest_round_progress, R.id.quest_clock, R.id.quest_timer_value)
        .map { activity.findViewById<TextView>(it).currentTextColor }
    private fun assertAnswerColors(activity: ChallengeActivity) {
        val expected = listOf(0xff3b5bdb.toInt(), 0xffc92a5a.toInt(), 0xfff59f00.toInt(), 0xff6741d9.toInt())
        val choices = buttons(activity.findViewById(R.id.challenge_options))
        assertEquals(if (model(activity).state.value!!.question.boolean) 2 else 4, choices.size)
        choices.forEachIndexed { index, button ->
            assertEquals(expected[index], button.backgroundTintList!!.defaultColor)
            assertEquals(if (index == 2) 0xff191d14.toInt() else Color.WHITE, button.currentTextColor)
        }
    }
    private fun assertNeutral(activity: ChallengeActivity) {
        val card = activity.findViewById<MaterialCardView>(R.id.quest_question_card)
        assertEquals(ContextCompat.getColor(activity, R.color.challenge_map_surface), card.cardBackgroundColor.defaultColor)
        assertEquals(ContextCompat.getColor(activity, R.color.challenge_map_outline), card.strokeColor)
        assertEquals(0xff396600.toInt(), activity.findViewById<MaterialButton>(R.id.challenge_next).backgroundTintList!!.defaultColor)
    }

    @Test fun nightPaletteKeepsNumericStylesAndReadableContrast() {
        instrumentation.runOnMainSync {
            val configuration = Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }
            val night = ContextThemeWrapper(context, R.style.Theme_PiensaRapido).apply { applyOverrideConfiguration(configuration) }
            val root = LayoutInflater.from(night).inflate(R.layout.activity_challenge, null, false)
            val numberIds = listOf(R.id.challenge_question, R.id.quest_round_progress, R.id.quest_clock, R.id.quest_timer_value)
            val original = numberIds.map { root.findViewById<TextView>(it).currentTextColor }
            val chrome = BossPhaseChrome(root)
            for (world in Campaign.worlds.indices) {
                val theme = chrome.apply(world)!!
                assertEquals(original, numberIds.map { root.findViewById<TextView>(it).currentTextColor })
                assertTrue(ColorUtils.calculateContrast(theme.emphasis, theme.surface) >= 4.5)
                assertTrue(ColorUtils.calculateContrast(root.findViewById<TextView>(R.id.challenge_question).currentTextColor, theme.surface) >= 4.5)
                assertTrue(ColorUtils.calculateContrast(root.findViewById<TextView>(R.id.quest_clock).currentTextColor, theme.combo) >= 4.5)
                assertTrue(ColorUtils.calculateContrast(Color.WHITE, theme.action) >= 4.5)
            }
        }
    }

    @Test fun everyBossThemesOnlyItsChromeInPhaseTwoAndRestoresOnRetry() {
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = preferences.all.toMap()
        val animations = listOf(Settings.Global.ANIMATOR_DURATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE, Settings.Global.WINDOW_ANIMATION_SCALE)
            .associateWith { Settings.Global.getString(context.contentResolver, it) }
        fun shell(command: String) { instrumentation.uiAutomation.executeShellCommand(command).use { fd -> FileInputStream(fd.fileDescriptor).use { it.readBytes() } } }
        try {
            animations.keys.forEach { shell("settings put global $it 0") }
            val store = ChallengeStore(context, FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
            repeat(69) { store.record(it, 3, 100) }
            val accents = listOf(0xffef4444.toInt(), 0xffd99b24.toInt(), 0xfff97316.toInt(), 0xff38bdf8.toInt(),
                0xffec4899.toInt(), 0xffd9469e.toInt(), 0xfffbbf24.toInt())
            for (level in Campaign.levels.filter { it.mode == Mode.BOSS }) {
                ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", level.id)).use { scenario ->
                    var originalNumbers = emptyList<Int>()
                    lateinit var originalQuestionTypeface: Typeface
                    var themedFill = 0; var themedButton = 0
                    scenario.onActivity { activity ->
                        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        assertNeutral(activity); assertAnswerColors(activity)
                        originalNumbers = numericColors(activity)
                        originalQuestionTypeface = activity.findViewById<TextView>(R.id.challenge_question).typeface
                        val vm = model(activity)
                        while (vm.state.value!!.hp > level.maxHp / 2) {
                            val state = vm.state.value!!; vm.answer(state.question.answer, state.token)
                            vm.completeBossTransition(); vm.next()
                        }
                    }
                    scenario.onActivity { activity ->
                        val card = activity.findViewById<MaterialCardView>(R.id.quest_question_card)
                        themedFill = card.cardBackgroundColor.defaultColor
                        assertNotEquals(ContextCompat.getColor(activity, R.color.challenge_map_surface), themedFill)
                        assertEquals(accents[level.world], card.strokeColor)
                        themedButton = activity.findViewById<MaterialButton>(R.id.challenge_next).backgroundTintList!!.defaultColor
                        assertNotEquals(0xff396600.toInt(), themedButton)
                        assertTrue(ColorUtils.calculateContrast(Color.WHITE, themedButton) >= 4.5)
                        assertTrue(ColorUtils.calculateContrast(activity.findViewById<TextView>(R.id.challenge_heading).currentTextColor, themedFill) >= 4.5)
                        assertEquals(originalNumbers, numericColors(activity))
                        assertEquals(originalQuestionTypeface, activity.findViewById<TextView>(R.id.challenge_question).typeface)
                        assertAnswerColors(activity)
                    }
                    if (level.world in listOf(0, 3)) capture("boss-phase-theme-${level.world + 1}-choices.png")
                    scenario.recreate()
                    scenario.onActivity { activity ->
                        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        assertEquals(themedFill, activity.findViewById<MaterialCardView>(R.id.quest_question_card).cardBackgroundColor.defaultColor)
                        assertEquals(originalNumbers, numericColors(activity)); assertAnswerColors(activity)
                        val vm = model(activity); vm.answer(vm.state.value!!.question.answer, vm.state.value!!.token)
                        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.challenge_next).visibility)
                        assertEquals(themedButton, activity.findViewById<MaterialButton>(R.id.challenge_next).backgroundTintList!!.defaultColor)
                    }
                    if (level.world in listOf(0, 3)) capture("boss-phase-theme-${level.world + 1}-next.png")
                    scenario.onActivity { activity ->
                        val vm = model(activity)
                        vm.next()
                        repeat(3) { vm.answer(-1, vm.state.value!!.token); vm.next() }
                        assertEquals(Phase.FINISHED, vm.state.value!!.phase)
                        assertNeutral(activity)
                        vm.retry()
                        assertNeutral(activity)
                        assertEquals(originalNumbers, numericColors(activity)); assertAnswerColors(activity)
                    }
                }
            }
        } finally {
            preferences.edit().clear().apply { backup.forEach { (key, value) -> when (value) {
                is String -> putString(key, value); is Int -> putInt(key, value); is Long -> putLong(key, value)
                is Float -> putFloat(key, value); is Boolean -> putBoolean(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } } }.commit()
            animations.forEach { (key, value) -> shell(if (value == null) "settings delete global $key" else "settings put global $key ${value.toFloatOrNull() ?: 1f}") }
        }
    }
}
