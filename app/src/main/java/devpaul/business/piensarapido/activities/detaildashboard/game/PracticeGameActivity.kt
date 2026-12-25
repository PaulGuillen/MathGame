package devpaul.business.piensarapido.activities.detaildashboard.game

import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.mult.GameOverMultiplicacionActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.rest.GameOverRestActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.sum.GameOverSumaActivity

abstract class PracticeGameActivity : AppCompatActivity() {
    protected abstract val operation: GameOperation
    var countDownTimer: CountDownTimer? = null
        private set
    private var pulse: AnimatorSet? = null
    private var level = 0
    private var started = false
    private var completed = false
    private var points = 0
    private var answered = 0
    private var remaining = ROUND_TIME
    private var deadline = 0L
    private var question: PracticeQuestion? = null
    private val buttonIds = listOf(R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3)
    private val levelIds = listOf(
        R.id.cardview_facil,
        R.id.cardview_intermedio,
        R.id.cardview_avanzado,
        R.id.cardview_experto
    )
    private val levelNames = listOf(
        R.string.game_easy,
        R.string.game_medium,
        R.string.game_advanced,
        R.string.game_expert
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_practice)
        level = savedInstanceState?.getInt("difficulty")
            ?: LEVEL_KEYS.indexOf(intent.getStringExtra("level")).coerceAtLeast(0)
        started = savedInstanceState?.getBoolean("started") ?: intent.getBooleanExtra(
            "startImmediately",
            false
        )
        points = savedInstanceState?.getInt("points") ?: 0
        answered = savedInstanceState?.getInt("answered") ?: 0
        remaining = savedInstanceState?.getLong("remaining") ?: ROUND_TIME
        deadline = savedInstanceState?.getLong("deadline") ?: 0L
        if (savedInstanceState?.containsKey("answer") == true) {
            question = PracticeQuestion(
                savedInstanceState.getInt("first"),
                savedInstanceState.getInt("second"),
                savedInstanceState.getInt("answer"),
                savedInstanceState.getIntArray("options")!!.toList()
            )
        }
        findViewById<View>(R.id.game_back).setOnClickListener { finish() }
        levelIds.forEachIndexed { index, id ->
            findViewById<View>(id).setOnClickListener {
                if (completed || (started && index == level)) return@setOnClickListener
                level = index
                startRound()
            }
        }
        buttonIds.forEach { id -> findViewById<View>(id).setOnClickListener { chooseAnswer(it) } }
        findViewById<View>(R.id.game_challenge).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("tab", R.id.nav_challenge)
            })
            finish()
        }
        window.statusBarColor = ContextCompat.getColor(this, R.color.design_background)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.design_background)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            val light =
                resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
        if (started) {
            if (question == null) question = PracticeQuestion.generate(operation, level)
            if (deadline == 0L) deadline = SystemClock.elapsedRealtime() + remaining
            renderPlaying()
        } else renderReady()
    }

    override fun onResume() {
        super.onResume()
        if (started) runTimer() else startPulse()
    }

    override fun onPause() {
        countDownTimer?.cancel()
        stopPulse()
        super.onPause()
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        stopPulse()
        super.onDestroy()
    }

    private fun renderReady() {
        text(R.id.tvTimer).text = getString(R.string.practice_seconds, ROUND_TIME / 1000)
        text(R.id.tvPoints).text = getString(R.string.game_score_fraction, 0, 0)
        text(R.id.text_level).text = getString(operationName())
        text(R.id.tvSum).setText(R.string.game_tap_start)
        text(R.id.tvResult).setText(R.string.game_start_hint)
        buttonIds.forEach { findViewById<Button>(it).apply { text = "—"; isEnabled = false } }
        renderLevels(false)
    }

    private fun startRound() {
        if (completed) return
        countDownTimer?.cancel()
        points = 0
        answered = 0
        remaining = ROUND_TIME
        started = true
        stopPulse()
        deadline = SystemClock.elapsedRealtime() + ROUND_TIME
        question = PracticeQuestion.generate(operation, level)
        renderPlaying()
        runTimer()
    }

    private fun renderPlaying() {
        val current = question ?: return
        findViewById<View>(R.id.game_question_card).isClickable = false
        text(R.id.text_level).text = operationLabel()
        text(R.id.tvSum).text =
            getString(R.string.game_question, current.first, operation.symbol, current.second)
        text(R.id.tvPoints).text = getString(R.string.game_score_fraction, points, answered)
        if (text(R.id.tvResult).text.isEmpty() || answered == 0) text(R.id.tvResult).setText(R.string.game_answer_hint)
        buttonIds.forEachIndexed { index, id ->
            findViewById<Button>(id).apply {
                text = current.options[index].toString(); isEnabled = true
            }
        }
        renderLevels(true)
        renderTime()
    }

    private fun renderLevels(selected: Boolean) {
        levelIds.forEachIndexed { index, id ->
            findViewById<TextView>(id).apply {
                isSelected = selected && index == level
                isEnabled = !completed
                setTextColor(
                    ContextCompat.getColor(
                        this@PracticeGameActivity,
                        if (isSelected) R.color.design_on_primary else R.color.design_muted
                    )
                )
            }
        }
    }

    fun chooseAnswer(view: View) {
        if (!started || completed) return
        if (SystemClock.elapsedRealtime() >= deadline) {
            finishRound(); return
        }
        val correct = (view as Button).text.toString().toIntOrNull() == question?.answer
        answered++
        if (correct) points++
        text(R.id.tvResult).setText(if (correct) R.string.practice_correct else R.string.practice_incorrect)
        question = PracticeQuestion.generate(operation, level)
        renderPlaying()
    }

    private fun renderTime() {
        remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        text(R.id.tvTimer).text = getString(R.string.practice_seconds, (remaining + 999) / 1000)
    }

    private fun runTimer() {
        countDownTimer?.cancel()
        renderTime()
        if (remaining == 0L) {
            finishRound(); return
        }
        countDownTimer = object : CountDownTimer(remaining, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                renderTime()
            }

            override fun onFinish() {
                finishRound()
            }
        }.start()
    }

    private fun finishRound() {
        if (completed) return
        completed = true
        countDownTimer?.cancel()
        startActivity(resultIntent())
        finish()
    }

    internal fun resultIntent(): Intent {
        val destination = when (operation) {
            GameOperation.SUM -> GameOverSumaActivity::class.java
            GameOperation.REST -> GameOverRestActivity::class.java
            else -> GameOverMultiplicacionActivity::class.java
        }
        return Intent(this, destination).apply {
            putExtra(
                "operation",
                if (operation == GameOperation.DIV) "div" else operation.name.lowercase()
            )
            putExtra("level", LEVEL_KEYS[level])
            putExtra("points", points)
            putExtra("incorrectAnswers", answered - points)
            putExtra("numberQuestions", answered)
        }
    }

    private fun operationLabel(): String {
        return getString(
            R.string.game_operation_level,
            getString(operationName()),
            getString(levelNames[level])
        )
    }

    private fun operationName(): Int = when (operation) {
        GameOperation.SUM -> R.string.level_sum
        GameOperation.REST -> R.string.level_rest
        GameOperation.MULT -> R.string.level_mult
        GameOperation.DIV -> R.string.level_div
    }

    private fun startPulse() {
        if (pulse != null || (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled())) return
        val card = findViewById<View>(R.id.game_levels)
        val animations = listOf(
            ObjectAnimator.ofFloat(card, View.ALPHA, 1f, 0.8f, 1f),
            ObjectAnimator.ofFloat(card, View.SCALE_X, 1f, 0.985f, 1f),
            ObjectAnimator.ofFloat(card, View.SCALE_Y, 1f, 0.985f, 1f)
        ).onEach {
            it.duration = 1600
            it.repeatCount = ValueAnimator.INFINITE
        }
        pulse = AnimatorSet().apply {
            playTogether(animations)
            start()
        }
    }

    private fun stopPulse() {
        pulse?.cancel()
        pulse = null
        findViewById<View>(R.id.game_levels).apply {
            alpha = 1f
            scaleX = 1f
            scaleY = 1f
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("difficulty", level)
        outState.putBoolean("started", started)
        outState.putInt("points", points)
        outState.putInt("answered", answered)
        outState.putLong("remaining", remaining)
        outState.putLong("deadline", deadline)
        question?.let {
            outState.putInt("first", it.first)
            outState.putInt("second", it.second)
            outState.putInt("answer", it.answer)
            outState.putIntArray("options", it.options.toIntArray())
        }
    }

    private fun text(id: Int) = findViewById<TextView>(id)

    companion object {
        private const val ROUND_TIME = 30_000L
    }
}
