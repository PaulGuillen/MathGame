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
        listOf(R.id.challenge_back, R.id.quest_lives, R.id.quest_clock, R.id.quest_banner,
            R.id.challenge_question, R.id.challenge_feedback).forEach {
            findViewById<View>(it).panel(android.graphics.Color.WHITE)
        }
        text(R.id.challenge_status).panel(0xffffb521.toInt())
        listOf(R.id.challenge_next, R.id.challenge_retry, R.id.challenge_submit, R.id.challenge_continue, R.id.challenge_practice).forEach {
            findViewById<MaterialButton>(it).apply {
                cornerRadius = dp(28)
                isAllCaps = false
                backgroundTintList = android.content.res.ColorStateList.valueOf(QuestArt.green)
                setTextColor(android.graphics.Color.WHITE)
            }
        }
        // Frame the illustration between the HUD and the answers, even on tall screens.
        val scene = findViewById<ImageView>(R.id.challenge_boss)
        text(R.id.challenge_question).addOnLayoutChangeListener { _, _, top, _, _, _, _, _, _ ->
            if (scene.visibility == View.VISIBLE && top > 0) {
                val height = top + dp(24)
                if (scene.layoutParams.height != height) {
                    scene.layoutParams = scene.layoutParams.apply { this.height = height }
                }
            }
        }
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
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private var shownArt = 0
    private fun render(state: RoundState) {
        val finished = state.phase == Phase.FINISHED
        if (finished) pulse?.cancel()
        val visible = !state.paused && !exitDialog
        val answering = visible && state.phase == Phase.QUESTION
        val level = state.level
        val combat = level.mode == Mode.BOSS
        val survival = level.mode == Mode.SURVIVAL
        val world = Campaign.worlds[level.world]
        val enraged = combat && state.hp <= level.maxHp / 2
        val seconds = (state.remaining + 999) / 1000
        text(R.id.quest_clock).apply {
            text = if (level.seconds == 0) "Sin reloj" else "%02d:%02d".format(seconds / 60, seconds % 60)
            setTextColor(if (level.seconds > 0 && seconds <= 5) 0xffbd2035.toInt() else QuestArt.ink)
        }
        text(R.id.quest_lives).text = when {
            combat -> "♥ ".repeat(state.hearts) + "♡ ".repeat(3 - state.hearts)
            survival -> "♥  Última vida"
            else -> "${state.score} pts"
        }
        if (combat && !finished) {
            text(R.id.challenge_heading).setTextColor(if (enraged) 0xffac1624.toInt() else QuestArt.ink)
        }
        text(R.id.challenge_heading).text = when {
            finished -> if (state.stars > 0) "Reto superado  ·  ${world.name}" else "${world.name}  ·  Resultado"
            combat -> (if (enraged) "FASE 2" else "JEFE · M${level.world + 1}") + "  ${world.boss}      ${state.hp} / ${level.maxHp} HP"
            level.mode == Mode.SPRINT -> "Contrarreloj   ·   ${state.netCorrect} netos   ·   8 / 12 / 16"
            else -> "${level.number}. ${ChallengeFragment.names[level.number - 1]}     ${state.index + 1} / ${level.questions}"
        }
        text(R.id.challenge_status).text = when {
            finished -> "+${model.rewardXp} XP   ·   ${state.score} puntos"
            combat -> "🔥 Combo ×${state.combo}   ·   ${state.score} pts"
            survival -> "Sin margen de error   ·   ${state.correct} seguidas"
            else -> "Combo ${state.combo}   ×${Campaign.multiplier(state.combo)}   ·   Récord ${model.record}"
        }
        findViewById<ProgressBar>(R.id.challenge_progress).apply {
            max = if (combat) level.maxHp else if (level.mode == Mode.SPRINT) 60 else level.questions
            progress = if (combat) state.hp else if (level.mode == Mode.SPRINT) seconds.toInt() else state.correct + state.errors.size
            contentDescription = "Progreso $progress de $max"
            if (renderedPhase != state.phase) progressTintList = android.content.res.ColorStateList.valueOf(if (combat) 0xffca262b.toInt() else QuestArt.green)
        }
        val boss = findViewById<ImageView>(R.id.challenge_boss)
        val fighting = combat && !finished && visible
        if ((boss.visibility == View.VISIBLE) != fighting) {
            findViewById<View>(R.id.quest_stage).setBackgroundColor(if (fighting) 0xff10141a.toInt() else QuestArt.paper)
        }
        boss.visibility = if (fighting) View.VISIBLE else View.GONE
        findViewById<View>(R.id.quest_bottom).visibility = if (combat && !finished) View.GONE else View.INVISIBLE
        findViewById<View>(R.id.quest_prize).visibility = if (finished && state.stars > 0) View.VISIBLE else View.GONE
        if (renderedPhase != state.phase) {
            findViewById<View>(R.id.quest_space).minimumHeight = if (combat && !finished) dp(128) else 0
            text(R.id.challenge_question).textSize = if (finished || state.question.text.length > 16) 23f else 32f
        }
        if (fighting) {
            val art = QuestArt.enemy(level.world, enraged)
            if (shownArt != art) {
                shownArt = art
                boss.setImageResource(art)
                bossPhase = enraged
                startBossAnimation(boss)
            }
        }
        text(R.id.challenge_question).text = when {
            finished -> "${"★".repeat(state.stars)}${"☆".repeat(3 - state.stars)}\n${if (state.won) "¡${world.boss} derrotado!" else if (state.stars > 0) "¡Nivel aprobado!" else "Sigue intentándolo"}"
            !visible -> "Partida en pausa"
            state.phase == Phase.MEMORY -> state.question.text + "\nMemoriza"
            state.level.mode == Mode.MEMORY && state.phase == Phase.QUESTION -> "¿Cuál era el resultado?"
            else -> state.question.text.removeSuffix(" = ?")
        }
        text(R.id.challenge_feedback).text = if (finished) {
            val total = state.correct + state.errors.size
            "${state.feedback}\n${state.correct} aciertos · ${state.errors.size} errores\nPrecisión: ${if (total == 0) 0 else state.correct * 100 / total} % · Tiempo: ${state.elapsed / 1000} s\n${state.score} puntos · Récord: ${model.record}\n+${model.rewardXp} XP · Cofres disponibles en el mapa\n${model.saveError ?: "Resultado guardado"}" + if (state.level.id == Campaign.levels.lastIndex && state.stars > 0) "\n¡Campaña completada! Vuelve al mapa para mejorar tus récords." else ""
        } else if (visible && state.phase == Phase.FEEDBACK) state.feedback else ""
        text(R.id.challenge_feedback).visibility = if (text(R.id.challenge_feedback).text.isEmpty()) View.GONE else View.VISIBLE
        val alternatives = level.number <= 2 || state.question.boolean || combat || survival
        findViewById<View>(R.id.challenge_input).visibility = if (answering && !alternatives) View.VISIBLE else View.GONE
        findViewById<View>(R.id.challenge_submit).visibility = if (answering && !alternatives) View.VISIBLE else View.GONE
        val options = findViewById<LinearLayout>(R.id.challenge_options)
        options.visibility = if (answering && alternatives) View.VISIBLE else View.GONE
        if (renderedToken != state.token || renderedPhase != state.phase) {
            findViewById<EditText>(R.id.challenge_input).text.clear()
            options.removeAllViews()
            val token = state.token
            val colors = intArrayOf(0xff3c56d9.toInt(), 0xffc62657.toInt(), 0xffffac00.toInt(), 0xff6735cc.toInt())
            if (alternatives) state.question.options.chunked(2).forEachIndexed { rowIndex, values ->
                val row = LinearLayout(this)
                values.forEachIndexed { col, value ->
                    val i = rowIndex * 2 + col
                    row.addView(MaterialButton(this).apply {
                        text = if (state.question.boolean) { if (value == 1) "Verdadero" else "Falso" } else value.toString()
                        isAllCaps = false
                        textSize = if (state.question.boolean) 16f else 22f
                        cornerRadius = dp(16)
                        minHeight = dp(72)
                        backgroundTintList = android.content.res.ColorStateList.valueOf(colors[i])
                        setTextColor(if (i == 2) QuestArt.ink else android.graphics.Color.WHITE)
                        setOnClickListener { model.answer(value, token) }
                    }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
                }
                options.addView(row, LinearLayout.LayoutParams(-1, -2))
            }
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
        pulse = ValueAnimator.ofFloat(1f, if (bossPhase) 1.045f else 1.02f).apply {
            duration = if (bossPhase) 850 else 1400; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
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
