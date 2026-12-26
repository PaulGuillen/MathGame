package devpaul.business.piensarapido.challenge

import android.animation.ValueAnimator
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.RectF
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.Lifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.ui.shell.ChallengeFragment

class ChallengeActivity : AppCompatActivity() {
    private lateinit var model: ChallengeViewModel
    private var identity = ""
    private var renderedToken = -1
    private var renderedPhase: Phase? = null
    private var bossPhase = false
    private var pulse: ValueAnimator? = null
    private var exitDialog = false
    private var combatResumed = false
    private var battleAudio: BossBattleAudio? = null
    private lateinit var systemBars: BossSystemBars
    private lateinit var bossChrome: BossPhaseChrome
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_challenge)
        bossChrome = BossPhaseChrome(findViewById(R.id.quest_stage))
        systemBars = BossSystemBars(this, findViewById(R.id.quest_stage), findViewById(R.id.quest_game_scroll), findViewById(R.id.quest_status_scrim), findViewById(R.id.quest_navigation_scrim))
        findViewById<View>(R.id.quest_space).addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateBossArena() }
        findViewById<View>(R.id.quest_combo).background = gameSurface(0xfff59f00.toInt(), 0xffc27b00.toInt(), 24f)
        findViewById<FrameLayout>(R.id.quest_combo_icon).addView(MapIcon(this, "flame", 0xff191d14.toInt()), FrameLayout.LayoutParams(-1, -1))
        listOf(R.id.challenge_next, R.id.challenge_retry, R.id.challenge_continue, R.id.challenge_practice).forEach {
            findViewById<MaterialButton>(it).apply {
                cornerRadius = dp(28); isAllCaps = false
                typeface = ResourcesCompat.getFont(context, R.font.challenge_bold)
                backgroundTintList = ColorStateList.valueOf(QuestArt.green); setTextColor(Color.WHITE)
            }
        }
        identity = savedInstanceState?.getString("identity") ?: (FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
        model = ViewModelProvider(this).get(ChallengeViewModel::class.java)
        model.start(intent.getIntExtra("level", 0), identity)
        if (model.state.value == null) { finish(); return }
        if (model.state.value?.level?.mode == Mode.BOSS) {
            battleAudio = BossBattleAudio(this)
            volumeControlStream = AudioManager.STREAM_MUSIC
        }
        findViewById<View>(R.id.challenge_back).setOnClickListener { leave() }
        exitDialog = supportFragmentManager.findFragmentByTag(LeaveChallengeDialog.TAG) != null
        findViewById<View>(R.id.challenge_next).setOnClickListener { model.next() }
        findViewById<View>(R.id.challenge_retry).setOnClickListener { model.retry() }
        findViewById<View>(R.id.challenge_continue).setOnClickListener { continueLevel() }
        findViewById<View>(R.id.challenge_practice).setOnClickListener { practice(0) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = leave()
        })
        model.state.observe(this) { render(it) }
    }
    private fun continueLevel() {
        val id = model.state.value!!.level.id + 1
        startActivity(Intent(this, ChallengeActivity::class.java).putExtra("level", id))
        finish()
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private var shownArt = 0
    private var renderedHearts = -1
    private var timerColors: Pair<Int, Int>? = null
    private var progressColor: Int? = null
    private fun render(state: RoundState) {
        val finished = state.phase == Phase.FINISHED
        val hit = model.consumeBossHit()
        val effects = findViewById<BossCombatEffectsView>(R.id.challenge_boss_effects)
        val transition = findViewById<BossPhaseTransitionView>(R.id.boss_phase_transition)
        battleAudio?.render(state, model.bossTransitionPending)
        if (combatResumed && finished && model.consumeBossResult()) battleAudio?.cue(if (state.stars > 0) BossCue.VICTORY else BossCue.DEFEAT)
        if (finished || !model.bossTransitionPending) transition.cancel()
        if (finished) pulse?.cancel()
        val victory = findViewById<ChallengeVictoryView>(R.id.challenge_victory)
        val defeat = findViewById<ChallengeDefeatView>(R.id.challenge_defeat)
        if (finished && state.stars == 0) {
            bossChrome.apply(null)
            effects.clearEffects(); effects.visibility = View.GONE
            systemBars.setActive(false)
            findViewById<View>(R.id.quest_stage).setBackgroundColor(mapColor(R.color.challenge_map_paper))
            findViewById<View>(R.id.challenge_boss).visibility = View.GONE
            findViewById<View>(R.id.quest_game_scroll).visibility = View.GONE
            victory.visibility = View.GONE
            renderLives(state.hearts, state.level.startingHearts, null)
            defeat.visibility = View.VISIBLE
            defeat.bind(state, model.saveError, retry = { retryDefeat() }, map = { finish() }, review = { practice(0) })
            return
        }
        if (defeat.visibility != View.GONE) { defeat.visibility = View.GONE; defeat.clearResult() }
        if (finished && state.stars > 0) {
            bossChrome.apply(null)
            effects.clearEffects(); effects.visibility = View.GONE
            systemBars.setActive(false)
            findViewById<View>(R.id.quest_stage).setBackgroundColor(mapColor(R.color.challenge_map_paper))
            findViewById<View>(R.id.challenge_boss).visibility = View.GONE
            findViewById<View>(R.id.quest_game_scroll).visibility = View.GONE
            if (victory.visibility != View.VISIBLE) {
                window.decorView.clearFocus()
                WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
            }
            victory.visibility = View.VISIBLE
            victory.bind(state, ChallengeStore(this, identity).load(), model.rewardXp, model.record, model.saveError,
                next = {
                    if (state.won) {
                        startActivity(Intent(this, MainActivity::class.java)
                            .putExtra("tab", R.id.nav_challenge)
                            .putExtra(ExploreWorldsActivity.EXTRA_WORLD, state.level.world + 1)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                        finish()
                    } else continueLevel()
                }, map = { finish() }, retry = { model.retry() }, review = { practice(0) })
            return
        }
        victory.visibility = View.GONE
        findViewById<View>(R.id.quest_game_scroll).visibility = View.VISIBLE
        val visible = (!state.paused || model.bossTransitionPending) && !exitDialog
        val answering = visible && !model.bossTransitionPending && state.phase == Phase.QUESTION
        val level = state.level
        val combat = level.mode == Mode.BOSS
        val compactBoss = combat && !finished
        systemBars.setActive(combat && !finished)
        val survival = level.mode == Mode.SURVIVAL
        val world = Campaign.worlds[level.world]
        val enraged = combat && state.hp <= level.maxHp / 2 && !model.bossTransitionPending
        val theme = bossChrome.apply(if (enraged && !finished) level.world else null)
        val answered = state.correct + state.errors.size
        renderLives(state.hearts, level.startingHearts, theme)
        text(R.id.quest_clock).text = getString(R.string.challenge_play_combo, state.combo)
        text(R.id.quest_level_badge).apply {
            text = if (combat) "JEFE" else getString(R.string.challenge_detail_level, level.number)
            background = mapPanel(theme?.action ?: if (state.hearts == 1 || combat) 0xffc62828.toInt() else 0xff3e6a00.toInt(), 8f)
            setTextColor(Color.WHITE)
        }
        text(R.id.challenge_heading).apply {
            text = when {
                finished -> if (state.stars > 0) "Reto superado" else "Resultado"
                combat -> (if (enraged) "Fase 2 · " else "") + world.boss
                else -> ChallengeFragment.names[level.number - 1]
            }
            textSize = if (combat) 14f else 16f
            setTextColor(theme?.emphasis ?: if (enraged) 0xffc62828.toInt() else mapColor(R.color.challenge_map_ink))
        }
        text(R.id.quest_round_progress).text = when {
            combat -> "${state.hp} / ${level.maxHp}"
            level.mode == Mode.SPRINT -> "${state.netCorrect} netos"
            else -> getString(R.string.challenge_play_progress, answered, level.questions)
        }
        findViewById<ProgressBar>(R.id.challenge_progress).apply {
            val color = if (combat) BossArt.healthColor(level.world, enraged) else 0xff8bc34a.toInt()
            if (progressColor != color) {
                progressColor = color
                gameTrack(color, if (combat && enraged) ColorUtils.blendARGB(color, mapColor(R.color.challenge_map_surface), .86f)
                    else mapColor(R.color.challenge_sheet_container))
            }
            max = if (combat) level.maxHp else if (level.mode == Mode.SPRINT) 16 else level.questions
            progress = if (combat) state.hp else if (level.mode == Mode.SPRINT) state.netCorrect else answered
            contentDescription = "Progreso $progress de $max"
        }
        text(R.id.challenge_status).apply {
            visibility = if (compactBoss && visible) View.GONE else View.VISIBLE
            text = when {
                finished -> "+${model.rewardXp} XP · ${state.score} puntos"
                !visible -> getString(R.string.challenge_play_paused)
                state.phase == Phase.MEMORY -> "Memoriza la operación"
                state.hearts == 1 -> getString(R.string.challenge_play_last_life)
                else -> getString(R.string.challenge_play_lives, state.hearts)
            }
            background = mapPanel(if (state.hearts == 1 && !finished) 0xffffdad6.toInt() else theme?.soft ?: mapColor(R.color.challenge_sheet_low), 24f)
            setTextColor(if (state.hearts == 1 && !finished) 0xff93000a.toInt() else theme?.emphasis ?: mapColor(R.color.challenge_sheet_muted))
        }
        text(R.id.challenge_question).apply {
            val questionHeight = dp(if (compactBoss) 48 else 80)
            if (minHeight != questionHeight) minHeight = questionHeight
            if (minimumHeight != questionHeight) minimumHeight = questionHeight
            val cardContent = parent as View
            val padding = dp(if (compactBoss) 16 else 24)
            val verticalPadding = dp(if (compactBoss) 12 else 24)
            if (cardContent.paddingLeft != padding || cardContent.paddingTop != verticalPadding) cardContent.setPadding(padding, verticalPadding, padding, verticalPadding)
            val margin = dp(if (compactBoss) 0 else 8)
            val params = layoutParams as LinearLayout.LayoutParams
            if (params.topMargin != margin) { params.topMargin = margin; layoutParams = params }
            textSize = if (finished) 23f else if (state.question.text.length > 16) 28f else if (compactBoss) 32f else 36f
            text = when {
                finished -> "${"★".repeat(state.stars)}${"☆".repeat(3 - state.stars)}\n${if (state.won) "¡${world.boss} derrotado!" else if (state.stars > 0) "¡Nivel aprobado!" else "Sigue intentándolo"}"
                !visible -> getString(R.string.challenge_play_paused)
                state.phase == Phase.MEMORY -> state.question.text.removeSuffix(" = ?")
                level.mode == Mode.MEMORY && state.phase == Phase.QUESTION -> "¿Cuál era el resultado?"
                else -> state.question.text.removeSuffix(" = ?")
            }
        }
        val urgent = state.hearts == 1 || (level.seconds > 0 && state.remaining <= 5000)
        findViewById<View>(R.id.quest_timer_group).visibility = if (level.seconds > 0 && !finished) View.VISIBLE else View.GONE
        text(R.id.quest_timer_value).apply {
            text = if (visible) getString(R.string.challenge_play_seconds, state.remaining / 1000.0) else "En pausa"
            setTextColor(if (urgent) 0xffc62828.toInt() else mapColor(R.color.design_accent))
        }
        findViewById<ProgressBar>(R.id.quest_timer_progress).apply {
            val colors = (if (urgent) 0xffc62828.toInt() else theme?.accent ?: 0xff8bc34a.toInt()) to
                (if (urgent) 0xffffdad6.toInt() else theme?.track ?: mapColor(R.color.challenge_sheet_container))
            if (timerColors != colors) {
                timerColors = colors
                gameTrack(colors.first, colors.second)
            }
            val budget = when {
                level.globalTimer -> level.seconds * 1000L
                state.phase == Phase.MEMORY -> 3000L
                level.mode == Mode.MEMORY -> 10000L
                else -> level.questionMillis(state.index)
            }
            max = 1000
            progress = if (budget > 0) (state.remaining * 1000 / budget).toInt().coerceIn(0, 1000) else 0
            contentDescription = text(R.id.quest_timer_value).text
        }
        val boss = findViewById<BossSceneView>(R.id.challenge_boss)
        val fighting = combat && !finished && visible
        effects.visibility = if (fighting && !model.bossTransitionPending) View.VISIBLE else View.GONE
        if (!fighting || model.bossTransitionPending) effects.clearEffects()
        val stage = findViewById<View>(R.id.quest_stage)
        stage.setBackgroundColor(if (fighting) 0xff10141a.toInt() else mapColor(R.color.challenge_map_paper))
        boss.visibility = if (fighting) View.VISIBLE else View.GONE
        findViewById<View>(R.id.quest_bottom).visibility = if (combat && !finished) View.GONE else View.INVISIBLE
        findViewById<View>(R.id.quest_prize).visibility = if (finished && state.stars > 0) View.VISIBLE else View.GONE
        findViewById<View>(R.id.quest_space).minimumHeight = if (combat && !finished) dp(160) else 0
        text(R.id.quest_hint).setTextColor(if (fighting) 0xffc5cbd4.toInt() else mapColor(R.color.challenge_sheet_muted))
        if (fighting) {
            val scene = BossArt.scene(level.world, enraged)
            if (shownArt != scene.artwork) {
                shownArt = scene.artwork; boss.setScene(scene)
                bossPhase = enraged; startBossAnimation(boss)
                boss.post { updateBossArena() }
            }
        }
        text(R.id.challenge_feedback).apply {
            text = if (finished) {
                val total = state.correct + state.errors.size
                "${state.feedback}\n${state.correct} aciertos · ${state.errors.size} errores\nPrecisión: ${if (total == 0) 0 else state.correct * 100 / total} % · Tiempo: ${state.elapsed / 1000} s\n${state.score} puntos · Récord: ${model.record}\n+${model.rewardXp} XP · Cofres disponibles en el mapa\n${model.saveError ?: "Resultado guardado"}" + if (level.id == Campaign.levels.lastIndex && state.stars > 0) "\n¡Campaña completada! Vuelve al mapa para mejorar tus récords." else ""
            } else if (visible && state.phase == Phase.FEEDBACK) state.feedback + if (state.combo == 0) "\n−1 vida" else "" else ""
            visibility = if (text.isEmpty() || model.bossTransitionPending) View.GONE else View.VISIBLE
        }
        val options = findViewById<LinearLayout>(R.id.challenge_options)
        options.visibility = if (answering) View.VISIBLE else View.GONE
        if (renderedToken != state.token || renderedPhase != state.phase) {
            options.removeAllViews()
            val token = state.token
            val colors = intArrayOf(0xff3b5bdb.toInt(), 0xffc92a5a.toInt(), 0xfff59f00.toInt(), 0xff6741d9.toInt())
            val edges = intArrayOf(0xff2740a8.toInt(), 0xff961d42.toInt(), 0xffc27b00.toInt(), 0xff4a2ba8.toInt())
            state.question.options.chunked(2).forEachIndexed { rowIndex, values ->
                val row = LinearLayout(this)
                values.forEachIndexed { col, value ->
                    val i = rowIndex * 2 + col
                    val tile = FrameLayout(this).apply {
                        background = gameSurface(colors[i], edges[i], 16f)
                        addView(MaterialButton(context).apply {
                            text = if (state.question.boolean) { if (value == 1) "Verdadero" else "Falso" } else value.toString()
                            isAllCaps = false; textSize = if (state.question.boolean) 16f else 20f
                            typeface = ResourcesCompat.getFont(context, R.font.challenge_title)
                            cornerRadius = dp(16); insetTop = 0; insetBottom = 0
                            backgroundTintList = ColorStateList.valueOf(colors[i]); setTextColor(if (i == 2) 0xff191d14.toInt() else Color.WHITE)
                            setOnClickListener { model.answer(value, token) }
                        }, FrameLayout.LayoutParams(-1, dp(if (compactBoss) 56 else 76)))
                    }
                    row.addView(tile, LinearLayout.LayoutParams(0, dp(if (compactBoss) 62 else 82), 1f).apply { if (col > 0) marginStart = dp(8) })
                }
                options.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            }
            renderedToken = state.token; renderedPhase = state.phase
        }
        findViewById<View>(R.id.challenge_next).visibility = if (visible && !model.bossTransitionPending && state.phase == Phase.FEEDBACK) View.VISIBLE else View.GONE
        findViewById<View>(R.id.challenge_retry).visibility = if (finished && model.saveError == null) View.VISIBLE else View.GONE
        val next = Campaign.levels.getOrNull(level.id + 1)
        findViewById<View>(R.id.challenge_continue).visibility = if (finished && next != null && ChallengeStore(this, identity).load().missing(next) == null) View.VISIBLE else View.GONE
        findViewById<View>(R.id.challenge_practice).visibility = if (finished && state.errors.isNotEmpty()) View.VISIBLE else View.GONE
        text(R.id.quest_hint).text = when {
            finished -> "Reintenta para mejorar tu récord"
            combat -> "${state.score} puntos · Récord ${model.record} · Combo ×${Campaign.multiplier(state.combo)}"
            level.mode == Mode.SPRINT -> getString(R.string.challenge_play_sprint_hint)
            survival -> getString(R.string.challenge_play_survive, (level.questions - answered).coerceAtLeast(0))
            else -> getString(R.string.challenge_play_remaining, (level.questions - answered).coerceAtLeast(0))
        }
        if (fighting && model.bossTransitionPending && combatResumed && !transition.running) transition.post {
            if (model.bossTransitionPending && combatResumed && !exitDialog && !transition.running) {
                pulse?.cancel(); boss.cameraZoom = 1f
                updateBossArena()
                if (model.consumeBossTransformation()) battleAudio?.cue(BossCue.TRANSFORM)
                val target = BossArt.scene(level.world, true)
                transition.start(boss, target, BossArt.healthColor(level.world, true), world.boss) {
                    shownArt = target.artwork; bossPhase = true
                    model.completeBossTransition()
                    if (combatResumed) startBossAnimation(boss)
                    val current = model.state.value
                    if (combatResumed && !exitDialog && current?.phase == Phase.FEEDBACK && !current.paused) {
                        current.bossHit?.let { impact ->
                            effects.post {
                                if (model.state.value?.bossHit?.id == impact.id && !model.bossTransitionPending && !exitDialog && combatResumed) {
                                    updateBossArena(); effects.visibility = View.VISIBLE; effects.showHit(impact)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (fighting && hit != null && !model.bossTransitionPending) {
            if (combatResumed) battleAudio?.hit(hit)
            effects.post {
                val current = model.state.value
                if (current?.bossHit?.id == hit.id && !current.paused && current.phase != Phase.FINISHED && !exitDialog) {
                    updateBossArena()
                    effects.showHit(hit)
                }
            }
        }
    }
    private fun retryDefeat() {
        val state = model.state.value ?: return
        if (state.phase == Phase.FINISHED && state.stars == 0 && model.saveError == null) model.retry()
    }
    private var renderedLifeTheme: BossPhasePalette? = null
    private fun renderLives(hearts: Int, starting: Int, theme: BossPhasePalette?) {
        if (renderedHearts == hearts && renderedLifeTheme == theme) return
        renderedHearts = hearts
        renderedLifeTheme = theme
        val group = findViewById<LinearLayout>(R.id.quest_lives)
        group.removeAllViews()
        group.background = mapPanel(if (hearts == 1) 0xffffdad6.toInt() else theme?.surface ?: mapColor(R.color.challenge_map_surface), 28f, if (hearts == 1) 0xffc62828.toInt() else theme?.accent ?: mapColor(R.color.challenge_map_outline))
        repeat(3) { index ->
            val tint = if (index < hearts) { if (hearts == 1) 0xffc62828.toInt() else theme?.emphasis ?: 0xffc62828.toInt() }
                else theme?.accent ?: 0xffdb9191.toInt()
            group.addView(MapIcon(this, if (index < hearts) "heart" else "heart_outline", tint), LinearLayout.LayoutParams(dp(20), dp(20)).apply { if (index > 0) marginStart = dp(4) })
        }
        group.contentDescription = if (starting == 1) "$hearts vida restante. El primer error termina la partida" else "$hearts vidas restantes de $starting"
        group.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }
    private fun practice(index: Int) {
        val mistakes = model.state.value?.errors ?: return
        if (index >= mistakes.size) return
        val mistake = mistakes[index]
        val question = mistake.question
        val labels = question.options.map { value ->
            if (question.boolean) { if (value == 1) "Verdadero" else "Falso" } else value.toString()
        }.toTypedArray()
        MaterialAlertDialogBuilder(this).setTitle("Práctica sin premios · ${index + 1}/${mistakes.size}\n\n${question.text}")
            .setBackground(mapPanel(mapColor(R.color.challenge_map_surface), 24f, mapColor(R.color.challenge_map_outline)))
            .setNegativeButton("Volver al resultado", null)
            .setItems(labels) { _, selected ->
                MaterialAlertDialogBuilder(this).setTitle(if (question.options[selected] == question.answer) "¡Correcto!" else "Repasa la solución")
                    .setBackground(mapPanel(mapColor(R.color.challenge_map_surface), 24f, mapColor(R.color.challenge_map_outline)))
                    .setMessage(mistake.question.solution).setPositiveButton("Continuar") { _, _ -> practice(index + 1) }.show()
            }.show()
    }
    private fun leave() {
        if (model.state.value?.phase == Phase.FINISHED) { finish(); return }
        if (exitDialog || supportFragmentManager.isStateSaved) return
        exitDialog = true; model.pause()
        findViewById<BossPhaseTransitionView>(R.id.boss_phase_transition).cancel()
        model.completeBossTransition(); battleAudio?.pause()
        LeaveChallengeDialog().showNow(supportFragmentManager, LeaveChallengeDialog.TAG)
    }
    internal fun onExitDialogDismissed() {
        exitDialog = false
        if (!isFinishing && !isChangingConfigurations && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            battleAudio?.resume(); model.resume()
        }
    }
    private fun updateBossArena() {
        val scene = findViewById<BossSceneView>(R.id.challenge_boss)
        if (scene.visibility != View.VISIBLE) return
        val arena = findViewById<View>(R.id.quest_space)
        val arenaPosition = IntArray(2); arena.getLocationInWindow(arenaPosition)
        val scenePosition = IntArray(2); scene.getLocationInWindow(scenePosition)
        val left = (arenaPosition[0] - scenePosition[0]).toFloat()
        val top = (arenaPosition[1] - scenePosition[1]).toFloat()
        val bounds = RectF(left, top, left + arena.width, top + arena.height)
        scene.setArena(bounds)
        findViewById<BossCombatEffectsView>(R.id.challenge_boss_effects).setArena(bounds, scene.characterBounds())
        findViewById<BossPhaseTransitionView>(R.id.boss_phase_transition).setArena(bounds)
    }
    private fun startBossAnimation(boss: BossSceneView) {
        pulse?.cancel()
        boss.cameraZoom = 1f
        if (model.state.value?.level?.mode != Mode.BOSS) return
        if (model.state.value?.phase == Phase.FINISHED) return
        if (model.bossTransitionPending) return
        if (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) return
        if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return
        pulse = ValueAnimator.ofFloat(1f, if (bossPhase) 1.035f else 1.02f).apply {
            duration = if (bossPhase) 850 else 1400; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            addUpdateListener { boss.cameraZoom = it.animatedValue as Float }; start()
        }
    }
    override fun onResume() {
        super.onResume()
        if ((FirebaseAuth.getInstance().currentUser?.uid ?: "guest") != identity) { finish(); return }
        combatResumed = true
        exitDialog = supportFragmentManager.findFragmentByTag(LeaveChallengeDialog.TAG) != null
        if (exitDialog) model.pause() else { battleAudio?.resume(); model.resume() }
        startBossAnimation(findViewById(R.id.challenge_boss))
    }
    override fun onPause() {
        combatResumed = false
        model.pause(); pulse?.cancel()
        findViewById<BossPhaseTransitionView>(R.id.boss_phase_transition).cancel()
        model.completeBossTransition()
        battleAudio?.pause()
        super.onPause()
    }
    override fun onDestroy() { battleAudio?.release(); battleAudio = null; super.onDestroy() }
    override fun onSaveInstanceState(outState: Bundle) { outState.putString("identity", identity); super.onSaveInstanceState(outState) }
    private fun text(id: Int) = findViewById<TextView>(id)
}
