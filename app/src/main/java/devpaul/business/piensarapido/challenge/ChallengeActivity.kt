package devpaul.business.piensarapido.challenge

import android.animation.ValueAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.shell.ChallengeFragment

class ChallengeActivity : AppCompatActivity() {
    private lateinit var model: ChallengeViewModel
    private var identity = ""
    private var renderedToken = -1
    private var renderedPhase: Phase? = null
    private var bossPhase = false
    private var pulse: ValueAnimator? = null
    private var exitDialog = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_challenge)
        identity = savedInstanceState?.getString("identity") ?: (FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
        model = ViewModelProvider(this).get(ChallengeViewModel::class.java)
        model.start(intent.getIntExtra("level", 0), identity)
        if (model.state.value == null) { finish(); return }
        findViewById<View>(R.id.challenge_back).setOnClickListener { leave() }
        findViewById<View>(R.id.challenge_submit).setOnClickListener { submit() }
        findViewById<EditText>(R.id.challenge_input).setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) { submit(); true } else false
        }
        findViewById<View>(R.id.challenge_next).setOnClickListener { model.next() }
        findViewById<View>(R.id.challenge_retry).setOnClickListener { model.retry() }
        findViewById<View>(R.id.challenge_continue).setOnClickListener {
            val id = model.state.value!!.level.id + 1
            startActivity(Intent(this, ChallengeActivity::class.java).putExtra("level", id)); finish()
        }
        findViewById<View>(R.id.challenge_practice).setOnClickListener { practice(0) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = leave()
        })
        model.state.observe(this) { render(it) }
    }
    private fun submit() {
        val state = model.state.value ?: return
        val input = findViewById<EditText>(R.id.challenge_input)
        val answer = input.text.toString().toIntOrNull()
        if (answer == null) { input.error = "Escribe un número válido"; return }
        model.answer(answer, state.token)
    }
    private fun render(state: RoundState) {
        val finished = state.phase == Phase.FINISHED
        if (finished) pulse?.cancel()
        val visible = !state.paused && !exitDialog
        val answering = visible && state.phase == Phase.QUESTION
        text(R.id.challenge_heading).text = "${Campaign.worlds[state.level.world].name}\n${ChallengeFragment.names[state.level.number - 1]}"
        val time = if (state.level.seconds == 0) "Sin reloj" else "${(state.remaining + 999) / 1000} s"
        text(R.id.challenge_status).text = "Pregunta ${state.index + 1}${if (state.level.mode == Mode.SPRINT) "" else " / ${state.level.questions}"} · $time\n${state.score} puntos · Récord ${model.record}${if (state.level.mode == Mode.SPRINT) "\nAciertos netos: ${state.netCorrect} · Metas 8 / 12 / 16" else ""}\nCombo ${state.combo} · ×${Campaign.multiplier(state.combo)} · Próxima meta: ${Campaign.nextCombo(state.combo) ?: "máxima"}" + if (state.level.mode == Mode.BOSS) "\n${Campaign.worlds[state.level.world].boss}: ${state.hp} PV · ${state.hearts} corazones · ${if (state.hp <= 500) "¡Furia! Experto" else "Avanzado"}" else ""
        findViewById<ProgressBar>(R.id.challenge_progress).apply {
            max = if (state.level.mode == Mode.BOSS) 1000 else if (state.level.mode == Mode.SPRINT) 60 else state.level.questions
            progress = if (state.level.mode == Mode.BOSS) state.hp else if (state.level.mode == Mode.SPRINT) (state.remaining / 1000).toInt() else state.correct + state.errors.size
            contentDescription = "Progreso $progress de $max"
        }
        val boss = findViewById<ImageView>(R.id.challenge_boss)
        boss.visibility = if (state.level.mode == Mode.BOSS && !finished && visible) View.VISIBLE else View.GONE
        if (bossPhase != (state.hp <= 500)) { bossPhase = state.hp <= 500; startBossAnimation(boss) }
        text(R.id.challenge_question).text = when {
            finished -> "${"★".repeat(state.stars)}${"☆".repeat(3 - state.stars)}\n${if (state.stars > 0) "¡Nivel aprobado!" else "Sigue intentándolo"}"
            !visible -> "Partida en pausa"
            state.phase == Phase.MEMORY -> state.question.text + "\nMemoriza"
            state.level.mode == Mode.MEMORY && state.phase == Phase.QUESTION -> "¿Cuál era el resultado?"
            else -> state.question.text
        }
        text(R.id.challenge_feedback).text = if (finished) {
            val total = state.correct + state.errors.size
            "${state.feedback}\n${state.correct} aciertos · ${state.errors.size} errores\nPrecisión: ${if (total == 0) 0 else state.correct * 100 / total} % · Tiempo: ${state.elapsed / 1000} s\n${state.score} puntos · Récord: ${model.record}\n+${model.rewardXp} XP · Cofres disponibles en el mapa\n${model.saveError ?: "Resultado guardado"}" + if (state.level.id == 39 && state.stars > 0) "\n¡Campaña completada! Vuelve al mapa para mejorar tus récords." else ""
        } else if (visible && state.phase == Phase.FEEDBACK) state.feedback else ""
        val alternatives = state.level.number <= 2 || state.question.boolean
        findViewById<View>(R.id.challenge_input).visibility = if (answering && !alternatives) View.VISIBLE else View.GONE
        findViewById<View>(R.id.challenge_submit).visibility = if (answering && !alternatives) View.VISIBLE else View.GONE
        val options = findViewById<LinearLayout>(R.id.challenge_options)
        options.visibility = if (answering && alternatives) View.VISIBLE else View.GONE
        if (renderedToken != state.token || renderedPhase != state.phase) {
            findViewById<EditText>(R.id.challenge_input).text.clear()
            options.removeAllViews()
            val token = state.token
            state.question.options.forEach { value -> options.addView(MaterialButton(this).apply {
                text = if (state.question.boolean) { if (value == 1) "Verdadero" else "Falso" } else value.toString()
                minHeight = (56 * resources.displayMetrics.density).toInt()
                setOnClickListener { model.answer(value, token) }
            }) }
            renderedToken = state.token; renderedPhase = state.phase
        }
        findViewById<View>(R.id.challenge_next).visibility = if (visible && state.phase == Phase.FEEDBACK) View.VISIBLE else View.GONE
        findViewById<View>(R.id.challenge_retry).visibility = if (finished && model.saveError == null) View.VISIBLE else View.GONE
        val next = Campaign.levels.getOrNull(state.level.id + 1)
        findViewById<View>(R.id.challenge_continue).visibility = if (finished && next != null && ChallengeStore(this, identity).load().missing(next) == null) View.VISIBLE else View.GONE
        findViewById<View>(R.id.challenge_practice).visibility = if (finished && state.errors.isNotEmpty()) View.VISIBLE else View.GONE
    }
    private fun practice(index: Int) {
        val mistakes = model.state.value?.errors ?: return
        if (index >= mistakes.size) return
        val mistake = mistakes[index]
        val input = EditText(this).apply { hint = "Tu respuesta"; inputType = 2; minHeight = 56 }
        MaterialAlertDialogBuilder(this).setTitle("Práctica sin premios · ${index + 1}/${mistakes.size}")
            .setMessage(mistake.question.text).setView(input).setNegativeButton("Volver", null)
            .setPositiveButton("Comprobar") { _, _ ->
                MaterialAlertDialogBuilder(this).setTitle(if (input.text.toString().toIntOrNull() == mistake.question.answer) "¡Correcto!" else "Repasa la solución")
                    .setMessage(mistake.question.solution).setPositiveButton("Continuar") { _, _ -> practice(index + 1) }.show()
            }.show()
    }
    private fun leave() {
        if (model.state.value?.phase == Phase.FINISHED) { finish(); return }
        if (exitDialog) return
        exitDialog = true; model.pause()
        MaterialAlertDialogBuilder(this).setTitle("¿Abandonar la partida?").setMessage("Este intento no dará premios. Tus resultados anteriores están guardados.")
            .setNegativeButton("Seguir jugando") { _, _ -> }
            .setPositiveButton("Abandonar") { _, _ -> finish() }
            .setOnDismissListener { exitDialog = false; if (!isFinishing) model.resume() }.show()
    }
    private fun startBossAnimation(boss: ImageView) {
        pulse?.cancel()
        if (model.state.value?.level?.mode != Mode.BOSS) return
        if (model.state.value?.phase == Phase.FINISHED) return
        if (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) return
        if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return
        pulse = ValueAnimator.ofFloat(1f, if (bossPhase) 1.12f else 1.04f).apply {
            duration = if (bossPhase) 350 else 800; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            addUpdateListener { boss.scaleX = it.animatedValue as Float; boss.scaleY = it.animatedValue as Float }; start()
        }
    }
    override fun onResume() {
        super.onResume()
        if ((FirebaseAuth.getInstance().currentUser?.uid ?: "guest") != identity) { finish(); return }
        if (!exitDialog) model.resume()
        startBossAnimation(findViewById(R.id.challenge_boss))
    }
    override fun onPause() { model.pause(); pulse?.cancel(); super.onPause() }
    override fun onSaveInstanceState(outState: Bundle) { outState.putString("identity", identity); super.onSaveInstanceState(outState) }
    private fun text(id: Int) = findViewById<TextView>(id)
}
