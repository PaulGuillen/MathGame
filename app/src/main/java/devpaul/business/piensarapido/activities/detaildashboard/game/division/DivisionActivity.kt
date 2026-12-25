package devpaul.business.piensarapido.activities.detaildashboard.game.division

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.detaildashboard.game.mult.GameOverMultiplicacionActivity

class DivisionActivity : AppCompatActivity() {
    private var timer: CountDownTimer? = null
    private lateinit var question: DivisionQuestion
    private var correct = 0
    private var answered = 0
    private val buttons = listOf(R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3)
    private val level get() = intent.getStringExtra("level") ?: "facil"
    override fun onCreate(state: Bundle?) {
        super.onCreate(state); setContentView(R.layout.activity_mult)
        findViewById<TextView>(R.id.text_level).setText(R.string.division_title)
        buttons.forEach { id ->
            findViewById<Button>(id).setOnClickListener {
                val valid = (it as Button).text.toString().toInt() == question.answer
                answered++; if (valid) correct++
                findViewById<TextView>(R.id.tvResult).setText(if (valid) R.string.practice_correct else R.string.practice_incorrect)
                newQuestion()
            }
        }
        newQuestion()
        timer = object : CountDownTimer(30000, 1000) {
            override fun onTick(time: Long) {
                findViewById<TextView>(R.id.tvTimer).text =
                    getString(R.string.practice_seconds, time / 1000)
            }

            override fun onFinish() {
                startActivity(
                    Intent(
                        this@DivisionActivity,
                        GameOverMultiplicacionActivity::class.java
                    ).apply {
                        putExtra("operation", "div"); putExtra("level", level); putExtra(
                        "points",
                        correct
                    )
                        putExtra("incorrectAnswers", answered - correct); putExtra(
                        "numberQuestions",
                        answered
                    )
                    }); finish()
            }
        }.start()
    }

    private fun newQuestion() {
        question = DivisionQuestion.generate(level)
        findViewById<TextView>(R.id.tvSum).text =
            getString(R.string.division_question, question.dividend, question.divisor)
        findViewById<TextView>(R.id.tvPoints).text = "$correct/$answered"
        buttons.forEachIndexed { index, id ->
            findViewById<Button>(id).text = question.options[index].toString()
        }
    }

    override fun onDestroy() {
        timer?.cancel(); super.onDestroy()
    }
}
