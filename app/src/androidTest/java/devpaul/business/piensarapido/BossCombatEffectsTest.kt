package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.BossCombatEffectsView
import devpaul.business.piensarapido.challenge.BossSceneView
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Mode
import devpaul.business.piensarapido.challenge.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class BossCombatEffectsTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun fixture(animate: Boolean = true, block: () -> Unit) {
        val prefs = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = prefs.all.toMap()
        val settings = listOf(Settings.Global.ANIMATOR_DURATION_SCALE, Settings.Global.WINDOW_ANIMATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE)
            .associateWith { Settings.Global.getString(context.contentResolver, it) }
        fun shell(command: String) { instrumentation.uiAutomation.executeShellCommand(command).use { fd -> FileInputStream(fd.fileDescriptor).use { it.readBytes() } } }
        try {
            settings.keys.forEach { shell("settings put global $it ${if (animate && it == Settings.Global.ANIMATOR_DURATION_SCALE) 1 else 0}") }
            val store = ChallengeStore(context, FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
            repeat(69) { store.record(it, 3, 100) }
            block()
        } finally {
            prefs.edit().clear().apply { backup.forEach { (key, value) -> when (value) {
                is String -> putString(key, value); is Int -> putInt(key, value); is Long -> putLong(key, value)
                is Float -> putFloat(key, value); is Boolean -> putBoolean(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } } }.commit()
            settings.forEach { (key, value) -> shell(if (value == null) "settings delete global $key" else "settings put global $key ${value.toFloatOrNull() ?: 1f}") }
        }
    }
    private fun launch(id: Int) = ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", id))
    private fun model(activity: ChallengeActivity) = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
    private fun effects(activity: ChallengeActivity) = activity.findViewById<BossCombatEffectsView>(R.id.challenge_boss_effects)
    // ActivityScenario.onActivity waits for UI idle; transient animations must be inspected before they finish.
    private fun duringEffects(block: (ChallengeActivity) -> Unit) {
        instrumentation.runOnMainSync {
            block(ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<ChallengeActivity>().single())
        }
    }
    private fun launchAnimatedBoss(id: Int) {
        context.startActivity(Intent(context, ChallengeActivity::class.java).putExtra("level", id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        repeat(60) {
            var ready = false
            instrumentation.runOnMainSync {
                ready = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<ChallengeActivity>()
                    .any { model(it).state.value?.level?.id == id && it.hasWindowFocus() }
            }
            if (ready) return
            SystemClock.sleep(50)
        }
        error("Boss $id did not resume")
    }
    private fun text(view: View): String = if (view is TextView) view.text.toString() else if (view is ViewGroup) (0 until view.childCount).joinToString(" ") { text(view.getChildAt(it)) } else ""
    private fun answer(activity: ChallengeActivity) {
        val vm = model(activity); val state = vm.state.value!!
        vm.answer(state.question.answer, state.token)
    }
    private fun awaitTransformation() {
        repeat(70) {
            var pending = false
            duringEffects { pending = model(it).bossTransitionPending }
            if (!pending) return
            SystemClock.sleep(40)
        }
        error("Boss transformation did not finish")
    }
    private fun bounds(view: View) = Rect().apply { view.getGlobalVisibleRect(this) }
    private fun assertSafe(activity: ChallengeActivity, expected: Int) {
        val effects = effects(activity)
        assertEquals(expected, effects.childCount)
        assertFalse(effects.isClickable)
        val arena = bounds(activity.findViewById(R.id.quest_space))
        val scene = activity.findViewById<BossSceneView>(R.id.challenge_boss)
        val boss = scene.characterBounds()
        val face = RectF(boss.left, boss.top, boss.right, boss.top + boss.height() / 2)
        val scenePosition = IntArray(2); scene.getLocationOnScreen(scenePosition)
        face.offset(scenePosition[0].toFloat(), scenePosition[1].toFloat())
        val origin = IntArray(2); effects.getLocationOnScreen(origin)
        val density = activity.resources.displayMetrics.density
        val cards = (0 until effects.childCount).map { effects.getChildAt(it) }
        cards.forEach { card ->
            assertTrue("The entire effect must fit the arena: ${bounds(card)} in $arena", arena.contains(bounds(card)))
            assertTrue(card.alpha > 0f)
            assertTrue("Effects must remain small, single-line pills", card.height <= 32 * density)
            val envelope = RectF(origin[0] + card.left - card.width * .03f,
                origin[1] + card.top - card.height * .03f - 10 * density,
                origin[0] + card.right + card.width * .03f, origin[1] + card.bottom + card.height * .03f)
            assertFalse("No frame of the animation may cover the boss's head", RectF.intersects(face, envelope))
        }
        if (model(activity).state.value!!.bossHit?.critical == true) {
            val damage = effects.findViewWithTag<View>("boss_effect_damage")
            assertEquals("Critical damage must stay at the right edge", arena.right - 12 * density, origin[0] + damage.right.toFloat(), 2f)
            assertEquals("Critical damage must stay at the bottom edge", arena.bottom - 18 * density, origin[1] + damage.bottom.toFloat(), 2f)
            effects.findViewWithTag<View>("boss_effect_combo")?.let { combo -> assertTrue(combo.right < damage.left) }
        }
        if (cards.size == 2) assertFalse("Damage and combo must not overlap", Rect.intersects(bounds(cards[0]), bounds(cards[1])))
    }
    private fun capture(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot()!!
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
    }

    @Test fun everyBossShowsCriticalAndComboDamageSafelyInBothPhases() = fixture {
        for (level in Campaign.levels.filter { it.mode == Mode.BOSS }) {
            launchAnimatedBoss(level.id)
            SystemClock.sleep(250)
            duringEffects { it.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE); answer(it) }
            SystemClock.sleep(320)
            duringEffects { activity ->
                assertSafe(activity, 1)
                assertTrue(text(effects(activity)).contains("¡CRÍTICO!"))
                assertTrue(text(effects(activity)).contains("−${level.critical} HP"))
            }
            if (level.world == 0) capture("boss-effects-critical.png")
            duringEffects { activity ->
                val vm = model(activity)
                while (vm.state.value!!.combo < 5) { vm.next(); answer(activity) }
            }
            awaitTransformation()
            SystemClock.sleep(320)
            duringEffects { activity ->
                assertSafe(activity, 2)
                assertTrue(text(effects(activity)).contains("Combo ×5"))
                assertTrue(effects(activity).contentDescription.contains("+150 HP extra"))
            }
            if (level.world == 0) capture("boss-effects-combo-five.png")
            duringEffects { activity ->
                val vm = model(activity)
                while (vm.state.value!!.hp > level.maxHp / 2) { vm.next(); answer(activity) }
            }
            awaitTransformation()
            duringEffects { activity ->
                val vm = model(activity)
                // Trigger a fresh hit after entering phase two; screenshot capture can outlive an earlier popup.
                vm.next(); answer(activity)
                assertEquals(Phase.FEEDBACK, vm.state.value!!.phase)
            }
            SystemClock.sleep(320)
            duringEffects { assertSafe(it, 2); it.finish() }
        }
    }

    @Test fun hitDoesNotReplayAfterTimerUpdatesRotationOrBackgroundAndRetryResetsIt() = fixture(animate = false) {
        launch(9).use { scenario ->
            scenario.onActivity { answer(it) }
            SystemClock.sleep(300)
            lateinit var card: View
            duringEffects { card = effects(it).getChildAt(0); assertSafe(it, 1) }
            SystemClock.sleep(200)
            duringEffects { assertSame(card, effects(it).getChildAt(0)) }
            scenario.recreate()
            duringEffects { assertEquals(0, effects(it).childCount) }
            scenario.moveToState(Lifecycle.State.CREATED); scenario.moveToState(Lifecycle.State.RESUMED)
            duringEffects {
                assertEquals(0, effects(it).childCount)
                model(it).retry(); answer(it)
            }
            SystemClock.sleep(300)
            duringEffects { assertSafe(it, 1) }
            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.onActivity { assertEquals(0, effects(it).childCount) }
        }
    }

    @Test fun reducedMotionKeepsFeedbackReadableAndOrdinaryLevelsHaveNoEffects() = fixture(animate = false) {
        launch(9).use { scenario ->
            scenario.onActivity { answer(it) }
            SystemClock.sleep(250)
            duringEffects { activity ->
                assertSafe(activity, 1)
                assertEquals(1f, effects(activity).getChildAt(0).scaleX)
                assertEquals(1f, effects(activity).getChildAt(0).alpha)
                model(activity).next()
                model(activity).answer(-1, model(activity).state.value!!.token)
            }
            SystemClock.sleep(250)
            duringEffects { activity ->
                assertSafe(activity, 1)
                assertTrue(text(effects(activity)).contains("−1 VIDA"))
                assertTrue(effects(activity).contentDescription.contains("La racha vuelve a 0"))
                model(activity).next()
            }
            SystemClock.sleep(3100)
            duringEffects { answer(it) }
            SystemClock.sleep(250)
            duringEffects { activity ->
                assertSafe(activity, 1)
                assertTrue(effects(activity).contentDescription.contains("¡BUEN GOLPE!"))
                assertTrue(text(effects(activity)).contains("−60 HP"))
            }
        }
        launch(0).use { scenario ->
            duringEffects { answer(it); assertEquals(View.GONE, effects(it).visibility); assertEquals(0, effects(it).childCount) }
        }
    }
}
