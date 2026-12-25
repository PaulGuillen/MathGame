package devpaul.business.piensarapido

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.GameOperation
import devpaul.business.piensarapido.activities.detaildashboard.game.GameResultUi
import devpaul.business.piensarapido.activities.detaildashboard.game.LevelActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.sum.GameOverSumaActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PracticeFlowTest {
    @Test
    fun changingDifficultyDuringPlayResetsTheRoundAndKeepsOnlyTheNewScore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch<LevelActivity>(
            Intent(
                context,
                LevelActivity::class.java
            ).putExtra("sum", "+")
        ).use { scenario ->
            scenario.onActivity { it.findViewById<View>(R.id.cardview_facil).performClick() }
            SystemClock.sleep(2200)
            scenario.onActivity { activity ->
                assertTrue(Regex("\\d+").find(activity.findViewById<TextView>(R.id.tvTimer).text)!!.value.toInt() < 30)
                val levelIds = listOf(
                    R.id.cardview_intermedio,
                    R.id.cardview_avanzado,
                    R.id.cardview_experto,
                    R.id.cardview_facil
                )
                val levelKeys = listOf("intermedio", "avanzado", "experto", "facil")
                levelIds.forEachIndexed { index, id ->
                    val numbers =
                        Regex("\\d+").findAll(activity.findViewById<TextView>(R.id.tvSum).text)
                            .map { it.value.toInt() }.toList()
                    listOf(
                        R.id.btn0,
                        R.id.btn1,
                        R.id.btn2,
                        R.id.btn3
                    ).map { activity.findViewById<Button>(it) }
                        .first { it.text.toString().toInt() == numbers.sum() }.performClick()
                    assertEquals(
                        "1/1",
                        activity.findViewById<TextView>(R.id.tvPoints).text.toString()
                    )
                    val previousTimer = activity.countDownTimer
                    activity.findViewById<View>(id).performClick()
                    assertNotSame(previousTimer, activity.countDownTimer)
                    assertEquals(
                        "0/0",
                        activity.findViewById<TextView>(R.id.tvPoints).text.toString()
                    )
                    assertEquals(
                        activity.getString(R.string.practice_seconds, 30),
                        activity.findViewById<TextView>(R.id.tvTimer).text.toString()
                    )
                    assertTrue(activity.findViewById<View>(id).isSelected)
                    assertEquals(
                        activity.getString(R.string.game_answer_hint),
                        activity.findViewById<TextView>(R.id.tvResult).text.toString()
                    )
                    val result = activity.resultIntent()
                    assertEquals(levelKeys[index], result.getStringExtra("level"))
                    assertEquals(0, result.getIntExtra("points", -1))
                    assertEquals(0, result.getIntExtra("numberQuestions", -1))
                    val currentTimer = activity.countDownTimer
                    activity.findViewById<View>(id).performClick()
                    assertSame(currentTimer, activity.countDownTimer)
                }
            }
            scenario.recreate()
            scenario.onActivity {
                assertEquals("0/0", it.findViewById<TextView>(R.id.tvPoints).text.toString())
                assertTrue(it.findViewById<View>(R.id.cardview_facil).isSelected)
            }
        }
    }

    @Test
    fun replayStartsTheSelectedDifficultyAndFinishingUsesAnsweredQuestions() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch<LevelActivity>(
            Intent(instrumentation.targetContext, LevelActivity::class.java)
                .putExtra("sum", "+").putExtra("level", "intermedio")
                .putExtra("startImmediately", true)
        ).use { scenario ->
            scenario.onActivity { activity ->
                assertTrue(activity.findViewById<View>(R.id.cardview_intermedio).isSelected)
                assertTrue(activity.findViewById<Button>(R.id.btn0).isEnabled)
                val operands =
                    Regex("\\d+").findAll(activity.findViewById<TextView>(R.id.tvSum).text)
                        .map { it.value.toInt() }.toList()
                listOf(
                    R.id.btn0,
                    R.id.btn1,
                    R.id.btn2,
                    R.id.btn3
                ).map { activity.findViewById<Button>(it) }
                    .first { it.text.toString().toInt() == operands.sum() }.performClick()
                val result = activity.resultIntent()
                assertEquals(GameOverSumaActivity::class.java.name, result.component?.className)
                assertEquals(1, result.getIntExtra("points", -1))
                assertEquals(1, result.getIntExtra("numberQuestions", -1))
                assertEquals(0, result.getIntExtra("incorrectAnswers", -1))
                assertEquals("intermedio", result.getStringExtra("level"))
            }
        }
    }

    @Test
    fun countdownWaitsForLevelSelectionAndSurvivesRecreationWithoutResetting() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch<LevelActivity>(
            Intent(
                context,
                LevelActivity::class.java
            ).putExtra("sum", "+")
        ).use { scenario ->
            scenario.onActivity { activity ->
                assertNull(activity.countDownTimer)
                assertFalse(activity.findViewById<View>(R.id.game_question_card).isClickable)
                assertFalse(activity.findViewById<View>(R.id.game_question_card).performClick())
                assertEquals(
                    activity.getString(R.string.practice_seconds, 30),
                    activity.findViewById<TextView>(R.id.tvTimer).text.toString()
                )
                listOf(
                    R.id.cardview_facil,
                    R.id.cardview_intermedio,
                    R.id.cardview_avanzado,
                    R.id.cardview_experto
                ).forEach {
                    assertFalse(activity.findViewById<View>(it).isSelected)
                }
                assertFalse(activity.findViewById<Button>(R.id.btn0).isEnabled)
            }
            SystemClock.sleep(1200)
            capture("antes-de-comenzar")
            scenario.onActivity { activity ->
                assertEquals(
                    activity.getString(R.string.practice_seconds, 30),
                    activity.findViewById<TextView>(R.id.tvTimer).text.toString()
                )
                activity.findViewById<View>(R.id.cardview_facil).performClick()
                assertTrue(activity.findViewById<View>(R.id.cardview_facil).isSelected)
                assertTrue(activity.findViewById<View>(R.id.cardview_intermedio).isEnabled)
                val operands =
                    Regex("\\d+").findAll(activity.findViewById<TextView>(R.id.tvSum).text)
                        .map { it.value.toInt() }.toList()
                val answer = operands.sum()
                listOf(
                    R.id.btn0,
                    R.id.btn1,
                    R.id.btn2,
                    R.id.btn3
                ).map { activity.findViewById<Button>(it) }
                    .first { it.text.toString().toInt() == answer }.performClick()
                assertEquals("1/1", activity.findViewById<TextView>(R.id.tvPoints).text.toString())
            }
            SystemClock.sleep(2200)
            var before = 0
            var question = ""
            scenario.onActivity {
                before =
                    Regex("\\d+").find(it.findViewById<TextView>(R.id.tvTimer).text)!!.value.toInt()
                question = it.findViewById<TextView>(R.id.tvSum).text.toString()
                assertTrue(before < 30)
            }
            scenario.recreate()
            scenario.onActivity {
                assertEquals("1/1", it.findViewById<TextView>(R.id.tvPoints).text.toString())
                assertEquals(question, it.findViewById<TextView>(R.id.tvSum).text.toString())
                assertTrue(Regex("\\d+").find(it.findViewById<TextView>(R.id.tvTimer).text)!!.value.toInt() <= before)
                assertEquals(1f, it.findViewById<View>(R.id.game_levels).alpha, 0.001f)
            }
            capture("partida-suma")
        }
    }

    @Test
    fun difficultyCanBeChosenBeforeStartingAndResultActionsRemainUsable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch<LevelActivity>(
            Intent(
                context,
                LevelActivity::class.java
            ).putExtra("div", "/")
        ).use { scenario ->
            scenario.onActivity {
                it.findViewById<View>(R.id.cardview_experto).performClick()
                assertTrue(it.countDownTimer != null)
                assertTrue(it.findViewById<TextView>(R.id.text_level).text.contains("Experto"))
                assertTrue(it.findViewById<View>(R.id.cardview_experto).isSelected)
            }
        }
        // Bind the result view to a host, so this visual test never writes a game to Firebase.
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var replay = false
            var home = false
            scenario.onActivity { host ->
                host.setContentView(R.layout.view_game_result)
                val view = host.window.decorView
                host.intent.putExtra("points", 4).putExtra("numberQuestions", 5)
                    .putExtra("level", "facil")
                GameResultUi.bind(host, GameOperation.MULT, { replay = true }, { home = true })
                view.findViewById<TextView>(R.id.tvPoints).text = "4"
                view.findViewById<TextView>(R.id.tvHighScore).text = "12"
                assertEquals(
                    "4 de 5 aciertos · 80%",
                    view.findViewById<TextView>(R.id.result_accuracy).text.toString()
                )
                assertTrue(view.findViewById<TextView>(R.id.result_operation).text.contains("Multiplicación"))
                view.findViewById<View>(R.id.ibRestart).performClick()
                view.findViewById<View>(R.id.ibExit).performClick()
                assertTrue(replay)
                assertTrue(home)
            }
            capture("resultado")
        }
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        SystemClock.sleep(600)
        instrumentation.waitForIdleSync()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        val folder = File(
            instrumentation.targetContext.getExternalFilesDir(null),
            "practice-review"
        ).apply { mkdirs() }
        File(folder, "$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
