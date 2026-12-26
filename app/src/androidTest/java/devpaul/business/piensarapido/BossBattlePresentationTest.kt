package devpaul.business.piensarapido

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import androidx.appcompat.view.ContextThemeWrapper
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.BossAudioPreferences
import devpaul.business.piensarapido.challenge.BossAudioSettingsView
import devpaul.business.piensarapido.challenge.BossBattleAudio
import devpaul.business.piensarapido.challenge.BossCue
import devpaul.business.piensarapido.challenge.BossPhaseTransitionView
import devpaul.business.piensarapido.challenge.BossSceneView
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ChallengeViewModel
import devpaul.business.piensarapido.challenge.Mode
import devpaul.business.piensarapido.challenge.Phase
import devpaul.business.piensarapido.challenge.RoundState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
class BossBattlePresentationTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val identity get() = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
    private fun main(block: () -> Unit) = instrumentation.runOnMainSync(block)
    private fun shell(command: String) { instrumentation.uiAutomation.executeShellCommand(command).use { fd -> FileInputStream(fd.fileDescriptor).use { it.readBytes() } } }
    private fun fixture(animated: Boolean = false, block: () -> Unit) {
        val files = listOf("challenge_campaign_v1", BossAudioPreferences.FILE).associateWith { context.getSharedPreferences(it, Context.MODE_PRIVATE).all.toMap() }
        val scales = listOf(Settings.Global.ANIMATOR_DURATION_SCALE, Settings.Global.WINDOW_ANIMATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE).associateWith { Settings.Global.getString(context.contentResolver, it) }
        try {
            scales.keys.forEach { shell("settings put global $it ${if (animated && it == Settings.Global.ANIMATOR_DURATION_SCALE) 1 else 0}") }
            context.getSharedPreferences(BossAudioPreferences.FILE, 0).edit().clear().commit()
            val store = ChallengeStore(context, identity)
            repeat(69) { store.record(it, 3, 100) }
            block()
        } finally {
            main { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<ChallengeActivity>().forEach { it.finish() } }
            files.forEach { (file, values) -> context.getSharedPreferences(file, 0).edit().clear().apply { values.forEach { (key, value) -> when (value) {
                is String -> putString(key, value); is Int -> putInt(key, value); is Float -> putFloat(key, value)
                is Long -> putLong(key, value); is Boolean -> putBoolean(key, value); is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } } }.commit() }
            scales.forEach { (key, value) -> shell(if (value == null) "settings delete global $key" else "settings put global $key ${value.toFloatOrNull() ?: 1f}") }
        }
    }
    private fun model(activity: ChallengeActivity) = ViewModelProvider(activity).get(ChallengeViewModel::class.java)
    private fun activity() = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<ChallengeActivity>().single()
    private fun crossThreshold(vm: ChallengeViewModel) {
        repeat(100) {
            if (vm.bossTransitionPending) return
            val state = vm.state.value!!
            if (state.phase == Phase.FEEDBACK) vm.next()
            val question = vm.state.value!!
            vm.answer(question.question.answer, question.token)
        }
        error("Boss never reached phase two")
    }
    private fun await(check: () -> Boolean) {
        repeat(100) { var done = false; main { done = check() }; if (done) return; SystemClock.sleep(40) }
        error("Timed out waiting for presentation")
    }
    private fun capture(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Screenshot unavailable")
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    @Test fun everyBossFreezesDeadlinesAndRejectsInputUntilTransformationCompletes() = fixture {
        for (level in Campaign.levels.filter { it.mode == Mode.BOSS }) {
            lateinit var vm: ChallengeViewModel
            main { vm = ChallengeViewModel(context.applicationContext as Application); vm.start(level.id, identity); vm.resume(); crossThreshold(vm) }
            try {
                lateinit var frozen: RoundState
                main {
                    frozen = vm.state.value!!
                    assertTrue(frozen.paused); assertTrue(vm.bossTransitionPending)
                    assertTrue(vm.consumeBossTransformation()); assertFalse(vm.consumeBossTransformation())
                    vm.answer(-1, frozen.token); vm.next(); assertEquals(frozen, vm.state.value)
                }
                SystemClock.sleep(350)
                main {
                    assertEquals(frozen.remaining, vm.state.value!!.remaining)
                    assertEquals(frozen.elapsed, vm.state.value!!.elapsed)
                    assertEquals(frozen.questionElapsed, vm.state.value!!.questionElapsed)
                    vm.completeBossTransition(); assertFalse(vm.state.value!!.paused)
                    repeat(100) {
                        if (vm.state.value!!.phase != Phase.FINISHED) {
                            if (vm.state.value!!.phase == Phase.FEEDBACK) vm.next()
                            val state = vm.state.value!!; vm.answer(state.question.answer, state.token)
                            assertFalse(vm.bossTransitionPending)
                        }
                    }
                    assertEquals(Phase.FINISHED, vm.state.value!!.phase)
                    assertTrue(vm.consumeBossResult()); assertFalse(vm.consumeBossResult())
                    vm.retry(); crossThreshold(vm); assertTrue(vm.consumeBossTransformation())
                }
            } finally { main { vm.pause() } }
        }
    }

    @Test fun animatedTransformationKeepsTheBossVisibleAndSettlesIntoPhaseTwo() = fixture(animated = true) {
        context.startActivity(Intent(context, ChallengeActivity::class.java).putExtra("level", 39).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        await { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<ChallengeActivity>().any { it.hasWindowFocus() } }
        main { activity().window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE); crossThreshold(model(activity())) }
        await { activity().findViewById<BossPhaseTransitionView>(R.id.boss_phase_transition).running }
        SystemClock.sleep(850)
        main {
            val activity = activity()
            assertTrue(model(activity).bossTransitionPending)
            assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.challenge_boss).visibility)
            assertEquals(View.GONE, activity.findViewById<View>(R.id.challenge_next).visibility)
            val scene = activity.findViewById<BossSceneView>(R.id.challenge_boss)
            val face = scene.characterBounds()
            val question = activity.findViewById<View>(R.id.quest_question_card)
            val location = IntArray(2); question.getLocationInWindow(location)
            assertTrue(face.top + face.height() / 2 < location[1])
        }
        capture("boss-transform-energy.png")
        await { !model(activity()).bossTransitionPending }
        main { assertEquals(View.GONE, activity().findViewById<View>(R.id.boss_phase_transition).visibility); model(activity()).next() }
        SystemClock.sleep(250)
        capture("boss-transform-phase-two.png")
    }

    @Test fun rotationFinishesTheTransitionWithoutReplayingItAndRetryRestoresPhaseOne() = fixture {
        ActivityScenario.launch<ChallengeActivity>(Intent(context, ChallengeActivity::class.java).putExtra("level", 9)).use { scenario ->
            main { crossThreshold(model(activity())); activity().recreate() }
            instrumentation.waitForIdleSync()
            scenario.onActivity {
                val vm = model(it)
                assertFalse(vm.bossTransitionPending)
                assertTrue(vm.state.value!!.hp <= vm.state.value!!.level.maxHp / 2)
                assertEquals(View.GONE, it.findViewById<View>(R.id.boss_phase_transition).visibility)
                assertFalse(vm.consumeBossTransformation())
                vm.retry(); assertEquals(vm.state.value!!.level.maxHp, vm.state.value!!.hp)
                assertFalse(vm.bossTransitionPending)
                crossThreshold(vm)
            }
            // Animation scale zero still uses a brief dissolve, not camera movement or shaking.
            SystemClock.sleep(350)
            scenario.onActivity {
                assertFalse(model(it).bossTransitionPending)
                assertEquals(1f, it.findViewById<BossSceneView>(R.id.challenge_boss).cameraZoom)
                assertEquals(0f, it.findViewById<BossSceneView>(R.id.challenge_boss).translationX)
            }
        }
    }

    @Test fun audioHonorsIndependentPreferencesAndStopsOnPauseAndRelease() = fixture {
        lateinit var audio: BossBattleAudio
        val level = Campaign.levels.first { it.mode == Mode.BOSS }
        val vm = ChallengeViewModel(context.applicationContext as Application)
        main { vm.start(level.id, identity); audio = BossBattleAudio(context); audio.render(vm.state.value!!.copy(paused = false), false); audio.resume() }
        try {
            await { audio.effectsReady && audio.musicPlaying }
            main { audio.cue(BossCue.HIT); assertEquals(BossCue.HIT, audio.lastCue); assertEquals(1, audio.cueCount) }
            main { BossAudioPreferences(context).effectsEnabled = false }
            main { audio.cue(BossCue.CRITICAL); assertEquals(1, audio.cueCount) }
            main { BossAudioPreferences(context).musicEnabled = false }
            SystemClock.sleep(450)
            main { assertFalse(audio.musicPlaying); BossAudioPreferences(context).effectsEnabled = true }
            main { audio.cue(BossCue.TRANSFORM); assertEquals(BossCue.TRANSFORM, audio.lastCue); audio.pause() }
            main { val count = audio.cueCount; audio.cue(BossCue.VICTORY); assertEquals(count, audio.cueCount); assertFalse(audio.musicPlaying) }
            main { BossAudioPreferences(context).musicEnabled = true; audio.resume() }
            await { audio.musicPlaying }
            main { audio.render(vm.state.value!!.copy(paused = false, hp = level.maxHp / 2), false) }
            SystemClock.sleep(450)
            main { audio.render(vm.state.value!!.copy(paused = false, hp = 0, phase = Phase.FINISHED), false); audio.cue(BossCue.VICTORY) }
            SystemClock.sleep(450)
            main { assertFalse(audio.musicPlaying); audio.release(); audio.cue(BossCue.DEFEAT); assertEquals(BossCue.VICTORY, audio.lastCue) }
        } finally { main { audio.release(); vm.pause() } }
    }

    @Test fun settingsPersistMusicAndEffectsIndependently() = fixture {
        main {
            val theme = ContextThemeWrapper(context, R.style.Theme_PiensaRapido)
            val controls = BossAudioSettingsView(theme)
            controls.findViewById<SwitchMaterial>(R.id.boss_music_enabled).performClick()
            val preferences = BossAudioPreferences(context)
            assertFalse(preferences.musicEnabled); assertTrue(preferences.effectsEnabled)
            preferences.musicVolume = .15f; preferences.effectsVolume = .70f
            val recreated = BossAudioSettingsView(theme)
            assertFalse(recreated.findViewById<SwitchMaterial>(R.id.boss_music_enabled).isChecked)
            assertTrue(recreated.findViewById<SwitchMaterial>(R.id.boss_effects_enabled).isChecked)
            assertEquals(.15f, BossAudioPreferences(context).musicVolume)
            assertEquals(.70f, BossAudioPreferences(context).effectsVolume)
        }
    }
}
